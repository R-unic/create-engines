package com.createengines.client;

import static com.createengines.client.ShowcaseRun.CY;
import static com.createengines.client.ShowcaseRun.CZ;
import static com.createengines.client.ShowcaseRunFilmTrain.slab;
import static com.createengines.client.ShowcaseRunFilmYard.shaped;
import static com.createengines.client.ShowcaseRunFilmYard.stairs;
import static com.createengines.client.ShowcaseRunWorks.axisState;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * The roofs of the film's buildings, all of one slate: slabs from the eaves, which lie shallow, then stairs up to the ridge, which is
 * steep. Their gable ends are closed with timber boards, and a lantern turret stands on the press hall's ridge. Where two roofs meet
 * the higher one stands, so the valleys fall where they would. {@link ShowcaseRunFilmHall} builds what is under them. Part of
 * {@link ShowcaseRunFilm}.
 */
final class ShowcaseRunFilmRoofs {

	/**
	 * One gabled part. Its ridge runs along x or z at {@code line}, its roof from {@code from} to {@code to}. The frames stand at
	 * {@code frames} with their posts {@code reach} to either side and their crossbeams at {@code beam}; the roof hangs over as far as
	 * {@code eaves}, and is steep from {@code steep} blocks beside the ridge.
	 */
	record Part(boolean alongX, int line, int from, int to, int beam, int reach, int eaves, int steep, int... frames) {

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

		/** The underside of the roof over a column in half blocks, or far below ground where it does not cover it. */
		int halves(int x, int z) {
			int along = alongX ? x : z;
			int off = Math.abs((alongX ? z : x) - line);
			if (along < from || along > to || off > eaves)
				return NONE;
			// It lies on the long beams over the posts. Half a block up for each block in, and a whole one where it is steep
			int foot = 2 * (beam + 2) + reach;
			return off > steep ? foot - off : foot - steep + 2 * (steep - off);
		}

		/** The block the roof is in over a column. */
		int height(int along, int across) {
			BlockPos column = pos(BlockPos.ZERO, along, 0, across);
			return Math.floorDiv(halves(column.getX(), column.getZ()), 2);
		}

		private boolean stair(int across) {
			return across != 0 && Math.abs(across) <= steep;
		}

		/** The upper side of what lies over a column, in half blocks. */
		private int top(int x, int z) {
			return halves(x, z) + (stair((alongX ? z : x) - line) ? 2 : 1);
		}
	}

	/** One stone for every roof of the set, dark enough for the timber to stand out from it. */
	private static final Block SLATE = Blocks.DEEPSLATE_BRICKS;
	static final Block SLATE_STAIRS = Blocks.DEEPSLATE_BRICK_STAIRS;
	static final Block SLATE_SLAB = Blocks.DEEPSLATE_BRICK_SLAB;
	private static final Block SLATE_WALL = Blocks.DEEPSLATE_BRICK_WALL;
	private static final int NONE = -1000;
	/** The height of the ore wing's crossbeams, which the bunker hangs from. */
	static final int WING_BEAM = CY + 7;
	/** The hall is the steeper by a block, so that its ridge and the wing's meet at one height. */
	static final Part HALL = new Part(true, CZ, -24, 1, CY + 6, 5, 7, 5, -4, -10, -22);
	static final Part WING = new Part(false, ShowcaseRunFilmWing.LINE, -17, CZ, WING_BEAM, 5, 7, 3, -2, -8, -14);
	static final Part TOWER = new Part(false, ShowcaseRunFilmWing.LINE, -12, -4, CY + 11, 4, 5, 2);
	static final Part SHOP = new Part(true, -14, 1, 16, CY + 2, 4, 5, 2, 14, 3);
	static final Part MILL = new Part(true, 7, 22, 35, CY + 3, 4, 5, 2, 33, 24);
	static final Part[] PARTS = {HALL, WING, TOWER, SHOP, MILL};
	/** The parts that stand on posts of their own; the tower stands on the wing. */
	static final Part[] FRAMED = {HALL, WING, SHOP, MILL};

