package com.createengines.content.pack.designer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.jetbrains.annotations.Nullable;

import com.createengines.content.blueprint.BlueprintTurner;
import com.createengines.content.blueprint.EngineDials;
import com.createengines.content.crankshaft.CrankThrowBlock;
import com.createengines.content.crankshaft.CrankshaftBlock;
import com.createengines.content.pack.PackedDesign;
import com.simibubi.create.content.contraptions.StructureTransform;
import com.simibubi.create.foundation.blockEntity.IMultiBlockEntityContainer;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;

import net.createmod.catnip.levelWrappers.SchematicLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * The whole of a designer's build moved at once: a cell to any side, up or down, or a quarter turn about the vertical. Every block
 * keeps its data (wear, fuel, dials, what a tank holds), so nothing is made, lost or mended.
 * <p>
 * A turn keeps the engine the same engine, as a blueprint's does ({@link BlueprintTurner}): where the turn would leave the crank
 * running the other way round, the build is mirrored across a plane through the crank as well, and every throw's angle is read
 * again against its new axis.
 */
final class DesignerShift {

	private static final String CONTROLLER = "Controller";
	private static final String LAST_KNOWN = "LastKnownPos";
	private static final String THROW = "throw_angle";

	private DesignerShift() {
	}

	/** Moves the build one cell {@code way}. Returns whether it moved; says why not when it cannot. */
	static boolean nudge(Player player, DesignerBuild build, Direction way) {
		List<BlockPos> blocks = build.blocks();
		if (blocks.isEmpty())
			return false;
		BlockPos from = build.corner();
		BlockPos to = from.relative(way);
		PackedDesign design = PackedDesign.kept(build.level(), blocks);
		if (!DesignerGrid.holds(to) || !DesignerGrid.holds(to.offset(design.size())
			.offset(-1, -1, -1)))
			return DesignerCommands.refuse(player, "designer.nudge.edge");
		build.load(design, to);
		// The floor holds up what stands on it: lifted off it, such a block would fall at the next edit
		if (way == Direction.UP && !held(build)) {
			build.load(design, from);
			return DesignerCommands.refuse(player, "designer.nudge.floor");
		}
		sound(player, build);
		return true;
	}

	/** Turns the build a quarter turn about the vertical, clockwise seen from above or the other way, where it stands. */
	static boolean turn(Player player, DesignerBuild build, boolean clockwise) {
		List<BlockPos> blocks = build.blocks();
		if (blocks.isEmpty())
			return false;
		SchematicLevel level = build.level();
		Rotation rotation = clockwise ? Rotation.CLOCKWISE_90 : Rotation.COUNTERCLOCKWISE_90;
		Mirror mirror = BlueprintTurner.mirrorFor(crankAxis(level, blocks), rotation);
		StructureTransform transform = new StructureTransform(BlockPos.ZERO, Direction.Axis.Y, rotation, mirror);

		BlockPos corner = build.corner();
		PackedDesign was = PackedDesign.kept(level, blocks);
		BlockPos size = was.size();
		BlockPos turnedSize = new BlockPos(size.getZ(), size.getY(), size.getX());
		// Where the far corners land says how far the turned box has to be brought back to start at nothing
		int[] far = BlueprintTurner.place(size.getX() - 1, size.getZ() - 1, rotation, mirror);
		BlockPos low = new BlockPos(Math.min(0, far[0]), 0, Math.min(0, far[1]));
		java.util.function.UnaryOperator<BlockPos> place = at -> {
			int[] turned = BlueprintTurner.place(at.getX(), at.getZ(), rotation, mirror);
			return new BlockPos(turned[0] - low.getX(), at.getY(), turned[1] - low.getZ());
		};

		// Read off the build before it is gone: what each throw's angle is, and which blocks stand as one
		Map<BlockPos, Integer> throwsAt = new HashMap<>();
		Map<BlockPos, List<BlockPos>> joined = new HashMap<>();
		BlockPos origin = DesignerGrid.at(corner);
		for (BlockPos at : blocks) {
			BlockState state = level.getBlockState(at);
			BlockEntity entity = level.getBlockEntity(at);
			if (entity instanceof IMultiBlockEntityContainer part)
				joined.computeIfAbsent(part.getController()
					.subtract(origin), key -> new ArrayList<>())
					.add(at.subtract(origin));
			ScrollValueBehaviour box = throwBox(state, entity);
			if (box == null)
				continue;
			Integer angle = BlueprintTurner.throwDial(state, transform.apply(state), box.getValue(), rotation, mirror);
			if (angle != null)
				throwsAt.put(place.apply(at.subtract(origin)), angle);
		}

		PackedDesign turned = rejoined(was.moved(turnedSize, place, transform::apply), joined, place);
		BlockPos to = new BlockPos(within(corner.getX() + (size.getX() - turnedSize.getX()) / 2, DesignerGrid.WIDTH - turnedSize.getX()),
			corner.getY(), within(corner.getZ() + (size.getZ() - turnedSize.getZ()) / 2, DesignerGrid.DEPTH - turnedSize.getZ()));
		build.load(turned, to);

		SchematicLevel now = build.level();
		for (PackedDesign.Entry entry : turned.entries()) {
			BlockPos at = DesignerGrid.at(to)
				.offset(entry.offset());
			BlockEntity entity = now.getBlockEntity(at);
			if (entity == null)
				continue;
			// What a block entity keeps that points somewhere: a manifold's lock, a chain's run
			transform.apply(entity);
			Integer angle = throwsAt.get(entry.offset());
			ScrollValueBehaviour box = angle == null ? null : throwBox(now.getBlockState(at), entity);
			if (box != null)
				box.setValue(angle);
		}
		// A mirrored block does not always say the right thing of its neighbours until it has been told of them
		for (BlockPos at : build.blocks()) {
			BlockState state = now.getBlockState(at);
			BlockState settled = Block.updateFromNeighbourShapes(state, now, at);
			if (settled != state && !settled.isAir())
				now.setBlock(at, settled, 3);
		}
		sound(player, build);
		return true;
	}

