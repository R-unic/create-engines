package com.createengines.content.pack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.jetbrains.annotations.Nullable;

import com.createengines.content.pack.controller.PackControllerBlock;
import com.createengines.content.starter.StarterBlock;
import com.simibubi.create.content.fluids.FluidTransportBehaviour;
import com.simibubi.create.content.kinetics.base.IRotate;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * What plugs a packed engine into the world (benchtop designer, docs/ROADMAP-3.0.md). The design is drawn at its size inside the
 * casing's cells, so a shaft, pipe, starter or controller against a face would stop short of it: each gets a flange on that face
 * and a run in to the engine ({@link PackFittingPath}). Nothing is placed or saved; both sides work it out from the neighbours,
 * a few times a second, and it is part of the pack's outline.
 */
public final class PackFittings {

	/** Ticks between looks at the neighbours. */
	private static final int LOOK_EVERY = 4;
	/** The client is told where in the design the shaft leaves from, which it cannot work out for itself. */
	private static final String SHAFT_FROM = "ShaftFrom";
	/** A flange's thickness, and a collar's where a run goes into the engine. */
	private static final double FLANGE_DEEP = 2 / 16d, COLLAR_DEEP = 2 / 16d;

	private static final int[] NOT_INSET = new int[3];

	/** What a fitting joins, and half the widths of its flange, its run, the joint at a turn and the collar at its end. */
	public enum Kind {
		SHAFT(4, 2, 3, 3), PIPE(4.5, 3, 3.5, 3.5), MOUNT(3.5, 1.5, 2, 2.25);

		private final double flange, run, joint, collar;

		Kind(double flange, double run, double joint, double collar) {
			this.flange = flange / 16;
			this.run = run / 16;
			this.joint = joint / 16;
			this.collar = collar / 16;
		}
	}

	/** One fitting: the face of the casing it is on, the middle of that face from the casing's lowest corner, and its runs. */
	public record Fitting(Kind kind, Direction face, double[] at, List<PackFittingPath.Run> runs) {
	}

	/** A block plugged into the casing: the cell outside it, and the face of the casing it is against. */
	private record Plug(Kind kind, BlockPos at, Direction face) {
	}

	/** What the fittings were worked out from, so that they are worked out again only when it changes. */
	private record Seen(List<Plug> plugs, PackView view, PackCasing casing, @Nullable BlockPos shaftFrom) {
	}

	/** The fittings and the outlines made from them; mesh threads ask for outlines, so it is replaced whole. */
	private record Fitted(List<Fitting> all, List<double[]> boxes, Map<BlockPos, VoxelShape> cells) {

		private static final Fitted NONE = new Fitted(List.of(), List.of(), Map.of());
	}

	private final PackedEngineBlockEntity pack;
	private volatile Fitted fitted = Fitted.NONE;
	private @Nullable Seen seen;
	/** The block of the design the shaft leaves from, counted from the design's lowest corner. */
	private @Nullable BlockPos shaftFrom;

	PackFittings(PackedEngineBlockEntity pack) {
		this.pack = pack;
	}

	/** The fittings as last looked at. */
	public List<Fitting> all() {
		return fitted.all;
	}

	/** How thick a fitting is drawn at the pack's size: a smaller engine takes a finer one, or it would be hidden behind it. */
	public float thickness() {
		return switch (pack.size()) {
			case THIRD -> 0.925f;
			case FIFTH -> 0.835f;
			case NINTH -> 0.73f;
		};
	}

	/** The outline of the fittings in the casing's cell at {@code cell}, counted from the casing's corner. */
	VoxelShape outline(BlockPos cell) {
		Fitted now = fitted;
		if (now.boxes.isEmpty())
			return Shapes.empty();
		return now.cells.computeIfAbsent(cell.immutable(), at -> {
			VoxelShape shape = Shapes.empty();
			for (double[] box : PackOutline.cell(now.boxes, NOT_INSET, 1, new int[] {at.getX(), at.getY(), at.getZ()}))
				shape = Shapes.or(shape, Shapes.box(box[0], box[1], box[2], box[3], box[4], box[5]));
			return shape.optimize();
		});
	}

	/** The engine inside has been built: it knows where its shaft leaves. */
	void started(PackedEngine engine) {
		BlockPos output = engine.ports()
			.output();
		shaftFrom = output == null ? null : output.subtract(PackedEngine.CORNER);
	}

	void stopped() {
		shaftFrom = null;
	}

	void write(CompoundTag tag) {
		if (shaftFrom != null)
			tag.putLong(SHAFT_FROM, shaftFrom.asLong());
	}

	void read(CompoundTag tag) {
		shaftFrom = tag.contains(SHAFT_FROM, Tag.TAG_LONG) ? BlockPos.of(tag.getLong(SHAFT_FROM)) : null;
	}

	void tick() {
		Level level = pack.getLevel();
		if (level != null && (level.getGameTime() + pack.getBlockPos()
			.asLong()) % LOOK_EVERY == 0)
			look();
	}

