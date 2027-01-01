package com.createengines.client;

import static com.createengines.client.ShowcaseRun.set;
import static com.createengines.client.ShowcaseRunFilmYard.pick;
import static com.createengines.client.ShowcaseRunFilmYard.shaped;
import static com.createengines.client.ShowcaseRunFilmYard.top;
import static com.createengines.client.ShowcaseRunWorks.axisState;

import com.createengines.CreateEngines;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.features.TreeFeatures;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.PinkPetalsBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;

/**
 * What makes the film's place a pleasant one to look at: cherry trees in flower between the spruces, with their petals on the ground under them,
 * strings of lanterns on tall posts over the yard, and turf and moss over the bare rock that stands near a camera. Part of
 * {@link ShowcaseRunFilm}.
 */
final class ShowcaseRunFilmGrove {

	/** The trees that a shot has in it: behind the truck, by the paddock, over the pool and above the pond. */
	private static final int[][] TREES = {{20, -21}, {31, -21}, {43, -20}, {-16, 29}, {-34, 28}, {-38, -7}, {-43, 9}, {13, 29}, {56, -16}};
	/** How far from its place a tree may be planted when the ground there is too uneven for it. */
	private static final int ABOUT = 4;
	/** The trees beyond them, on the hillside, and how far from the works those stand. */
	private static final int SCATTERED = 22;
	private static final int NEAR = 15;
	private static final int FAR = 42;
	/** No branch hangs in the truck's way, from its bay to where it is last seen: from and to, as x, y, z. */
	private static final int[] LANE = {12, 0, -11, 58, 9, 2};
	/** Nor this near to where a camera stands. */
	private static final int CLEAR = 7;
	private static final int[][] EYES = {{1, 6, 36}, {-29, 4, 20}, {-70, 14, 42}, {-41, 3, 12}, {-13, 5, 20}, {36, 18, -22}};
	/** How far round a tree its petals fall. */
	private static final int PETALS = 4;

	/** The strings of lanterns hang from posts this high, one block lower in the middle. */
	private static final int HIGH = 8;
	private static final int[][] POSTS = {{1, -3}, {18, -3}, {18, 11}};
	private static final int APART = 3;

	/** The bare rock beside the line that the train leaves past. */
	private static final int[] ROCK = {-42, -29, 5, 11};

	private ShowcaseRunFilmGrove() {
	}

	static void build(ServerLevel level, BlockPos at) {
		turf(level, at);
		RandomSource random = RandomSource.create(91);
		int stand = 0;
		for (int[] tree : TREES)
			if (near(level, at, tree[0], tree[1], random))
				stand++;
			else
				CreateEngines.LOGGER.warn("Film: no cherry tree would stand at {}, {}", tree[0], tree[1]);
		int beyond = 0;
		for (int i = 0; i < 600 && beyond < SCATTERED; i++) {
			int x = random.nextInt(-28 - FAR, 46 + FAR);
			int z = random.nextInt(-18 - FAR, 10 + FAR);
			double away = ShowcaseRunFilmYard.away(x, z);
			if (away >= NEAR && away <= FAR && Math.abs(z - ShowcaseRunFilmRails.RAIL) > 9 && cherry(level, at, x, z, random, false))
				beyond++;
		}
		prune(level, at);
		CreateEngines.LOGGER.info("Film: {} cherry trees by the works and {} beyond", stand, beyond);
		strings(level, at);
	}

	/** A tree at a place or as close to it as the ground is even enough, the nearest first. */
	private static boolean near(ServerLevel level, BlockPos at, int x, int z, RandomSource random) {
		for (int ring = 0; ring <= ABOUT; ring++)
			for (int dx = -ring; dx <= ring; dx++)
				for (int dz = -ring; dz <= ring; dz++)
					if (Math.max(Math.abs(dx), Math.abs(dz)) == ring && even(level, at, x + dx, z + dz) && cherry(level, at, x + dx, z + dz, random, true))
						return true;
		return false;
	}

	/** Whether nothing round a place stands higher than it: a tree needs that much room. */
	private static boolean even(ServerLevel level, BlockPos at, int x, int z) {
		int y = top(level, at, x, z);
		if (!level.getFluidState(at.offset(x, y, z))
			.isEmpty())
			return false;
		for (int dx = -2; dx <= 2; dx++)
			for (int dz = -2; dz <= 2; dz++)
				if (top(level, at, x + dx, z + dz) > y + 1)
					return false;
		return true;
	}

