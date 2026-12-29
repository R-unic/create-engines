package com.createengines.client;

import static com.createengines.client.ShowcaseRun.CZ;
import static com.createengines.client.ShowcaseRun.set;
import static com.createengines.client.ShowcaseRunFilmYard.pick;
import static com.createengines.client.ShowcaseRunFilmYard.stairs;
import static com.createengines.client.ShowcaseRunWorks.axisState;

import java.util.Locale;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.trains.track.TrackBlock;
import com.simibubi.create.content.trains.track.TrackShape;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

/**
 * The film's railway: a siding past the works' loading dock, west over the meadow on ballast and out across the low land on a
 * stone viaduct. What stands beside it is {@link ShowcaseRunFilmLineside}'s, and the train on it {@link ShowcaseRunFilmTrain}'s. Part of {@link ShowcaseRunFilm}.
 */
final class ShowcaseRunFilmRails {

	/** The track's line. The dock's edge is three blocks north of it, so a train three wide passes with a block to spare. */
	static final int RAIL = CZ + 10;
	/**
	 * Where the line ends at a buffer, and how far west it goes: both past what any camera draws (12 chunks), so neither end is ever
	 * in a picture. The train is held at {@link ShowcaseRunFilmTrainDriver}'s mark, well short of the western one.
	 */
	static final int EAST_END = 230;
	static final int WEST_END = -460;
	/** Where the yard's open ground ends to the east; the line goes on alone past it. */
	private static final int YARD_EAST = 35;
	/** The hall's eaves and the dock end east of this. */
	private static final int WEST_OF_HALL = -28;
	private static final int DOCK_EDGE = RAIL - 3;
	private static final int DOCK_WEST = -18;
	private static final int DOCK_EAST = 6;
	/** How far south of the line the meadow is open, so the train is seen whole from there. */
	private static final int MEADOW = 26;
	/** The levelled ground ends about here, and the siding goes on past it into the trees. */
	private static final int EAST_OF_YARD = 17;
	/** Ground this far under the track or more is crossed on arches, less on a bank. */
	private static final int ARCHES = 4;
	static final int SPAN = 11;
	private static final int PIER = 3;
	/** How far the arch comes down in each column of its opening. */
	private static final int[] ARCH = {4, 2, 1, 0, 0, 1, 2, 4};

	/** No tree stands nearer the open line than this, as beside a real one: the train is seen, and not only from its own track. */
	private static final int VERGE = 8;

	/** Where along the line the ballast has run out over the grass, in stretches and not in spots. */
	private static final SimplexNoise SPILL = new SimplexNoise(RandomSource.create(44));

	private ShowcaseRunFilmRails() {
	}

	static void build(ServerLevel level, BlockPos at) {
		// The track is far longer than what the player's view keeps loaded, and a train only runs over track that is
		ShowcaseRun.command(level.getServer(), String.format(Locale.ROOT, "forceload add %d %d %d %d", at.getX() + WEST_END - 16, at.getZ() + RAIL - VERGE,
			at.getX() + EAST_END + 16, at.getZ() + RAIL + VERGE));
		RandomSource random = RandomSource.create(31);
		// Everything within the verge west of the hall, on the far side of the race too
		ShowcaseRunFilmYard.fell(level, at.offset(WEST_END, -20, RAIL - VERGE), at.offset(WEST_OF_HALL, 34, RAIL + VERGE));
		ShowcaseRunFilmYard.fell(level, at.offset(EAST_OF_YARD, -20, RAIL - VERGE), at.offset(EAST_END + 3, 34, RAIL + VERGE));
		ShowcaseRunFilmYard.fell(level, at.offset(WEST_OF_HALL, -20, RAIL + VERGE), at.offset(YARD_EAST, 34, RAIL + MEADOW));
		for (int x = WEST_END; x <= EAST_END; x++) {
			clear(level, at, x);
			bed(level, at, x, random);
		}
		track(level, at);
		buffer(level, at);
		dock(level, at);
	}

	static void track(ServerLevel level, BlockPos at) {
		for (int x = WEST_END; x <= EAST_END; x++)
			set(level, at, x, 0, RAIL, AllBlocks.TRACK.getDefaultState()
				.setValue(TrackBlock.SHAPE, TrackShape.XO));
	}

