package com.createengines.client;

import static com.createengines.client.ShowcaseRun.CZ;
import static com.createengines.client.ShowcaseRun.set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

/**
 * The ground the film's machines stand on: a worn yard that runs out into the hillside, with bushes, boulders and lamp posts
 * along its edge. Part of {@link ShowcaseRunFilm}.
 */
final class ShowcaseRunFilmYard {

	/**
	 * The ground the engine and the works, the ore wing, the fitter's shop and the sleeper mill cover (west, east, north and south), and how far
	 * past it the yard reaches.
	 */
	private static final int[][] GROUNDS = {{-28, 16, CZ - 4, CZ + 5}, {-22, -10, -17, CZ - 4}, {2, 15, -18, -10}, {23, 34, 3, 10}};
	/** The truck's track from the shop's door out to the east: level like the rest, but earth. */
	private static final int[] TRACK = {2, 46, -7, -3};
	private static final int WEST = -28;
	private static final int EAST = 46;
	private static final int NORTH = -18;
	private static final int SOUTH = CZ + 5;
	private static final int BLEND = 14;
	/** Fewer leaves than this round the top of a trunk, and its crown has been cut into. */
	private static final int WHOLE_CROWN = 30;

	private ShowcaseRunFilmYard() {
	}

	static BlockState stairs(Block block, Direction towards, boolean upsideDown) {
		return block.defaultBlockState()
			.setValue(StairBlock.FACING, towards)
			.setValue(StairBlock.HALF, upsideDown ? Half.TOP : Half.BOTTOM);
	}

	/** Places a block in the shape its neighbours give it (a stair's corner, a wall's or a fence's arms). */
	static void shaped(ServerLevel level, BlockPos pos, BlockState state) {
		level.setBlock(pos, Block.updateFromNeighbourShapes(state, level, pos), Block.UPDATE_ALL);
	}