	/** Looks at the blocks against the casing now. */
	public void look() {
		PackCasing casing = pack.casing();
		List<Plug> plugs = new ArrayList<>();
		if (casing != null)
			PackSides.each(pack, (at, face) -> {
				Kind kind = plugged(at, face);
				if (kind != null)
					plugs.add(new Plug(kind, at.immutable(), face));
			});
		PackView view = plugs.isEmpty() ? null : pack.view();
		if (view == null) {
			seen = null;
			fitted = Fitted.NONE;
			return;
		}
		Seen now = new Seen(plugs, view, casing, shaftFrom);
		if (now.equals(seen))
			return;
		seen = now;
		fitted = fit(now);
	}

	private @Nullable Kind plugged(BlockPos at, Direction face) {
		Level level = pack.getLevel();
		if (!level.isLoaded(at))
			return null;
		BlockState state = level.getBlockState(at);
		Direction back = face.getOpposite();
		if ((state.getBlock() instanceof StarterBlock || state.getBlock() instanceof PackControllerBlock)
			&& state.getValue(BlockStateProperties.FACING) == back)
			return Kind.MOUNT;
		if (at.equals(pack.getBlockPos()
			.relative(face)) && face == pack.getBlockState()
				.getValue(PackedEngineBlock.FACING)
			&& state.getBlock() instanceof IRotate rotate && rotate.hasShaftTowards(level, at, state, back))
			return Kind.SHAFT;
		FluidTransportBehaviour pipe = BlockEntityBehaviour.get(level, at, FluidTransportBehaviour.TYPE);
		return pipe != null && pipe.canHaveFlowToward(state, back) ? Kind.PIPE : null;
	}

	private Fitted fit(Seen from) {
		int divisor = pack.size()
			.divisor();
		BlockPos in = from.casing.inset();
		int[] inset = {in.getX(), in.getY(), in.getZ()};
		List<double[]> engine = new ArrayList<>();
		for (double[] full : from.view.boxes()) {
			double[] box = new double[6];
			for (int i = 0; i < 6; i++)
				box[i] = (full[i] + inset[i % 3]) / divisor;
			engine.add(box);
		}
		BlockPos corner = from.casing.corner(pack.getBlockPos());
		List<Fitting> all = new ArrayList<>(from.plugs.size());
		List<double[]> boxes = new ArrayList<>();
		for (Plug plug : from.plugs) {
			Direction face = plug.face;
			BlockPos inside = plug.at.relative(face.getOpposite())
				.subtract(corner);
			int axis = face.getAxis()
				.ordinal();
			int inward = -face.getAxisDirection()
				.getStep();
			double[] at = middleOf(inside, face);
			double[] target = plug.kind == Kind.SHAFT && from.shaftFrom != null && face == from.casing.face()
				? middleOf(from.shaftFrom, face)
				: null;
			if (target != null)
				for (int i = 0; i < 3; i++)
					target[i] = (target[i] + inset[i]) / divisor;
			else
				target = PackFittingPath.nearest(engine, at);
			List<PackFittingPath.Run> runs = target == null ? List.of() : PackFittingPath.route(at, axis, inward, target);
			all.add(new Fitting(plug.kind, face, at, runs));
			boxes.add(around(at, axis, at[axis] + inward * FLANGE_DEEP, plug.kind.flange));
			outlineRuns(boxes, plug.kind, runs);
		}
		return new Fitted(List.copyOf(all), boxes, new ConcurrentHashMap<>());
	}

	/** The boxes about a fitting's runs, its joints and its collar, as they are drawn. */
	private void outlineRuns(List<double[]> boxes, Kind kind, List<PackFittingPath.Run> runs) {
		double thick = thickness();
		for (PackFittingPath.Run run : runs) {
			// A shaft's first run is the shaft outside going on, so it keeps its girth
			boxes.add(around(run.from(), run.axis(), run.to()[run.axis()],
				kind == Kind.SHAFT && run.into() ? kind.run : kind.run * thick));
			if (!run.into())
				boxes.add(cube(run.from(), kind.joint * thick));
		}
		if (runs.isEmpty())
			return;
		PackFittingPath.Run last = runs.get(runs.size() - 1);
		double back = last.to()[last.axis()] < last.from()[last.axis()] ? COLLAR_DEEP : -COLLAR_DEEP;
		boxes.add(around(last.to(), last.axis(), last.to()[last.axis()] + back * thick, kind.collar * thick));
	}

	/** The middle of {@code face} of the block at {@code block}. */
	private static double[] middleOf(BlockPos block, Direction face) {
		return new double[] {block.getX() + 0.5 + 0.5 * face.getStepX(), block.getY() + 0.5 + 0.5 * face.getStepY(),
			block.getZ() + 0.5 + 0.5 * face.getStepZ()};
	}

	/** The cube about {@code at}, {@code half} wide to every side. */
	private static double[] cube(double[] at, double half) {
		return new double[] {at[0] - half, at[1] - half, at[2] - half, at[0] + half, at[1] + half, at[2] + half};
	}

	/** The box from {@code at} along {@code axis} to {@code end}, {@code half} wide to every other side. */
	private static double[] around(double[] at, int axis, double end, double half) {
		double[] box = new double[6];
		for (int i = 0; i < 3; i++) {
			box[i] = i == axis ? Math.min(at[i], end) : at[i] - half;
			box[i + 3] = i == axis ? Math.max(at[i], end) : at[i] + half;
		}
		return box;
	}
}
