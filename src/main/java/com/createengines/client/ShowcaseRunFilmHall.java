package com.createengines.client;

import static com.createengines.client.ShowcaseRun.CY;
import static com.createengines.client.ShowcaseRun.CZ;
import static com.createengines.client.ShowcaseRunFilmYard.shaped;
import static com.createengines.client.ShowcaseRunFilmYard.stairs;
import static com.createengines.client.ShowcaseRunWorks.axisState;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

/**
 * The mill over the film's works, in three parts: the press hall along the line shaft, the ore wing that meets it at a right angle,
 * and a tower over the crusher; and the two small roofs that stand by themselves, the fitter's shop and the sleeper mill. Each has a gabled roof of copper gone green from the eaves up, on timber frames; where two roofs meet
 * the higher one stands, so the valleys fall where they would. The sides towards the camera stay open. Part of
 * {@link ShowcaseRunFilm}.
 */
final class ShowcaseRunFilmHall {

	/**
	 * One gabled part. Its ridge runs along x or z at {@code line}, its roof from {@code from} to {@code to}. The frames stand at
	 * {@code frames} with their posts {@code reach} to either side and their crossbeams at {@code beam}.
	 */
	private record Part(boolean alongX, int line, int from, int to, int beam, int reach, int eaves, boolean vent, int... frames) {

		BlockPos pos(BlockPos at, int along, int y, int across) {
			return alongX ? at.offset(along, y, line + across) : at.offset(line + across, y, along);
		}

		/** Towards more along the ridge, and towards more across it. */
		Direction along() {
			return alongX ? Direction.EAST : Direction.SOUTH;
		}

		Direction across() {
			return alongX ? Direction.SOUTH : Direction.EAST;
		}

		int last() {
			return frames[frames.length - 1];
		}

		/** The roof's height over a column in half blocks, or far below ground where it does not cover it. */
		int halves(int x, int z) {
			int along = alongX ? x : z;
			int off = Math.abs((alongX ? z : x) - line);
			if (along < from || along > to || off > eaves)
				return -1000;
			// Half a block up for each block in; the vent stands a block over the rest
			return 2 * (beam + 2) + eaves - off - 2 + (vent && off <= VENT ? 2 : 0);
		}
	}

	private static final int VENT = 1;
	/** The height of the ore wing's crossbeams, which the bunker hangs from. */
	static final int WING_BEAM = CY + 7;
	private static final Part HALL = new Part(true, CZ, -24, 1, CY + 6, 5, 7, true, -4, -10, -22);
	private static final Part WING = new Part(false, ShowcaseRunFilmWing.LINE, -17, 4, WING_BEAM, 5, 7, true, -2, -8, -14);
	private static final Part TOWER = new Part(false, ShowcaseRunFilmWing.LINE, -12, -4, CY + 11, 4, 5, false);
	private static final Part SHOP = new Part(true, -14, 1, 16, CY + 2, 4, 5, false, 14, 3);
	private static final Part MILL = new Part(true, 7, 22, 35, CY + 3, 4, 5, false, 33, 24);
	private static final Part[] PARTS = {HALL, WING, TOWER, SHOP, MILL};
	/** The parts that stand on posts of their own; the tower stands on the wing. */
	private static final Part[] FRAMED = {HALL, WING, SHOP, MILL};

	/** Copper from the brown of the ridge to the green of the eaves. */
	private static final Block[] COPPER = {Blocks.WAXED_EXPOSED_CUT_COPPER_SLAB, Blocks.WAXED_WEATHERED_CUT_COPPER_SLAB,
		Blocks.WAXED_OXIDIZED_CUT_COPPER_SLAB};

	private ShowcaseRunFilmHall() {
	}