	/** The height of natural ground at a column, whatever trees stand on it: the first free block. */
	static int ground(ServerLevel level, int x, int z) {
		var chunks = level.getChunkSource();
		return chunks.getGenerator()
			.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, chunks.randomState());
	}

	/** How far a column is from the ground the machines cover; 0 on it. */
	private static double paved(int x, int z) {
		double nearest = Double.MAX_VALUE;
		for (int[] ground : GROUNDS)
			nearest = Math.min(nearest, away(ground, x, z));
		return nearest;
	}

	private static double away(int[] ground, int x, int z) {
		return Math.hypot(Math.max(0, Math.max(ground[0] - x, x - ground[1])), Math.max(0, Math.max(ground[2] - z, z - ground[3])));
	}

	/** The same, with the track counted. */
	static double away(int x, int z) {
		return Math.min(paved(x, z), away(TRACK, x, z));
	}

	/** Whether a wheel runs over a column of the track. */
	private static boolean rut(int x, int z) {
		return away(TRACK, x, z) == 0 && Math.abs(2 * z - TRACK[2] - TRACK[3]) == 4;
	}

	/** Three blocks side by side across a line along x: what a wagon or a truck is built of. */
	static void across(ServerLevel level, BlockPos at, int x, int y, BlockState state) {
		for (int side = -1; side <= 1; side++)
			set(level, at, x, y, side, state);
	}

	/** The first free block over the ground as it now is at a column, trees left out; both are from the engine's corner. */
	static int top(ServerLevel level, BlockPos at, int x, int z) {
		int y = 24;
		while (y > -30) {
			BlockState under = level.getBlockState(at.offset(x, y - 1, z));
			if (under.isSolid() && !under.is(BlockTags.LOGS) && !under.is(BlockTags.LEAVES))
				return y;
			y--;
		}
		return y;
	}

	/** Fells the trees between two corners, with the crowns that are left hanging out past them and the trunks that lost theirs. */
	static void fell(ServerLevel level, BlockPos from, BlockPos to) {
		for (int margin : new int[] {0, 4})
			for (BlockPos pos : BlockPos.betweenClosed(from.offset(-margin, 0, -margin), to.offset(margin, 0, margin))) {
				BlockState state = level.getBlockState(pos);
				if (state.is(BlockTags.LEAVES) && (margin == 0 || !trunkNear(level, pos)) || margin == 0 && state.is(BlockTags.LOGS))
					level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
			}
		for (BlockPos pos : BlockPos.betweenClosed(from.offset(-4, 0, -4), to.offset(4, 0, 4)))
			bareTrunk(level, pos);
	}

	/** Takes down a trunk that has hardly a leaf left round its upper half, from its top log. */
	private static void bareTrunk(ServerLevel level, BlockPos top) {
		BlockState log = level.getBlockState(top);
		// A stripped one is a building's post
		if (!log.is(BlockTags.LOGS) || log.is(Blocks.STRIPPED_SPRUCE_LOG) || level.getBlockState(top.above())
			.is(BlockTags.LOGS))
			return;
		int leaves = 0;
		for (BlockPos pos : BlockPos.betweenClosed(top.offset(-2, -5, -2), top.offset(2, 2, 2)))
			if (level.getBlockState(pos)
				.is(BlockTags.LEAVES))
				leaves++;
		if (leaves >= WHOLE_CROWN)
			return;
		for (BlockPos pos : BlockPos.betweenClosed(top.offset(-3, -6, -3), top.offset(3, 3, 3)))
			if (level.getBlockState(pos)
				.is(BlockTags.LEAVES) && nearestTrunk(level, pos, top))
				level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
		for (BlockPos pos = top; level.getBlockState(pos)
			.is(BlockTags.LOGS); pos = pos.below())
			level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
	}

	/** Whether a leaf hangs from this trunk and no other. */
	private static boolean nearestTrunk(ServerLevel level, BlockPos leaf, BlockPos trunk) {
		for (BlockPos pos : BlockPos.betweenClosed(leaf.offset(-2, -2, -2), leaf.offset(2, 2, 2)))
			if (level.getBlockState(pos)
				.is(BlockTags.LOGS) && (pos.getX() != trunk.getX() || pos.getZ() != trunk.getZ()))
				return false;
		return true;
	}

	/**
	 * Levels the ground under the machines and eases it into the hillside, fells the trees that stand in the way, and wears a
	 * yard into it: paving round the machines, then gravel and trodden earth, then grass, with no straight edge between them.
	 */
	static void ground(ServerLevel level, BlockPos at) {
		RandomSource random = RandomSource.create(6);
		SimplexNoise noise = new SimplexNoise(RandomSource.create(6));
		for (int x = WEST - BLEND; x <= EAST + BLEND; x++)
			for (int z = NORTH - BLEND; z <= SOUTH + BLEND; z++) {
				double away = away(x, z);
				if (away > BLEND)
					continue;
				// The bank wanders, so no step in it runs straight
				double bank = away + 3.5 * noise.getValue(x * 0.07, z * 0.07);
				double ease = away >= BLEND - 1 ? 1 : Mth.clamp((bank - 5) / (BLEND - 6), 0, 1);
				ease = ease * ease * (3 - 2 * ease);
				int natural = ground(level, at.getX() + x, at.getZ() + z) - at.getY();
				int top = (int) Math.round(natural * ease);
				double wander = paved(x, z) + 2.2 * noise.getValue(x * 0.09, z * 0.09) + 0.25 * random.nextDouble();
				double patch = noise.getValue(x * 0.17 + 90, z * 0.17);
				for (int y = 34; y >= top; y--)
					if (!level.getBlockState(at.offset(x, y, z))
						.isAir())
						level.setBlock(at.offset(x, y, z), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
				level.setBlock(at.offset(x, top - 1, z), cover(wander, patch, rut(x, z), random), Block.UPDATE_CLIENTS);
				for (int y = top - 2; y >= top - 12 && (y >= top - 4 || !level.getBlockState(at.offset(x, y, z))
					.isSolid()); y--)
					level.setBlock(at.offset(x, y, z), Blocks.DIRT.defaultBlockState(), Block.UPDATE_CLIENTS);
			}
		// The crowns of felled trees that hung out past the levelled ground
		for (int x = WEST - BLEND - 4; x <= EAST + BLEND + 4; x++)
			for (int z = NORTH - BLEND - 4; z <= SOUTH + BLEND + 4; z++) {
				double away = away(x, z);
				if (away <= BLEND || away > BLEND + 4)
					continue;
				for (int y = -14; y <= 34; y++) {
					BlockPos pos = at.offset(x, y, z);
					BlockState state = level.getBlockState(pos);
					if (state.is(BlockTags.LEAVES) && !trunkNear(level, pos))
						level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
				}
			}
		for (int x = WEST - BLEND - 4; x <= EAST + BLEND + 4; x++)
			for (int z = NORTH - BLEND - 4; z <= SOUTH + BLEND + 4; z++)
				if (away(x, z) > BLEND)
					for (int y = -14; y <= 34; y++)
						bareTrunk(level, at.offset(x, y, z));
	}

	/**
	 * What a column is covered with, so far out from the machines. One thing gives way to the next once, in whole stretches: setts, worn
	 * to cobbles or grown with moss here and there, then cobbles, then gravel, then grass.
	 */
	private static BlockState cover(double wander, double patch, boolean rut, RandomSource random) {
		if (wander < 2.2)
			return (patch > 0.55 ? pick(random, Blocks.COBBLESTONE, Blocks.COBBLESTONE, Blocks.ANDESITE)
				: patch < -0.5 ? pick(random, Blocks.MOSSY_STONE_BRICKS, Blocks.MOSSY_STONE_BRICKS, Blocks.STONE_BRICKS)
					: pick(random, Blocks.STONE_BRICKS, Blocks.STONE_BRICKS, Blocks.STONE_BRICKS, Blocks.STONE_BRICKS, Blocks.STONE_BRICKS,
						Blocks.CRACKED_STONE_BRICKS));
		if (rut)
			return Blocks.COARSE_DIRT.defaultBlockState();
		if (wander < 3)
			return pick(random, Blocks.COBBLESTONE, Blocks.COBBLESTONE, patch < 0 ? Blocks.MOSSY_COBBLESTONE : Blocks.ANDESITE);
		return (wander < 4.3 + 0.9 * patch ? Blocks.GRAVEL : Blocks.GRASS_BLOCK).defaultBlockState();
	}

	private static boolean trunkNear(ServerLevel level, BlockPos leaf) {
		for (BlockPos pos : BlockPos.betweenClosed(leaf.offset(-3, -3, -3), leaf.offset(3, 3, 3)))
			if (level.getBlockState(pos)
				.is(BlockTags.LOGS))
				return true;
		return false;
	}

	static BlockState pick(RandomSource random, Block... blocks) {
		return blocks[random.nextInt(blocks.length)].defaultBlockState();
	}

	static void dress(ServerLevel level, BlockPos at) {
		ShowcaseRunFilmHall.frames(level, at);
		ShowcaseRunFilmClutter.build(level, at);
		ShowcaseRunFilmHall.lights(level, at);
		for (int[] lamp : new int[][] {{18, CZ - 5}, {18, CZ + 6}, {1, CZ - 8}, {-8, -11}, {-32, 1}})
			lamp(level, at, lamp[0], lamp[1]);
		if (!ShowcaseRunFilm.hall)
			return;
		ShowcaseRunFilmHall.build(level, at);
		wild(level, at);
	}

	/** Boulders and low bushes along the bank, where the levelled ground meets the hill. */
	private static void wild(ServerLevel level, BlockPos at) {
		RandomSource random = RandomSource.create(21);
		for (int i = 0; i < 70; i++) {
			int x = random.nextInt(WEST - BLEND + 1, EAST + BLEND);
			int z = random.nextInt(NORTH - BLEND + 1, SOUTH + BLEND);
			double away = away(x, z);
			// None in the meadow south of the railway, over which the train is seen
			if (away < 7.5 || away > BLEND - 1 || z > SOUTH)
				continue;
			boolean stone = random.nextInt(4) == 0;
			int foot = ground(level, at.getX() + x, at.getZ() + z) - at.getY();
			while (foot > -12 && !level.getBlockState(at.offset(x, foot - 1, z))
				.isSolid())
				foot--;
			while (foot < 12 && level.getBlockState(at.offset(x, foot, z))
				.isSolid())
				foot++;
			// Two rounded lumps against each other, sunk a little, never the same twice
			for (int lump = 0; lump < 2; lump++) {
				double wide = 1.2 + 1.1 * random.nextDouble();
				double deep = 1.1 + 0.9 * random.nextDouble();
				double high = (lump == 0 ? 1.7 : 1) + 0.6 * random.nextDouble();
				int aside = lump * (random.nextBoolean() ? 1 : -1);
				for (int dx = -3; dx <= 3; dx++)
					for (int dy = -1; dy <= 2; dy++)
						for (int dz = -3; dz <= 3; dz++) {
							BlockPos pos = at.offset(x + dx + aside, foot + dy, z + dz + lump);
							if (Mth.square(dx / wide) + Mth.square((dy + 0.3) / high) + Mth.square(dz / deep) > 1 || !level.getBlockState(pos)
								.canBeReplaced())
								continue;
							level.setBlock(pos, stone ? pick(random, Blocks.ANDESITE, Blocks.ANDESITE, Blocks.STONE, Blocks.MOSSY_COBBLESTONE)
								: Blocks.SPRUCE_LEAVES.defaultBlockState()
									.setValue(BlockStateProperties.PERSISTENT, true), Block.UPDATE_ALL);
						}
			}
		}
	}

	/** A spruce post with a lantern on an arm. */
	static void lamp(ServerLevel level, BlockPos at, int x, int z) {
		int top = 0;
		while (top < 6 && level.getBlockState(at.offset(x, top, z))
			.isSolid())
			top++;
		while (top > -8 && !level.getBlockState(at.offset(x, top - 1, z))
			.isSolid())
			top--;
		set(level, at, x, top, z, Blocks.COBBLESTONE_WALL.defaultBlockState());
		for (int y = 1; y <= 3; y++)
			shaped(level, at.offset(x, top + y, z), Blocks.SPRUCE_FENCE.defaultBlockState());
		int arm = z < CZ ? 1 : -1;
		shaped(level, at.offset(x, top + 4, z), Blocks.SPRUCE_FENCE.defaultBlockState());
		shaped(level, at.offset(x, top + 4, z + arm), Blocks.SPRUCE_FENCE.defaultBlockState());
		shaped(level, at.offset(x, top + 4, z), Blocks.SPRUCE_FENCE.defaultBlockState());
		set(level, at, x, top + 3, z + arm, Blocks.LANTERN.defaultBlockState()
			.setValue(LanternBlock.HANGING, true));
	}
}
