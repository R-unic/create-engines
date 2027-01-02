package com.createengines.content.pack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.jetbrains.annotations.Nullable;

import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.engine.topology.GearRatios;

import net.createmod.catnip.levelWrappers.SchematicLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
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
	/** The design's block each of {@link #boxes} is of. */
	private List<BlockPos> owners = List.of();
	private @Nullable Map<BlockPos, Float> ratios;
	/** Asked for from any thread: a client meshes the blocks round a pack on several at once, and each asks for its outline. */
	private final Map<BlockPos, VoxelShape> cells = new ConcurrentHashMap<>();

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
		if (level == null) {
			level = new Unlit(template);
			seen.fillSeen(level, BlockPos.ZERO, template);
		}
		return level;
	}

	/**
	 * A level whose mesh is made in the dark. A mesh keeps the light it is made in and is never drawn darker than that, and a
	 * {@link SchematicLevel} is as bright as day, so without this a pack would glow in an unlit room. A block that shines still does.
	 */
	private static final class Unlit extends OneChunkLevel {

		private Unlit(Level template) {
			super(BlockPos.ZERO, template);
		}

		@Override
		public int getBrightness(LightLayer layer, BlockPos pos) {
			return renderMode ? 0 : super.getBrightness(layer, pos);
		}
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
	public VoxelShape outline(PackSize size, PackCasing casing, BlockPos cell) {
		VoxelShape known = cells.get(cell);
		if (known != null)
			return known;
		VoxelShape shape = Shapes.empty();
		int[] inset = {casing.inset()
			.getX(), casing.inset()
				.getY(), casing.inset()
					.getZ()};
		for (double[] box : PackOutline.cell(boxes(), inset, size.divisor(), new int[] {cell.getX(), cell.getY(), cell.getZ()}))
			shape = Shapes.or(shape, Shapes.box(box[0], box[1], box[2], box[3], box[4], box[5]));
		shape = shape.optimize();
		cells.put(cell.immutable(), shape);
		return shape;
	}

	/** The full-size design's own boxes, counted from its lowest corner. */
	synchronized List<double[]> boxes() {
		if (boxes == null) {
			List<double[]> found = new ArrayList<>();
			List<BlockPos> of = new ArrayList<>();
			BlockPos corner = PackedEngine.CORNER;
			SchematicLevel shaped = seen.buildSeen(template, corner);
			for (PackedDesign.Entry entry : seen.entries()) {
				BlockPos pos = corner.offset(entry.offset());
				BlockState state = shaped.getBlockState(pos);
				for (AABB box : state.getShape(shaped, pos)
					.toAabbs()) {
					BlockPos in = entry.offset();
					found.add(new double[] {in.getX() + box.minX, in.getY() + box.minY, in.getZ() + box.minZ, in.getX() + box.maxX,
						in.getY() + box.maxY, in.getZ() + box.maxZ});
					of.add(in);
				}
			}
			owners = of;
			boxes = found;
		}
		return boxes;
	}

	/** The design's block a line of sight is on ({@link PackSight#first}), in full-size blocks from its lowest corner. */
	@Nullable BlockPos seenAt(double[] from, double[] toward, double slack) {
		int box = PackSight.first(boxes(), from, toward, slack);
		return box < 0 ? null : owners.get(box);
	}
}