	/** Where the turret stands along the hall's ridge. */
	private static final int TURRET = -9;
	/** A roof this much lower, in half blocks, leaves the end of the one beside it in the open. */
	private static final int OPEN = 4;

	private ShowcaseRunFilmRoofs() {
	}

	static void build(ServerLevel level, BlockPos at) {
		for (Part part : PARTS)
			roof(level, at, part);
		for (Part part : PARTS)
			posts(level, at, part);
		turret(level, HALL.pos(at, TURRET, HALL.height(TURRET, 0), 0));
	}

	static BlockState slate(SlabType type) {
		return slab(SLATE_SLAB, type);
	}

	/** The highest roof over a column, in half blocks. */
	static int highest(int x, int z) {
		int highest = NONE;
		for (Part part : PARTS)
			highest = Math.max(highest, part.halves(x, z));
		return highest;
	}

	/** Slate where no other part stands over this one, and boards along the ends that are in the open. */
	private static void roof(ServerLevel level, BlockPos at, Part part) {
		for (int a = part.from(); a <= part.to(); a++)
			for (int c = -part.eaves(); c <= part.eaves(); c++) {
				BlockPos column = part.pos(BlockPos.ZERO, a, 0, c);
				int halves = part.halves(column.getX(), column.getZ());
				if (halves < highest(column.getX(), column.getZ()))
					continue;
				BlockPos pos = part.pos(at, a, Math.floorDiv(halves, 2), c);
				if (open(part, a, c, halves)) {
					lay(level, pos, part, c, halves, Blocks.SPRUCE_STAIRS, Blocks.SPRUCE_SLAB);
					board(level, pos, part, c, halves);
					continue;
				}
				boolean gap = gap(column, halves);
				if (gap && halves % 2 != 0)
					place(level, pos, slate(SlabType.DOUBLE));
				else if (gap)
					place(level, pos.below(), SLATE.defaultBlockState());
				lay(level, pos, part, c, halves, SLATE_STAIRS, SLATE_SLAB);
			}
	}

	private static void lay(ServerLevel level, BlockPos pos, Part part, int c, int halves, Block stair, Block slab) {
		if (!level.getBlockState(pos)
			.canBeReplaced())
			return;
		if (part.stair(c))
			shaped(level, pos, stairs(stair, inwards(part, c), false));
		else
			level.setBlock(pos, slab(slab, halves % 2 == 0 ? SlabType.BOTTOM : SlabType.TOP), Block.UPDATE_ALL);
	}

	/** Towards the ridge. */
	private static Direction inwards(Part part, int c) {
		return c < 0 ? part.across() : part.across()
			.getOpposite();
	}

	/** Whether a roof ends here with nothing beside it, or only a much lower one. */
	private static boolean open(Part part, int a, int c, int halves) {
		if (a != part.from() && a != part.to())
			return false;
		BlockPos beyond = part.pos(BlockPos.ZERO, a == part.from() ? a - 1 : a + 1, 0, c);
		return highest(beyond.getX(), beyond.getZ()) < halves - OPEN;
	}

	/** The gable's board is as deep again under the roof's edge, and stands up at the ridge. */
	private static void board(ServerLevel level, BlockPos pos, Part part, int c, int halves) {
		if (c == 0) {
			level.setBlock(pos, slab(Blocks.SPRUCE_SLAB, SlabType.DOUBLE), Block.UPDATE_ALL);
			place(level, pos.below(), Blocks.SPRUCE_PLANKS.defaultBlockState());
		} else if (part.stair(c))
			place(level, pos.below(), stairs(Blocks.SPRUCE_STAIRS, inwards(part, c).getOpposite(), true));
		else if (halves % 2 == 0)
			place(level, pos.below(), slab(Blocks.SPRUCE_SLAB, SlabType.TOP));
		else
			level.setBlock(pos, slab(Blocks.SPRUCE_SLAB, SlabType.DOUBLE), Block.UPDATE_ALL);
	}