	/** Takes off the branches that hang in the truck's way or in front of a camera. */
	private static void prune(ServerLevel level, BlockPos at) {
		for (BlockPos pos : BlockPos.betweenClosed(at.offset(LANE[0], LANE[1], LANE[2]), at.offset(LANE[3], LANE[4], LANE[5])))
			cut(level, pos);
		for (int[] eye : EYES) {
			BlockPos middle = at.offset(eye[0], eye[1], eye[2]);
			for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-CLEAR, -CLEAR, -CLEAR), middle.offset(CLEAR, CLEAR, CLEAR)))
				if (pos.closerThan(middle, CLEAR))
					cut(level, pos);
		}
	}

	private static void cut(ServerLevel level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (state.is(Blocks.CHERRY_LEAVES) || state.is(Blocks.CHERRY_LOG))
			level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
	}

	/** One of the game's own cherry trees. One that a shot counts on has the spruces round it felled; the others go where there is room. */
	private static boolean cherry(ServerLevel level, BlockPos at, int x, int z, RandomSource random, boolean fell) {
		int y = top(level, at, x, z);
		BlockPos foot = at.offset(x, y, z);
		if (fell)
			ShowcaseRunFilmYard.fell(level, foot.offset(-4, 0, -4), foot.offset(4, 20, 4));
		else {
			if (!level.getBlockState(foot.below())
				.is(Blocks.GRASS_BLOCK))
				return false;
			for (BlockPos pos : BlockPos.betweenClosed(foot.offset(-3, 2, -3), foot.offset(3, 9, 3)))
				if (!level.getBlockState(pos)
					.isAir())
					return false;
		}
		level.setBlock(foot, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
		level.setBlock(foot.below(), Blocks.GRASS_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
		ConfiguredFeature<?, ?> tree = level.registryAccess()
			.registryOrThrow(Registries.CONFIGURED_FEATURE)
			.getOrThrow(TreeFeatures.CHERRY);
		boolean stands = false;
		for (int i = 0; i < 8 && !stands; i++)
			stands = tree.place(level, level.getChunkSource()
				.getGenerator(), RandomSource.create(random.nextLong()), foot);
		if (stands)
			petals(level, at, x, z, random);
		return stands;
	}

	private static void petals(ServerLevel level, BlockPos at, int x, int z, RandomSource random) {
		for (int dx = -PETALS; dx <= PETALS; dx++)
			for (int dz = -PETALS; dz <= PETALS; dz++) {
				BlockPos pos = at.offset(x + dx, top(level, at, x + dx, z + dz), z + dz);
				double off = Math.hypot(dx, dz) / (PETALS + 1);
				if (random.nextDouble() > 0.8 * (1 - off) + 0.1 || !ShowcaseRunFilmGarden.turf(level, pos) || ShowcaseRunFilmGarden.kept(x + dx, z + dz))
					continue;
				level.setBlock(pos, Blocks.PINK_PETALS.defaultBlockState()
					.setValue(PinkPetalsBlock.AMOUNT, 1 + random.nextInt(4))
					.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.Plane.HORIZONTAL.getRandomDirection(random)),
					Block.UPDATE_CLIENTS);
			}
	}

	/** Lanterns on chains from post to post along two sides of the yard. */
	private static void strings(ServerLevel level, BlockPos at) {
		for (int[] post : POSTS) {
			int foot = top(level, at, post[0], post[1]);
			set(level, at, post[0], foot, post[1], Blocks.POLISHED_DEEPSLATE_WALL.defaultBlockState());
			for (int y = foot + 1; y <= HIGH; y++)
				shaped(level, at.offset(post[0], y, post[1]), Blocks.DARK_OAK_FENCE.defaultBlockState());
			set(level, at, post[0], HIGH + 1, post[1], Blocks.LANTERN.defaultBlockState());
		}
		for (int i = 0; i + 1 < POSTS.length; i++) {
			int[] from = POSTS[i];
			int[] to = POSTS[i + 1];
			boolean alongX = from[1] == to[1];
			int length = Math.abs(alongX ? to[0] - from[0] : to[1] - from[1]);
			for (int step = 1; step < length; step++) {
				int x = alongX ? from[0] + step * Mth.sign(to[0] - from[0]) : from[0];
				int z = alongX ? from[1] : from[1] + step * Mth.sign(to[1] - from[1]);
				int y = Math.min(step, length - step) < 3 ? HIGH : HIGH - 1;
				hang(level, at.offset(x, y, z), axisState(Blocks.CHAIN, alongX ? Axis.X : Axis.Z));
				if (step % APART == 0)
					hang(level, at.offset(x, y - 1, z), Blocks.LANTERN.defaultBlockState()
						.setValue(LanternBlock.HANGING, true));
			}
		}
	}

	private static void hang(ServerLevel level, BlockPos pos, BlockState state) {
		if (level.getBlockState(pos)
			.canBeReplaced())
			level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
	}

	/** Turf on the top of the rock the camera stands beside, and moss in its sides, so that flowers can grow there. */
	private static void turf(ServerLevel level, BlockPos at) {
		RandomSource random = RandomSource.create(92);
		for (int x = ROCK[0]; x <= ROCK[1]; x++)
			for (int z = ROCK[2]; z <= ROCK[3]; z++) {
				int y = top(level, at, x, z);
				for (int down = y - 1; down >= y - 5; down--) {
					BlockPos pos = at.offset(x, down, z);
					BlockState state = level.getBlockState(pos);
					if (!state.is(Blocks.STONE) && !state.is(Blocks.DIRT) && !state.is(Blocks.GRAVEL) && !state.is(Blocks.ANDESITE)
						&& !state.is(Blocks.COARSE_DIRT))
						break;
					level.setBlock(pos, down == y - 1 ? Blocks.GRASS_BLOCK.defaultBlockState()
						: pick(random, Blocks.MOSSY_COBBLESTONE, Blocks.MOSSY_COBBLESTONE, Blocks.ANDESITE, Blocks.STONE), Block.UPDATE_CLIENTS);
				}
			}
	}
}