	static void build(ServerLevel level, BlockPos at) {
		for (Part part : PARTS)
			roof(level, at, part);
		for (Part part : PARTS)
			cheeks(level, at, part);
		gable(level, at, HALL, HALL.frames()[0]);
		gable(level, at, HALL, HALL.last() - 1);
		gable(level, at, WING, WING.last() - 1);
		for (Part part : new Part[] {SHOP, MILL})
			for (int end : part.frames())
				gable(level, at, part, end);
		walls(level, at);
		// The shop has a back wall and a west end; the mill none
		for (int x = SHOP.last(); x <= SHOP.frames()[0]; x++)
			panel(level, SHOP.pos(at, x, 0, -SHOP.reach()), (x - SHOP.last()) % 4 == 3, SHOP.beam(), Axis.X);
		for (int c = 1 - SHOP.reach(); c < 1; c++)
			panel(level, SHOP.pos(at, SHOP.last(), 0, c), c == 0, SHOP.beam(), Axis.Z);
	}

	private static BlockState log(Axis axis) {
		return axisState(Blocks.STRIPPED_SPRUCE_LOG, axis);
	}

	/** Spruce frames on stone feet with knee braces, two long beams over them, and lanterns. */
	static void frames(ServerLevel level, BlockPos at) {
		for (Part part : FRAMED) {
			int beam = part.beam();
			Direction along = part.along();
			for (int side : new int[] {-1, 1}) {
				Direction out = side > 0 ? part.across() : part.across()
					.getOpposite();
				for (int a = part.last() - 1; a <= part.frames()[0] + 1; a++)
					put(level, part.pos(at, a, beam + 1, side * part.reach()), log(along.getAxis()));
				for (int a : part.frames()) {
					int post = side * part.reach();
					put(level, part.pos(at, a, 0, post), Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
					put(level, part.pos(at, a, 1, post), Blocks.STONE_BRICKS.defaultBlockState());
					for (int y = 2; y <= beam; y++)
						put(level, part.pos(at, a, y, post), log(Axis.Y));
					put(level, part.pos(at, a, beam - 1, post - side), stairs(Blocks.SPRUCE_STAIRS, out, true));
					put(level, part.pos(at, a, beam, post + side), stairs(Blocks.SPRUCE_STAIRS, out.getOpposite(), true));
					for (int by : new int[] {-1, 1})
						put(level, part.pos(at, a + by, beam, post), stairs(Blocks.SPRUCE_STAIRS, by < 0 ? along : along.getOpposite(), true));
				}
			}
			for (int a : part.frames()) {
				for (int c = -part.reach() + 1; c < part.reach(); c++)
					put(level, part.pos(at, a, beam, c), log(part.across()
						.getAxis()));
				for (int c : new int[] {-3, 3}) {
					put(level, part.pos(at, a, beam - 1, c), Blocks.CHAIN.defaultBlockState());
					put(level, part.pos(at, a, beam - 2, c), Blocks.LANTERN.defaultBlockState()
						.setValue(LanternBlock.HANGING, true));
				}
			}
		}
	}

	private static void put(ServerLevel level, BlockPos pos, BlockState state) {
		level.setBlock(pos, state, Block.UPDATE_ALL);
	}

	/** The highest roof over a column among these parts, in half blocks. */
	private static int highest(int x, int z) {
		int highest = -1000;
		for (Part part : PARTS)
			highest = Math.max(highest, part.halves(x, z));
		return highest;
	}

	/** A part's copper where no other stands over it, the bars in its vent, and the posts that hold its ridge. */
	private static void roof(ServerLevel level, BlockPos at, Part part) {
		SimplexNoise noise = new SimplexNoise(RandomSource.create(9));
		RandomSource random = RandomSource.create(9);
		int eaves = part.beam() + 2;
		for (int a = part.from(); a <= part.to(); a++)
			for (int c = -part.eaves(); c <= part.eaves(); c++) {
				BlockPos column = part.pos(BlockPos.ZERO, a, 0, c);
				int halves = part.halves(column.getX(), column.getZ());
				double age = Math.abs(c) / (double) part.eaves() * 1.9 + 0.8 * noise.getValue(a * 0.18, c * 0.3) + 0.4 * random.nextDouble();
				if (halves < highest(column.getX(), column.getZ()))
					continue;
				place(level, part.pos(at, a, Math.floorDiv(halves, 2), c), COPPER[Math.max(0, Math.min(2, (int) age))].defaultBlockState()
					.setValue(SlabBlock.TYPE, halves % 2 == 0 ? SlabType.BOTTOM : SlabType.TOP));
				// Iron bars close the vent's sides to the birds, not to the light
				if (part.vent() && Math.abs(c) == VENT)
					shaped(level, part.pos(at, a, eaves + 2, c), Blocks.IRON_BARS.defaultBlockState());
			}
		for (int a : part.frames()) {
			BlockPos ridge = part.pos(BlockPos.ZERO, a, 0, 0);
			for (int y = eaves - 1; y < Math.floorDiv(part.halves(ridge.getX(), ridge.getZ()), 2); y++)
				place(level, part.pos(at, a, y, 0), log(Axis.Y));
			for (int c : new int[] {-3, 3})
				for (int y = eaves - 1; y <= eaves; y++)
					place(level, part.pos(at, a, y, c), log(Axis.Y));
		}
	}

	/** Boards between a roof and the lower one it stands over, with a row of small windows where there is room for one. */
	private static void cheeks(ServerLevel level, BlockPos at, Part part) {
		int first = part.from() + 1;
		int last = part.to() - 1;
		for (int a = first; a <= last; a++)
			for (int c = -part.reach(); c <= part.reach(); c++) {
				boolean side = Math.abs(c) == part.reach();
				boolean end = part == TOWER && (a == first || a == last);
				if (!side && !end)
					continue;
				BlockPos column = part.pos(BlockPos.ZERO, a, 0, c);
				int top = Math.floorDiv(part.halves(column.getX(), column.getZ()), 2);
				int under = -1000;
				for (Part other : PARTS)
					if (other != part && other.beam() < part.beam())
						under = Math.max(under, Math.floorDiv(other.halves(column.getX(), column.getZ()), 2));
				if (under < 0 || highest(column.getX(), column.getZ()) != part.halves(column.getX(), column.getZ()))
					continue;
				boolean post = side && end || !end && (a - first) % 4 == 0;
				for (int y = under; y < top; y++)
					place(level, part.pos(at, a, y, c), post ? log(Axis.Y) : top - under >= 4 && y >= top - 3 && y < top - 1
						? Blocks.BROWN_STAINED_GLASS.defaultBlockState() : Blocks.SPRUCE_PLANKS.defaultBlockState());
			}
	}

	/** Boards in the triangle under a gable, up to its own roof, with a small window to either side of the post in the middle. */
	private static void gable(ServerLevel level, BlockPos at, Part part, int along) {
		int beam = part.beam();
		for (int c = -part.reach(); c <= part.reach(); c++) {
			BlockPos column = part.pos(BlockPos.ZERO, along, 0, c);
			int top = Math.floorDiv(part.halves(column.getX(), column.getZ()), 2);
			for (int y = beam + 1; y < top; y++)
				if (Math.abs(c) != 1 || y != beam + 2)
					place(level, part.pos(at, along, y, c), c == 0 ? log(Axis.Y) : Blocks.SPRUCE_PLANKS.defaultBlockState());
		}
		// Panes take the shape of what is beside them, so they go in last
		for (int c : new int[] {-1, 1}) {
			BlockPos pane = part.pos(at, along, beam + 2, c);
			if (level.getBlockState(pane)
				.canBeReplaced())
				shaped(level, pane, Blocks.GLASS_PANE.defaultBlockState());
		}
	}

	/**
	 * The closed sides: the west end and the south-west corner of the hall, the wing's north end and its side towards the race, all
	 * timber-framed and mostly window. The wing's other side and the hall's north have only a low stone wall, for the camera.
	 */
	private static void walls(ServerLevel level, BlockPos at) {
		int west = HALL.last() - 1;
		for (int c = -HALL.reach(); c <= HALL.reach(); c++)
			panel(level, HALL.pos(at, west, 0, c), Math.abs(c) == HALL.reach() || Math.abs(c) == 2, HALL.beam(), HALL.across()
				.getAxis());
		for (int x = HALL.last() + 1; x <= HALL.last() + 4; x++)
			panel(level, HALL.pos(at, x, 0, HALL.reach()), x == HALL.last() + 4, HALL.beam(), Axis.X);
		int north = WING.last() - 1;
		for (int c = -WING.reach(); c <= WING.reach(); c++)
			if (Math.abs(c) > 1)
				panel(level, WING.pos(at, north, 0, c), Math.abs(c) == WING.reach() || Math.abs(c) == 2, WING.beam(), Axis.X);
		barnDoor(level, at, north);
		for (int z = WING.last(); z < 0; z++)
			panel(level, WING.pos(at, z, 0, -WING.reach()), Math.floorMod(z, 3) == 1, WING.beam(), Axis.Z);
		for (int z = WING.last() + 1; z < WING.frames()[0]; z++)
			low(level, WING.pos(at, z, 0, WING.reach()));
		for (int x = -9; x < -5; x++)
			low(level, HALL.pos(at, x, 0, -HALL.reach()));
	}

	private static void low(ServerLevel level, BlockPos foot) {
		place(level, foot, Blocks.STONE_BRICKS.defaultBlockState());
		place(level, foot.above(), Blocks.STONE_BRICK_SLAB.defaultBlockState());
	}

	/** One column of a timber-framed wall: stone and brick at its foot, a window between two rails, boards over it. */
	private static void panel(ServerLevel level, BlockPos foot, boolean post, int beam, Axis along) {
		for (int y = 0; y <= beam; y++) {
			BlockState state = y == 0 ? Blocks.STONE_BRICKS.defaultBlockState()
				: post ? log(Axis.Y)
					: y == 2 || y == 6 || y == beam ? log(along)
						: y == 1 ? Blocks.BRICKS.defaultBlockState()
							: y > 6 ? Blocks.SPRUCE_PLANKS.defaultBlockState() : Blocks.GLASS_PANE.defaultBlockState();
			BlockPos pos = foot.above(y);
			if (level.getBlockState(pos)
				.canBeReplaced() || level.getBlockState(pos)
					.is(Blocks.SPRUCE_STAIRS))
				shaped(level, pos, state);
		}
	}

	/** The wide door in the wing's north end that the ore comes in by, one leaf of it slid open. */
	private static void barnDoor(ServerLevel level, BlockPos at, int north) {
		for (int c = -1; c <= 1; c++) {
			for (int y = 5; y <= WING.beam(); y++)
				place(level, WING.pos(at, north, y, c), y == 5 ? log(Axis.X) : Blocks.SPRUCE_PLANKS.defaultBlockState());
			for (int y = 0; y < 5; y++)
				if (c == -1)
					place(level, WING.pos(at, north, y, c), (y % 4 == 0 ? Blocks.STRIPPED_DARK_OAK_WOOD : Blocks.DARK_OAK_PLANKS).defaultBlockState());
		}
	}

	/** A film set's lights: unseen, and only so bright that the machines read under the roof. */
	static void lights(ServerLevel level, BlockPos at) {
		for (Part part : FRAMED)
			for (int a = part.from() + 3; a < part.to(); a += 4)
				for (int side : new int[] {-3, 3})
					place(level, part.pos(at, a, 5, side), Blocks.LIGHT.defaultBlockState()
						.setValue(BlockStateProperties.LEVEL, 13));
	}

	/** Nothing the roof meets on its way, such as the chimney, is cut by it. */
	private static void place(ServerLevel level, BlockPos pos, BlockState state) {
		if (level.getBlockState(pos)
			.canBeReplaced())
			level.setBlock(pos, state, Block.UPDATE_ALL);
	}
}
