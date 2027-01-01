package com.createengines.client;

import static com.createengines.client.ShowcaseRunFilmRoofs.FRAMED;
import static com.createengines.client.ShowcaseRunFilmRoofs.HALL;
import static com.createengines.client.ShowcaseRunFilmRoofs.MILL;
import static com.createengines.client.ShowcaseRunFilmRoofs.PARTS;
import static com.createengines.client.ShowcaseRunFilmRoofs.SHOP;
import static com.createengines.client.ShowcaseRunFilmRoofs.TOWER;
import static com.createengines.client.ShowcaseRunFilmRoofs.WING;
import static com.createengines.client.ShowcaseRunFilmRoofs.highest;
import static com.createengines.client.ShowcaseRunFilmRoofs.place;
import static com.createengines.client.ShowcaseRunFilmYard.shaped;
import static com.createengines.client.ShowcaseRunFilmYard.stairs;
import static com.createengines.client.ShowcaseRunWorks.axisState;

import com.createengines.client.ShowcaseRunFilmRoofs.Part;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * The mill over the film's works, in three parts: the press hall along the line shaft, the ore wing that meets it at a right angle,
 * and a tower over the crusher; and the two small roofs that stand by themselves, the fitter's shop and the sleeper mill. This is
 * their timber frames, with plaster and windows between them; the sides towards the camera stay open. The roofs are
 * {@link ShowcaseRunFilmRoofs}. Part of {@link ShowcaseRunFilm}.
 */
final class ShowcaseRunFilmHall {

	/** The posts and beams of every building: dark, so that the copper and brass of the engines stand out from it. */
	static final Block TIMBER = Blocks.STRIPPED_DARK_OAK_LOG;
	/** What props them, and the braces under the small roofs. */
	static final Block BRACE = Blocks.DARK_OAK_STAIRS;
	/** Between the timbers of a wall. */
	static final Block PLASTER = Blocks.MUSHROOM_STEM;

	private ShowcaseRunFilmHall() {
	}

	static void build(ServerLevel level, BlockPos at) {
		ShowcaseRunFilmRoofs.build(level, at);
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
		return axisState(TIMBER, axis);
	}

	/** Timber frames on stone feet with knee braces, two long beams over them, and lanterns. */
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
					put(level, part.pos(at, a, beam - 1, post - side), stairs(BRACE, out, true));
					put(level, part.pos(at, a, beam, post + side), stairs(BRACE, out.getOpposite(), true));
					for (int by : new int[] {-1, 1})
						put(level, part.pos(at, a + by, beam, post), stairs(BRACE, by < 0 ? along : along.getOpposite(), true));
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

	/** Plaster between a roof and the lower one it stands over, with a row of small windows where there is room for one. */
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
				int top = part.height(a, c);
				int under = -1000;
				for (Part other : PARTS)
					if (other != part && other.beam() < part.beam())
						under = Math.max(under, Math.floorDiv(other.halves(column.getX(), column.getZ()), 2));
				if (under < 0 || highest(column.getX(), column.getZ()) != part.halves(column.getX(), column.getZ()))
					continue;
				boolean post = side && end || !end && (a - first) % 4 == 0;
				for (int y = under; y < top; y++)
					place(level, part.pos(at, a, y, c), post ? log(Axis.Y) : top - under >= 4 && y >= top - 3 && y < top - 1
						? Blocks.BROWN_STAINED_GLASS.defaultBlockState() : PLASTER.defaultBlockState());
			}
	}

	/**
	 * Plaster in the triangle under a gable, up to its own roof, with a post in the middle, two more in a wide one, and a window to
	 * either side of the middle.
	 */
	private static void gable(ServerLevel level, BlockPos at, Part part, int along) {
		int sill = part.beam() + 2;
		int panes = part.height(along, 1) - sill >= 4 ? 2 : 1;
		for (int c = -part.reach(); c <= part.reach(); c++)
			for (int y = part.beam() + 1; y < part.height(along, c); y++)
				if (Math.abs(c) != 1 || y < sill || y >= sill + panes)
					place(level, part.pos(at, along, y, c), c == 0 || Math.abs(c) == 3 && part.reach() > 4 ? log(Axis.Y)
						: PLASTER.defaultBlockState());
		// Panes take the shape of what is beside them, so they go in last
		for (int c : new int[] {-1, 1})
			for (int y = sill; y < sill + panes; y++) {
				BlockPos pane = part.pos(at, along, y, c);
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

	/** One column of a timber-framed wall: stone and brick at its foot, a window between two rails, plaster over it. */
	private static void panel(ServerLevel level, BlockPos foot, boolean post, int beam, Axis along) {
		for (int y = 0; y <= beam; y++) {
			BlockState state = y == 0 ? Blocks.STONE_BRICKS.defaultBlockState()
				: post ? log(Axis.Y)
					: y == 2 || y == 6 || y == beam ? log(along)
						: y == 1 ? Blocks.BRICKS.defaultBlockState()
							: y > 6 ? PLASTER.defaultBlockState() : Blocks.GLASS_PANE.defaultBlockState();
			BlockPos pos = foot.above(y);
			if (level.getBlockState(pos)
				.canBeReplaced() || level.getBlockState(pos)
					.is(BRACE))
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
						.setValue(BlockStateProperties.LEVEL, 15));
	}
}
