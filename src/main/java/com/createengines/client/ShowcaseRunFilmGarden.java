package com.createengines.client;

import static com.createengines.client.ShowcaseRun.set;
import static com.createengines.client.ShowcaseRunFilmRails.RAIL;
import static com.createengines.client.ShowcaseRunFilmYard.pick;
import static com.createengines.client.ShowcaseRunFilmYard.shaped;
import static com.createengines.client.ShowcaseRunFilmYard.top;
import static com.createengines.client.ShowcaseRunWorks.axisState;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

/**
 * What grows on the film's ground, and the few things people have made of it: grass with drifts of one flower at a time, ferns and
 * bushes along the foot of every bank, rock where a bank is too steep for turf, a trodden path from the paddock to the platelayers' hut
 * with a footbridge over the stream, the hut's kitchen garden, and a jetty on the pool. Built last, round all that stands there by then. Part of
 * {@link ShowcaseRunFilm}.
 */
final class ShowcaseRunFilmGarden {

	/** The ground that is planted: what the cameras near the works see. */
	private static final int WEST = -58;
	private static final int EAST = 62;
	private static final int NORTH = -34;
	private static final int SOUTH = 44;

	/** The path's ends, and the stream it crosses. */
	private static final int PATH_EAST = -11;
	private static final int PATH_WEST = ShowcaseRunFilmLineside.HUT + 2;
	private static final int BRIDGE_WEST = -30;
	private static final int BRIDGE_EAST = -21;

	/** The kitchen garden's north-west corner, beside the hut. */
	private static final int BED = ShowcaseRunFilmLineside.HUT + 6;
	private static final int BED_NORTH = RAIL + 6;
	private static final int BED_WIDE = 4;

	private ShowcaseRunFilmGarden() {
	}

	static void build(ServerLevel level, BlockPos at) {
		if (!ShowcaseRunFilm.hall)
			return;
		path(level, at);
		kitchenGarden(level, at);
		jetty(level, at);
		fallen(level, at);
		ShowcaseRunFilmGrove.build(level, at);
		banks(level, at);
		meadow(level, at);
		lane(level, at);
	}

	private static boolean paddock(int x, int z) {
		return x >= ShowcaseRunFilmAnimals.WEST - 1 && x <= ShowcaseRunFilmAnimals.EAST + 1 && z >= ShowcaseRunFilmAnimals.NORTH - 1
			&& z <= ShowcaseRunFilmAnimals.SOUTH + 1;
	}

	/** Where nothing may be planted: under the truck and along its way, and on the line. */
	static boolean kept(int x, int z) {
		return x >= 14 && x <= 50 && z >= -9 && z <= -1 || Math.abs(z - RAIL) <= 3;
	}

	/** Where a bush would be in somebody's way, or a step over the paddock's fence. */
	private static boolean walked(int x, int z) {
		return ShowcaseRunFilmYard.away(x, z) < 5 || paddock(x, z) || Math.abs(z - RAIL) <= 6;
	}

	static boolean turf(ServerLevel level, BlockPos free) {
		return level.getBlockState(free)
			.isAir() && level.getBlockState(free.below())
				.is(Blocks.GRASS_BLOCK);
	}

	static void plant(ServerLevel level, BlockPos pos, Block plant) {
		if (plant instanceof DoublePlantBlock)
			DoublePlantBlock.placeAt(level, plant.defaultBlockState(), pos, Block.UPDATE_CLIENTS);
		else
			level.setBlock(pos, plant.defaultBlockState(), Block.UPDATE_CLIENTS);
	}

