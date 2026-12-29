package com.createengines.client;

import static com.createengines.client.ShowcaseRun.CZ;
import static com.createengines.client.ShowcaseRun.set;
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
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * The film's railway: a siding past the works' loading dock, west over the meadow on ballast and out across the low land on a
 * stone viaduct. The train on it is {@link ShowcaseRunFilmTrain}'s. Part of {@link ShowcaseRunFilm}.
 */
final class ShowcaseRunFilmRails {

	/** The track's line. The dock's edge is three blocks north of it, so a train three wide passes with a block to spare. */
	static final int RAIL = CZ + 10;
	/** Where the siding ends at a buffer, and how far west the track goes. */
	private static final int EAST_END = 21;
	static final int WEST_END = -205;
	private static final int DOCK_EDGE = RAIL - 3;
	private static final int DOCK_WEST = -13;
	private static final int DOCK_EAST = 6;
	/** Ground this far under the track or more is crossed on arches, less on a bank. */
	private static final int ARCHES = 4;
	private static final int SPAN = 11;
	private static final int PIER = 3;
	/** How far the arch comes down in each column of its opening. */
	private static final int[] ARCH = {4, 2, 1, 0, 0, 1, 2, 4};

	/** No tree stands nearer the open line than this, as beside a real one: the train is seen, and not only from its own track. */
	private static final int VERGE = 8;

	private ShowcaseRunFilmRails() {
	}

	static void build(ServerLevel level, BlockPos at) {
		// The track is far longer than what the player's view keeps loaded, and a train only runs over track that is
		ShowcaseRun.command(level.getServer(), String.format(Locale.ROOT, "forceload add %d %d %d %d", at.getX() + WEST_END - 16, at.getZ() + RAIL - VERGE,
			at.getX() + EAST_END + 16, at.getZ() + RAIL + VERGE));
		RandomSource random = RandomSource.create(31);
		verge(level, at);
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
		for (int z = x < DOCK_WEST - 14 ? RAIL - 3 : RAIL - 2; z <= RAIL + 3; z++)
			for (int y = 26; y >= 0; y--)
				if (!level.getBlockState(at.offset(x, y, z))
					.isAir())
					level.setBlock(at.offset(x, y, z), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
	}

	/** Fells the trees beside the open line, west of the hall, with the crowns that are left hanging over from them. */
	private static void verge(ServerLevel level, BlockPos at) {
		for (int reach : new int[] {VERGE, VERGE + 4})
			for (BlockPos pos : BlockPos.betweenClosed(at.offset(WEST_END, -20, RAIL - reach), at.offset(DOCK_WEST - 15, 34, RAIL + reach))) {
				BlockState state = level.getBlockState(pos);
				if (reach == VERGE ? state.is(BlockTags.LOGS) || state.is(BlockTags.LEAVES)
					: state.is(BlockTags.LEAVES) && !ShowcaseRunFilmYard.trunkNear(level, pos))
					level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
			}
	}

	private static void bed(ServerLevel level, BlockPos at, int x, RandomSource random) {
		int low = 0;
		for (int side : new int[] {-2, 0, 2})
			low = Math.min(low, ShowcaseRunFilmYard.ground(level, at.getX() + x, at.getZ() + RAIL + side) - at.getY());
		boolean arches = -low >= ARCHES;
		for (int z = RAIL - 2; z <= RAIL + 2; z++) {
			boolean shoulder = Math.abs(z - RAIL) == 2;
			BlockState top = arches && shoulder ? Blocks.POLISHED_ANDESITE.defaultBlockState()
				: (shoulder ? random.nextInt(3) == 0 ? Blocks.GRASS_BLOCK : Blocks.COARSE_DIRT : random.nextInt(5) == 0 ? Blocks.COBBLESTONE
					: Blocks.GRAVEL).defaultBlockState();
			set(level, at, x, -1, z, top);
			if (!arches)
				for (int y = -2; y >= -2 - ARCHES && !level.getBlockState(at.offset(x, y, z))
					.isSolid(); y--)
					set(level, at, x, y, z, Blocks.DIRT.defaultBlockState());
		}
		if (arches)
			viaduct(level, at, x, random);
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
		for (int x : new int[] {DOCK_WEST, DOCK_EAST}) {
			for (int y = 1; y <= 3; y++)
				ShowcaseRunFilmYard.shaped(level, at.offset(x, y, DOCK_EDGE - 1), Blocks.SPRUCE_FENCE.defaultBlockState());
			set(level, at, x, 4, DOCK_EDGE - 1, axisState(Blocks.STRIPPED_SPRUCE_LOG, Axis.Z));
			set(level, at, x, 4, DOCK_EDGE, stairs(Blocks.SPRUCE_STAIRS, Direction.NORTH, true));
			set(level, at, x, 3, DOCK_EDGE, Blocks.LANTERN.defaultBlockState()
				.setValue(LanternBlock.HANGING, true));
		}
		int[][] barrels = {{-11, 1, 0}, {-10, 1, 0}, {-10, 1, 1}, {-10, 2, 0}, {-7, 1, 0}};
		for (int i = 0; i < barrels.length; i++)
			set(level, at, barrels[i][0], barrels[i][1], DOCK_EDGE - 1 + barrels[i][2], Blocks.BARREL.defaultBlockState()
				.setValue(BlockStateProperties.FACING, i % 2 == 0 ? Direction.UP : Direction.SOUTH));
		set(level, at, -8, 1, DOCK_EDGE - 1, AllBlocks.INDUSTRIAL_IRON_BLOCK.getDefaultState());
		set(level, at, -8, 2, DOCK_EDGE - 1, Blocks.HEAVY_WEIGHTED_PRESSURE_PLATE.defaultBlockState());
	}
}