	/** The way the crank lies, or null for a build with none: which way a turn has to mirror it. */
	private static Direction.@Nullable Axis crankAxis(SchematicLevel level, List<BlockPos> blocks) {
		for (BlockPos at : blocks) {
			BlockState state = level.getBlockState(at);
			if (state.getBlock() instanceof CrankshaftBlock && state.hasProperty(BlockStateProperties.AXIS))
				return state.getValue(BlockStateProperties.AXIS);
		}
		return null;
	}

	/** The box of a throw's angle, or null for any other block. */
	private static @Nullable ScrollValueBehaviour throwBox(BlockState state, @Nullable BlockEntity entity) {
		if (entity == null || !(state.getBlock() instanceof CrankThrowBlock))
			return null;
		EngineDials.Dial dial = EngineDials.find(BuiltInRegistries.BLOCK.getKey(state.getBlock())
			.toString(), THROW);
		return dial == null ? null : dial.on(entity);
	}

	/**
	 * The blocks of a tank or vault are led by the one in their lowest corner, and after a turn that is another of them: what the
	 * old leader kept goes to it, and every part is pointed there.
	 */
	private static PackedDesign rejoined(PackedDesign design, Map<BlockPos, List<BlockPos>> joined,
		java.util.function.UnaryOperator<BlockPos> place) {
		Map<BlockPos, PackedDesign.Entry> entries = new java.util.LinkedHashMap<>();
		for (PackedDesign.Entry entry : design.entries())
			entries.put(entry.offset(), entry);
		boolean changed = false;
		for (Map.Entry<BlockPos, List<BlockPos>> group : joined.entrySet()) {
			BlockPos led = place.apply(group.getKey());
			List<BlockPos> parts = group.getValue()
				.stream()
				.map(place)
				.toList();
			BlockPos leads = parts.stream()
				.reduce((a, b) -> new BlockPos(Math.min(a.getX(), b.getX()), Math.min(a.getY(), b.getY()), Math.min(a.getZ(), b.getZ())))
				.orElse(led);
			PackedDesign.Entry old = entries.get(led), next = entries.get(leads);
			if (leads.equals(led) || old == null || next == null || old.data() == null || next.data() == null)
				continue;
			entries.put(leads, new PackedDesign.Entry(leads, next.state(), old.data()
				.copy()));
			entries.put(led, new PackedDesign.Entry(led, old.state(), next.data()
				.copy()));
			for (BlockPos at : parts) {
				PackedDesign.Entry part = entries.get(at);
				if (part == null || part.data() == null)
					continue;
				CompoundTag data = part.data()
					.copy();
				if (at.equals(leads))
					data.remove(CONTROLLER);
				else
					data.put(CONTROLLER, NbtUtils.writeBlockPos(leads));
				if (data.contains(LAST_KNOWN))
					data.put(LAST_KNOWN, NbtUtils.writeBlockPos(at));
				entries.put(at, new PackedDesign.Entry(at, part.state(), data));
			}
			changed = true;
		}
		return changed ? design.with(new ArrayList<>(entries.values())) : design;
	}

	/** Whether every block still has what holds it up. */
	private static boolean held(DesignerBuild build) {
		SchematicLevel level = build.level();
		for (BlockPos at : build.blocks()) {
			BlockState state = level.getBlockState(at);
			if (!state.canSurvive(level, at) || Block.updateFromNeighbourShapes(state, level, at)
				.isAir())
				return false;
		}
		return true;
	}

	private static int within(int at, int most) {
		return Math.max(0, Math.min(most, at));
	}

	private static void sound(Player player, DesignerBuild build) {
		BlockPos lowest = build.blocks()
			.get(0);
		DesignerEditor.sound(player, build.level(), lowest, build.level()
			.getBlockState(lowest), true);
	}
}