	/** Grows something over the foot of every step in the ground, and turns the bare earth of the high ones to rock. */
	private static void banks(ServerLevel level, BlockPos at) {
		RandomSource random = RandomSource.create(52);
		SimplexNoise noise = new SimplexNoise(RandomSource.create(53));
		for (int x = WEST; x <= EAST; x++)
			for (int z = NORTH; z <= SOUTH; z++) {
				if (kept(x, z))
					continue;
				int y = top(level, at, x, z);
				int highest = y;
				for (Direction side : Direction.Plane.HORIZONTAL) {
					int beside = top(level, at, x + side.getStepX(), z + side.getStepZ());
					highest = Math.max(highest, beside);
					boolean mossy = noise.getValue(x * 0.12, z * 0.12) > 0;
					for (int face = y; face < beside; face++) {
						BlockPos pos = at.offset(x + side.getStepX(), face, z + side.getStepZ());
						if (level.getBlockState(pos)
							.is(Blocks.DIRT))
							level.setBlock(pos, mossy ? pick(random, Blocks.MOSSY_COBBLESTONE, Blocks.STONE, Blocks.ANDESITE)
								: pick(random, Blocks.STONE, Blocks.STONE, Blocks.ANDESITE), Block.UPDATE_CLIENTS);
					}
				}
				BlockPos foot = at.offset(x, y, z);
				if (highest == y || highest > y + 6 || random.nextInt(5) == 0 || !turf(level, foot))
					continue;
				int roll = random.nextInt(10);
				if (roll < 3 && !walked(x, z))
					level.setBlock(foot, Blocks.SPRUCE_LEAVES.defaultBlockState()
						.setValue(BlockStateProperties.PERSISTENT, true), Block.UPDATE_CLIENTS);
				else
					plant(level, foot, roll < 6 ? Blocks.FERN : roll == 6 && !walked(x, z) ? Blocks.LARGE_FERN : Blocks.SHORT_GRASS);
			}
	}

	/** Grass everywhere there is turf, a taller tuft now and then, and flowers in drifts: one kind to a stretch of meadow. */
	private static void meadow(ServerLevel level, BlockPos at) {
		RandomSource random = RandomSource.create(61);
		SimplexNoise drift = new SimplexNoise(RandomSource.create(62));
		SimplexNoise kind = new SimplexNoise(RandomSource.create(63));
		for (int x = WEST; x <= EAST; x++)
			for (int z = NORTH; z <= SOUTH; z++) {
				BlockPos pos = at.offset(x, top(level, at, x, z), z);
				if (kept(x, z) || !turf(level, pos))
					continue;
				double roll = random.nextDouble();
				if (drift.getValue(x * 0.11, z * 0.11) > 0.45 && roll < 0.45) {
					double which = kind.getValue(x * 0.045, z * 0.045);
					plant(level, pos, which > 0.6 ? Blocks.POPPY : which > 0.3 ? Blocks.CORNFLOWER : which > -0.1 ? Blocks.OXEYE_DAISY : which > -0.5 ? Blocks.ALLIUM : Blocks.AZURE_BLUET);
				} else if (roll < 0.4)
					plant(level, pos, Blocks.SHORT_GRASS);
				else if (roll < 0.46)
					plant(level, pos, Blocks.FERN);
				else if (roll < 0.485 && !walked(x, z))
					plant(level, pos, Blocks.TALL_GRASS);
			}
	}

	/** Short grass and small flowers along either side of the truck's track, clear of its wheels. */
	private static void lane(ServerLevel level, BlockPos at) {
		RandomSource random = RandomSource.create(64);
		// The truck stands at the lane's west end, and its deck is built over the ground there
		for (int x = 24; x <= 50; x++)
			for (int z : new int[] {-9, -8, -2, -1}) {
				BlockPos pos = at.offset(x, top(level, at, x, z), z);
				if (random.nextInt(5) < 2 && turf(level, pos))
					plant(level, pos, pickOne(random, Blocks.FERN, Blocks.OXEYE_DAISY, x < 30 ? Blocks.POPPY : Blocks.CORNFLOWER, Blocks.SHORT_GRASS, Blocks.SHORT_GRASS, Blocks.SHORT_GRASS));
			}
	}

	private static Block pickOne(RandomSource random, Block... blocks) {
		return blocks[random.nextInt(blocks.length)];
	}