	/** Whether the roof beside a column, in a valley, stops short of its underside. */
	private static boolean gap(BlockPos column, int halves) {
		for (Direction side : Direction.Plane.HORIZONTAL) {
			BlockPos beside = column.relative(side);
			int highest = highest(beside.getX(), beside.getZ());
			for (Part part : PARTS)
				if (part.halves(beside.getX(), beside.getZ()) == highest && highest != NONE) {
					int lacking = halves - part.top(beside.getX(), beside.getZ());
					if (lacking > 0 && lacking <= 2)
						return true;
				}
		}
		return false;
	}

	/** The posts that hold a roof up off its crossbeams, and the beam under its ridge. */
	private static void posts(ServerLevel level, BlockPos at, Part part) {
		for (int a : part.frames())
			for (int c : new int[] {-3, 0, 3})
				for (int y = part.beam() + 1; y < part.height(a, c); y++)
					place(level, part.pos(at, a, y, c), axisState(ShowcaseRunFilmHall.TIMBER, Axis.Y));
		for (int a = part.from() + 1; a < part.to(); a++) {
			BlockPos column = part.pos(BlockPos.ZERO, a, 0, 0);
			if (part.halves(column.getX(), column.getZ()) == highest(column.getX(), column.getZ()))
				place(level, part.pos(at, a, part.height(a, 0) - 1, 0), axisState(ShowcaseRunFilmHall.TIMBER, part.along()
					.getAxis()));
		}
	}

	/** A small turret astride a ridge, glazed on all sides with a lantern in it, under a pointed roof that hangs well over. */
	private static void turret(ServerLevel level, BlockPos ridge) {
		for (int x = -2; x <= 2; x++)
			for (int z = -2; z <= 2; z++) {
				BlockPos foot = ridge.offset(x, 0, z);
				int out = Math.max(Math.abs(x), Math.abs(z));
				if (out == 2)
					level.setBlock(foot.above(), slate(SlabType.TOP), Block.UPDATE_ALL);
				if (out != 1)
					continue;
				boolean corner = x != 0 && z != 0;
				BlockState post = axisState(ShowcaseRunFilmHall.TIMBER, Axis.Y);
				level.setBlock(foot, corner ? post : Blocks.SPRUCE_PLANKS.defaultBlockState(), Block.UPDATE_ALL);
				if (corner)
					level.setBlock(foot.above(), post, Block.UPDATE_ALL);
			}
		level.setBlock(ridge.above(2), SLATE.defaultBlockState(), Block.UPDATE_ALL);
		for (Direction side : Direction.Plane.HORIZONTAL) {
			shaped(level, ridge.above()
				.relative(side), Blocks.GLASS_PANE.defaultBlockState());
			level.setBlock(ridge.above(2)
				.relative(side), stairs(SLATE_STAIRS, side.getOpposite(), false), Block.UPDATE_ALL);
		}
		// A corner's stairs turn with the two beside them, so they go in after those
		for (int x : new int[] {-1, 1})
			for (int z : new int[] {-1, 1})
				shaped(level, ridge.offset(x, 2, z), stairs(SLATE_STAIRS, x < 0 ? Direction.EAST : Direction.WEST, false));
		level.setBlock(ridge.above(), Blocks.LANTERN.defaultBlockState()
			.setValue(LanternBlock.HANGING, true), Block.UPDATE_ALL);
		level.setBlock(ridge.above(3), SLATE_WALL.defaultBlockState(), Block.UPDATE_ALL);
		level.setBlock(ridge.above(4), Blocks.LIGHTNING_ROD.defaultBlockState(), Block.UPDATE_ALL);
	}

	/** Nothing the roof meets on its way, such as the chimney, is cut by it. */
	static void place(ServerLevel level, BlockPos pos, BlockState state) {
		if (level.getBlockState(pos)
			.canBeReplaced())
			level.setBlock(pos, state, Block.UPDATE_ALL);
	}
}
