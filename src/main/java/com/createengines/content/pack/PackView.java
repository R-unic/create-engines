package com.createengines.content.pack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.jetbrains.annotations.Nullable;

import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.engine.topology.GearRatios;

import net.createmod.catnip.levelWrappers.SchematicLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * What a packed engine looks like (benchtop designer, docs/ROADMAP-3.0.md): its design as a player would see the blocks, filled
 * into a level of its own, and the casing's outline made from it. Both sides hold one, the server from the design it runs and the
 * client from what it was sent; it never runs anything.
 */
public final class PackView {

	private final PackedDesign seen;
	private final Level template;
	private @Nullable SchematicLevel level;
	private @Nullable List<double[]> boxes;
	private @Nullable Map<BlockPos, Float> ratios;
	private final Map<BlockPos, VoxelShape> cells = new HashMap<>();

	public PackView(PackedDesign seen, Level template) {
		this.seen = seen;
		this.template = template;
	}

	/** The design as it is seen: states and what each block entity tells a client. */
	public PackedDesign seen() {
		return seen;
	}

	/** The design's blocks in their own level for drawing, its lowest corner at the origin, so it is drawn where it is put. */
	public SchematicLevel level() {
		if (level == null)
			level = seen.buildSeen(template, BlockPos.ZERO);
		return level;
	}

	/**
	 * How fast each block of {@link #level}'s drive line turns for one turn of the crank, signed, as the pack drives it on the
	 * server ({@link GearRatios}). Empty for a design with no crankshaft.
	 */
	public Map<BlockPos, Float> ratios() {
		if (ratios == null)
			ratios = ratios(level());
		return ratios;
	}

	/** The same for any level a design is seen in. */
	public static Map<BlockPos, Float> ratios(SchematicLevel level) {
		List<BlockPos> cranks = new ArrayList<>();
		for (BlockEntity entity : level.getBlockEntities())
			if (entity instanceof CrankshaftBlockEntity)
				cranks.add(entity.getBlockPos());
		BlockPos primary = null;
		for (BlockPos pos : cranks)
			if (level.getBlockEntity(pos) instanceof CrankshaftBlockEntity crank && pos.equals(crank.primaryPos()))
				primary = pos;
		if (primary != null) {
			cranks.remove(primary);
			cranks.add(0, primary);
		}
		return cranks.isEmpty() ? Map.of() : GearRatios.from(level, cranks, PackRules.DRIVE_LIMIT);
	}

	/** The outline of the casing's cell at {@code cell}, counted from the casing's corner, at {@code size}; empty where nothing is. */
	public VoxelShape outline(PackSize size, BlockPos cell) {
		return cells.computeIfAbsent(cell, at -> {
			VoxelShape shape = Shapes.empty();
			for (double[] box : PackOutline.cell(boxes(), size.divisor(), new int[] {at.getX(), at.getY(), at.getZ()}))
				shape = Shapes.or(shape, Shapes.box(box[0], box[1], box[2], box[3], box[4], box[5]));
			return shape.optimize();
		});
	}

	/** The full-size design's own boxes, counted from its lowest corner. */
	private List<double[]> boxes() {
		if (boxes == null) {
			boxes = new ArrayList<>();
			BlockPos corner = PackedEngine.CORNER;
			SchematicLevel shaped = seen.buildSeen(template, corner);
			for (PackedDesign.Entry entry : seen.entries()) {
				BlockPos pos = corner.offset(entry.offset());
				BlockState state = shaped.getBlockState(pos);
				for (AABB box : state.getShape(shaped, pos)
					.toAabbs()) {
					BlockPos in = entry.offset();
					boxes.add(new double[] {in.getX() + box.minX, in.getY() + box.minY, in.getZ() + box.minZ, in.getX() + box.maxX,
						in.getY() + box.maxY, in.getZ() + box.maxZ});
				}
			}
		}
		return boxes;
	}
}