	/** The way people have trodden along the line's far side, and the planks it goes over the stream by. */
	private static void path(ServerLevel level, BlockPos at) {
		SimplexNoise noise = new SimplexNoise(RandomSource.create(71));
		for (int x = PATH_WEST; x <= PATH_EAST; x++) {
			if (x >= BRIDGE_WEST && x <= BRIDGE_EAST)
				continue;
			int middle = RAIL + 4 + (x < BRIDGE_WEST && noise.getValue(x * 0.09, 0) > 0.1 ? 1 : 0);
			for (int z = middle; z <= middle + 1; z++) {
				BlockPos free = at.offset(x, top(level, at, x, z), z);
				// Its edge is not cut with a spade
				if (!level.getBlockState(free.below())
					.is(Blocks.GRASS_BLOCK) || z > middle && Math.floorMod(x * 7, 5) == 0)
					continue;
				if (!level.getBlockState(free)
					.canBeReplaced())
					continue;
				level.setBlock(free, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
				level.setBlock(free.below(), Blocks.DIRT_PATH.defaultBlockState(), Block.UPDATE_CLIENTS);
			}
		}
		for (int x = BRIDGE_WEST; x <= BRIDGE_EAST; x++) {
			for (int z = RAIL + 4; z <= RAIL + 6; z++) {
				BlockPos deck = at.offset(x, -1, z);
				if (level.getBlockState(deck)
					.canBeReplaced())
					set(level, at, x, -1, z, ShowcaseRunFilmTrain.slab(Blocks.SPRUCE_SLAB, SlabType.TOP));
				for (int y = 0; y <= 1; y++)
					if (level.getBlockState(deck.above(y + 1))
						.canBeReplaced())
						set(level, at, x, y, z, Blocks.AIR.defaultBlockState());
			}
		}
		for (int x = BRIDGE_WEST + 1; x < BRIDGE_EAST; x++)
			shaped(level, at.offset(x, 0, RAIL + 6), Blocks.SPRUCE_FENCE.defaultBlockState());
	}

	/** Four short rows beside the hut, a water butt, and a scarecrow over them. */
	private static void kitchenGarden(ServerLevel level, BlockPos at) {
		int y = -20;
		for (int x = BED; x < BED + BED_WIDE; x++)
			for (int z = BED_NORTH; z < BED_NORTH + BED_WIDE; z++)
				y = Math.max(y, top(level, at, x, z));
		ShowcaseRunFilmYard.fell(level, at.offset(BED - 1, y, BED_NORTH - 1), at.offset(BED + BED_WIDE, y + 20, BED_NORTH + BED_WIDE + 1));
		BlockState[] rows = {Blocks.CARROTS.defaultBlockState()
			.setValue(BlockStateProperties.AGE_7, 7), Blocks.WHEAT.defaultBlockState()
				.setValue(BlockStateProperties.AGE_7, 6), Blocks.BEETROOTS.defaultBlockState()
					.setValue(BlockStateProperties.AGE_3, 3), Blocks.POTATOES.defaultBlockState()
						.setValue(BlockStateProperties.AGE_7, 7)};
		for (int x = BED - 1; x <= BED + BED_WIDE; x++)
			for (int z = BED_NORTH - 1; z <= BED_NORTH + BED_WIDE; z++) {
				boolean edge = x < BED || x == BED + BED_WIDE || z < BED_NORTH || z == BED_NORTH + BED_WIDE;
				for (int down = y - 1; down >= y - 6 && !level.getBlockState(at.offset(x, down, z))
					.isSolid(); down--)
					set(level, at, x, down, z, Blocks.DIRT.defaultBlockState());
				for (int up = y; up <= y + 2; up++)
					set(level, at, x, up, z, Blocks.AIR.defaultBlockState());
				if (edge) {
					set(level, at, x, y - 1, z, Blocks.GRASS_BLOCK.defaultBlockState());
					continue;
				}
				set(level, at, x, y - 1, z, Blocks.FARMLAND.defaultBlockState()
					.setValue(BlockStateProperties.MOISTURE, 7));
				set(level, at, x, y, z, rows[z - BED_NORTH]);
			}
		int back = BED_NORTH + BED_WIDE;
		for (int x = BED - 1; x <= BED + BED_WIDE; x++)
			shaped(level, at.offset(x, y, back), Blocks.SPRUCE_FENCE.defaultBlockState());
		int scarecrow = BED + 1;
		shaped(level, at.offset(scarecrow, y + 1, back), Blocks.HAY_BLOCK.defaultBlockState());
		set(level, at, scarecrow, y + 2, back, Blocks.CARVED_PUMPKIN.defaultBlockState()
			.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
		set(level, at, BED + BED_WIDE, y, BED_NORTH, Blocks.WATER_CAULDRON.defaultBlockState()
			.setValue(BlockStateProperties.LEVEL_CAULDRON, 3));
		set(level, at, BED + BED_WIDE, y, BED_NORTH + 1, Blocks.COMPOSTER.defaultBlockState()
			.setValue(BlockStateProperties.LEVEL_COMPOSTER, 5));
	}

	/** A few planks out over the pool the stream ends in, and a rowing boat beside them. */
	private static void jetty(ServerLevel level, BlockPos at) {
		BlockPos pool = ShowcaseRunFilmWater.LOW_POND;
		int water = ShowcaseRunFilmWater.LOW_WATER;
		int z = pool.getZ();
		for (int x = pool.getX() + 3; x <= pool.getX() + 8; x++) {
			if (!level.getBlockState(at.offset(x, water + 1, z))
				.canBeReplaced())
				break;
			set(level, at, x, water + 1, z, Blocks.SPRUCE_SLAB.defaultBlockState());
			if ((x - pool.getX()) % 3 == 0)
				for (int y = water; y > water - 3 && !level.getFluidState(at.offset(x, y, z))
					.isEmpty(); y--)
					set(level, at, x, y, z, Blocks.SPRUCE_FENCE.defaultBlockState()
						.setValue(BlockStateProperties.WATERLOGGED, true));
		}
		Boat boat = EntityType.BOAT.create(level);
		boat.setVariant(Boat.Type.SPRUCE);
		boat.moveTo(at.getX() + pool.getX() + 2.5, at.getY() + water + 0.9, at.getZ() + z + 2.2, 75, 0);
		level.addFreshEntity(boat);
	}

	/** Trees that came down on their own along the wood's edge, grown over, and the stumps of some that did not. */
	private static void fallen(ServerLevel level, BlockPos at) {
		RandomSource random = RandomSource.create(83);
		int left = 7;
		for (int i = 0; i < 400 && left > 0; i++) {
			int x = random.nextInt(-40, 58);
			int z = random.nextInt(-30, 1);
			double away = ShowcaseRunFilmYard.away(x, z);
			if (away < 7 || away > 13 || kept(x, z))
				continue;
			boolean stump = random.nextInt(3) == 0;
			Axis axis = random.nextBoolean() ? Axis.X : Axis.Z;
			int length = stump ? 1 : 3 + random.nextInt(3);
			int y = top(level, at, x, z);
			boolean lies = true;
			for (int along = 0; along < length; along++) {
				BlockPos pos = along(at.offset(x, y, z), axis, along);
				lies &= turf(level, pos) && level.getBlockState(pos.above())
					.isAir();
			}
			if (!lies)
				continue;
			for (int along = 0; along < length; along++) {
				BlockPos pos = along(at.offset(x, y, z), axis, along);
				level.setBlock(pos, axisState(Blocks.SPRUCE_LOG, stump ? Axis.Y : axis), Block.UPDATE_CLIENTS);
				if (!stump && random.nextInt(2) == 0)
					level.setBlock(pos.above(), Blocks.MOSS_CARPET.defaultBlockState(), Block.UPDATE_CLIENTS);
			}
			left--;
		}
	}

	private static BlockPos along(BlockPos from, Axis axis, int far) {
		return axis == Axis.X ? from.east(far) : from.south(far);
	}
}