	/** Nothing grows, stands or hangs over the line. */
	private static void clear(ServerLevel level, BlockPos at, int x) {
		// Beside the dock only as wide as the train: the works' hatch and the hall's eaves are there
		for (int z = x < WEST_OF_HALL ? RAIL - 3 : RAIL - 2; z <= RAIL + 3; z++)
			for (int y = 26; y >= 0; y--)
				if (!level.getBlockState(at.offset(x, y, z))
					.isAir())
					level.setBlock(at.offset(x, y, z), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
	}

	/**
	 * Ballast, which wears to grit and weeds towards its edges and spills a little past them. Low ground under it is made up to a bank
	 * that slopes away on both sides, or left to the viaduct where it is lower than that.
	 */
	private static void bed(ServerLevel level, BlockPos at, int x, RandomSource random) {
		int low = 0;
		for (int side : new int[] {-2, 0, 2})
			low = Math.min(low, ShowcaseRunFilmYard.ground(level, at.getX() + x, at.getZ() + RAIL + side) - at.getY());
		boolean arches = -low >= ARCHES;
		for (int z = RAIL - 2; z <= RAIL + 2; z++) {
			boolean shoulder = Math.abs(z - RAIL) == 2;
			set(level, at, x, -1, z, shoulder && arches ? Blocks.POLISHED_ANDESITE.defaultBlockState()
				: shoulder ? pick(random, Blocks.GRAVEL, Blocks.GRAVEL, Blocks.GRAVEL, Blocks.GRAVEL, Blocks.COBBLESTONE, Blocks.ANDESITE)
					: pick(random, Blocks.GRAVEL, Blocks.GRAVEL, Blocks.GRAVEL, Blocks.GRAVEL, Blocks.COBBLESTONE, Blocks.ANDESITE, Blocks.TUFF));
			if (!arches)
				for (int y = -2; y >= -2 - ARCHES && !level.getBlockState(at.offset(x, y, z))
					.isSolid(); y--)
					set(level, at, x, y, z, Blocks.DIRT.defaultBlockState());
			if (shoulder && !arches)
				litter(level, at.offset(x, 0, z), random);
		}
		if (arches) {
			viaduct(level, at, x, random);
			return;
		}
		for (int side : new int[] {-1, 1})
			if (side > 0 || x < DOCK_WEST - 2 || x > DOCK_EAST + 2)
				bank(level, at, x, side, random);
	}

	/** The side of the line's bank: a block down for each block out, until it meets the ground. */
	private static void bank(ServerLevel level, BlockPos at, int x, int side, RandomSource random) {
		for (int out = 3; out <= 3 + ARCHES; out++) {
			int z = RAIL + side * out;
			int ground = ShowcaseRunFilmYard.top(level, at, x, z);
			int top = 3 - out;
			if (ground > top)
				return;
			for (int y = ground - 1; y < top; y++)
				set(level, at, x, y, z, Blocks.DIRT.defaultBlockState());
			boolean spilt = out == 3 && SPILL.getValue(x * 0.17, side * 9) > -0.15;
			set(level, at, x, top - 1, z, spilt ? Blocks.GRAVEL.defaultBlockState() : Blocks.GRASS_BLOCK.defaultBlockState());
			set(level, at, x, top, z, (!spilt && random.nextInt(3) == 0 ? Blocks.SHORT_GRASS : Blocks.AIR).defaultBlockState());
		}
	}

	/** Loose stones on the ballast's shoulder, and here and there a tuft that has come up through it. */
	private static void litter(ServerLevel level, BlockPos pos, RandomSource random) {
		int roll = random.nextInt(24);
		if (roll < 2)
			level.setBlock(pos, Blocks.STONE_BUTTON.defaultBlockState()
				.setValue(ButtonBlock.FACE, AttachFace.FLOOR)
				.setValue(ButtonBlock.FACING, random.nextBoolean() ? Direction.NORTH : Direction.EAST), Block.UPDATE_ALL);
		else if (roll == 2) {
			level.setBlock(pos.below(), Blocks.COARSE_DIRT.defaultBlockState(), Block.UPDATE_ALL);
			level.setBlock(pos, pick(random, Blocks.SHORT_GRASS, Blocks.SHORT_GRASS, Blocks.DEAD_BUSH), Block.UPDATE_ALL);
		}
	}

	private static BlockState stone(RandomSource random) {
		int roll = random.nextInt(12);
		return (roll < 7 ? Blocks.STONE_BRICKS : roll < 9 ? Blocks.CRACKED_STONE_BRICKS : roll < 11 ? Blocks.MOSSY_STONE_BRICKS : Blocks.ANDESITE)
			.defaultBlockState();
	}

	/** One slice of the viaduct: a pier down to the ground, or a column of the arch between two piers, with a parapet over both. */
	private static void viaduct(ServerLevel level, BlockPos at, int x, RandomSource random) {
		int along = Math.floorMod(x, SPAN);
		for (int side : new int[] {-3, 3}) {
			set(level, at, x, -1, RAIL + side, stairs(Blocks.STONE_BRICK_STAIRS, side < 0 ? Direction.SOUTH : Direction.NORTH, true));
			set(level, at, x, 0, RAIL + side, along == PIER / 2 ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState()
				: Blocks.STONE_BRICK_SLAB.defaultBlockState());
		}
		for (int z = RAIL - 2; z <= RAIL + 2; z++) {
			if (along < PIER) {
				for (int y = -2; y > -60; y--) {
					// The foot spreads, so a tall pier does not stand on a pin
					boolean ledge = y == -7;
					if (level.getBlockState(at.offset(x, y, z))
						.isSolid() && y < -4)
						break;
					set(level, at, x, y, z, ledge ? Blocks.POLISHED_ANDESITE.defaultBlockState() : stone(random));
					if (Math.abs(z - RAIL) == 2 && (ledge || y < -14))
						set(level, at, x, y, z + (z < RAIL ? -1 : 1), ledge ? stairs(Blocks.STONE_BRICK_STAIRS, z < RAIL ? Direction.SOUTH
							: Direction.NORTH, true) : stone(random));
				}
				continue;
			}
			int column = along - PIER;
			int depth = ARCH[column];
			for (int y = -2; y >= -2 - depth; y--)
				set(level, at, x, y, z, y == -2 - depth && depth > 0
					? stairs(Blocks.STONE_BRICK_STAIRS, column < ARCH.length / 2 ? Direction.WEST : Direction.EAST, true) : stone(random));
		}
	}

	/** The siding's end: two posts, a beam with a lamp on it, and ballast heaped against them. */
	private static void buffer(ServerLevel level, BlockPos at) {
		int x = EAST_END + 1;
		for (int side : new int[] {-1, 1}) {
			set(level, at, x, 0, RAIL + side, axisState(Blocks.STRIPPED_SPRUCE_LOG, Axis.Y));
			set(level, at, x + 1, 0, RAIL + side, stairs(Blocks.SPRUCE_STAIRS, Direction.WEST, false));
		}
		set(level, at, x, 0, RAIL, Blocks.GRAVEL.defaultBlockState());
		for (int z = RAIL - 2; z <= RAIL + 2; z++)
			set(level, at, x, 1, z, axisState(Blocks.STRIPPED_SPRUCE_LOG, Axis.Z));
		set(level, at, x, 2, RAIL, Blocks.LANTERN.defaultBlockState());
	}

	/** A timber dock on stone between the hall and the track, where the plate waits for the train. */
	private static void dock(ServerLevel level, BlockPos at) {
		for (int x = DOCK_WEST; x <= DOCK_EAST; x++) {
			set(level, at, x, 0, DOCK_EDGE, Blocks.POLISHED_ANDESITE.defaultBlockState());
			if (level.getBlockState(at.offset(x, 0, DOCK_EDGE - 1))
				.canBeReplaced())
				set(level, at, x, 0, DOCK_EDGE - 1, axisState(Blocks.STRIPPED_SPRUCE_LOG, Axis.X));
		}
		for (int z : new int[] {DOCK_EDGE - 1, DOCK_EDGE})
			set(level, at, DOCK_WEST - 1, 0, z, stairs(Blocks.POLISHED_ANDESITE_STAIRS, Direction.EAST, false));
		// Two lamps on posts, and the plate and crates that wait there
		for (int x : new int[] {DOCK_WEST, -9, DOCK_EAST}) {
			for (int y = 1; y <= 3; y++)
				ShowcaseRunFilmYard.shaped(level, at.offset(x, y, DOCK_EDGE - 1), Blocks.SPRUCE_FENCE.defaultBlockState());
			set(level, at, x, 4, DOCK_EDGE - 1, axisState(Blocks.STRIPPED_SPRUCE_LOG, Axis.Z));
			set(level, at, x, 4, DOCK_EDGE, stairs(Blocks.SPRUCE_STAIRS, Direction.NORTH, true));
			set(level, at, x, 3, DOCK_EDGE, Blocks.LANTERN.defaultBlockState()
				.setValue(LanternBlock.HANGING, true));
		}
		int[][] barrels = {{-7, 1, 0}, {-6, 1, 0}, {-6, 1, 1}, {-6, 2, 0}, {-5, 1, 0}};
		for (int i = 0; i < barrels.length; i++)
			set(level, at, barrels[i][0], barrels[i][1], DOCK_EDGE - 1 + barrels[i][2], Blocks.BARREL.defaultBlockState()
				.setValue(BlockStateProperties.FACING, i % 2 == 0 ? Direction.UP : Direction.SOUTH));
		set(level, at, -8, 1, DOCK_EDGE - 1, AllBlocks.INDUSTRIAL_IRON_BLOCK.getDefaultState());
		set(level, at, -8, 2, DOCK_EDGE - 1, Blocks.HEAVY_WEIGHTED_PRESSURE_PLATE.defaultBlockState());
	}
}
