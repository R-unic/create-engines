package com.createengines.client;

import static com.createengines.client.ShowcaseRun.CZ;
import static com.createengines.client.ShowcaseRun.set;
import static com.createengines.client.ShowcaseRunWorks.axisState;

import com.simibubi.create.AllBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

/**
 * What stands round the film's machines: a worn yard that runs out into the hillside, the timber portals that carry the
 * roof, lanterns, and the clutter of a place people work in. Part of {@link ShowcaseRunFilm}.
 */
final class ShowcaseRunFilmYard {

	/** The ground the engine and the works cover, and how far past it the yard and the levelled ground reach. */
	private static final int WEST = -26;
	private static final int EAST = 16;
	private static final int NORTH = CZ - 4;
	private static final int SOUTH = CZ + 5;
	private static final int BLEND = 14;
	/** The timber portals that carry the hall's roof. */
	private static final int[] PORTALS = {-4, -10, -16, -22};
	private static final int REACH = 5;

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
	private static double away(int x, int z) {
		return Math.hypot(Math.max(0, Math.max(WEST - x, x - EAST)), Math.max(0, Math.max(NORTH - z, z - SOUTH)));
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
				double wander = away + 2.2 * noise.getValue(x * 0.13, z * 0.13) + 0.5 * random.nextDouble();
				double patch = noise.getValue(x * 0.21 + 90, z * 0.21) + 0.35 * random.nextDouble();
				for (int y = 34; y >= top; y--)
					if (!level.getBlockState(at.offset(x, y, z))
						.isAir())
						level.setBlock(at.offset(x, y, z), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
				BlockState cover = wander < 2.2 ? pick(random, Blocks.STONE_BRICKS, Blocks.STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS,
					Blocks.ANDESITE, Blocks.COBBLESTONE, Blocks.MOSSY_STONE_BRICKS)
					: (wander < 4.4 ? patch < 0.2 ? Blocks.GRAVEL : Blocks.COARSE_DIRT
						: wander < 5.4 && patch < 0.2 ? Blocks.COARSE_DIRT : Blocks.GRASS_BLOCK).defaultBlockState();
				level.setBlock(at.offset(x, top - 1, z), cover, Block.UPDATE_CLIENTS);
				for (int y = top - 2; y >= top - 12 && (y >= top - 4 || !level.getBlockState(at.offset(x, y, z))
					.isSolid()); y--)
					level.setBlock(at.offset(x, y, z), Blocks.DIRT.defaultBlockState(), Block.UPDATE_CLIENTS);
				if (wander > 6 && random.nextInt(3) == 0)
					level.setBlock(at.offset(x, top, z), pick(random, Blocks.SHORT_GRASS, Blocks.SHORT_GRASS, Blocks.SHORT_GRASS, Blocks.FERN,
						Blocks.FERN, Blocks.OXEYE_DAISY, Blocks.CORNFLOWER), Block.UPDATE_CLIENTS);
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
	}

	static boolean trunkNear(ServerLevel level, BlockPos leaf) {
		for (BlockPos pos : BlockPos.betweenClosed(leaf.offset(-3, -3, -3), leaf.offset(3, 3, 3)))
			if (level.getBlockState(pos)
				.is(BlockTags.LOGS))
				return true;
		return false;
	}

	private static BlockState pick(RandomSource random, Block... blocks) {
		return blocks[random.nextInt(blocks.length)].defaultBlockState();
	}

	static void dress(ServerLevel level, BlockPos at) {
		portals(level, at);
		clutter(level, at);
		ShowcaseRunFilmHall.lights(level, at);
		for (int[] lamp : new int[][] {{18, CZ - 5}, {18, CZ + 6}, {3, CZ - 8}, {-9, CZ - 8}, {-28, CZ - 5}, {-28, CZ + 6}})
			lamp(level, at, lamp[0], lamp[1]);
		if (!ShowcaseRunFilm.hall)
			return;
		ShowcaseRunFilmHall.roof(level, at, PORTALS);
		ShowcaseRunFilmHall.walls(level, at, PORTALS, REACH);
		wild(level, at);
	}

	/** Spruce portals on stone feet with knee braces, two long beams over them, and lanterns. */
	private static void portals(ServerLevel level, BlockPos at) {
		int beam = ShowcaseRunFilmHall.BEAM;
		int first = PORTALS[PORTALS.length - 1];
		for (int side : new int[] {-REACH, REACH}) {
			Direction in = side < 0 ? Direction.NORTH : Direction.SOUTH;
			for (int x = first - 1; x <= PORTALS[0] + 1; x++)
				set(level, at, x, beam + 1, CZ + side, axisState(Blocks.STRIPPED_SPRUCE_LOG, Axis.X));
			for (int x : PORTALS) {
				set(level, at, x, 0, CZ + side, Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
				set(level, at, x, 1, CZ + side, Blocks.STONE_BRICKS.defaultBlockState());
				for (int y = 2; y <= beam; y++)
					set(level, at, x, y, CZ + side, axisState(Blocks.STRIPPED_SPRUCE_LOG, Axis.Y));
				set(level, at, x, beam - 1, CZ + side - Integer.signum(side), stairs(Blocks.SPRUCE_STAIRS, in, true));
				set(level, at, x, beam, CZ + side + Integer.signum(side), stairs(Blocks.SPRUCE_STAIRS, in.getOpposite(), true));
				for (int along : new int[] {-1, 1})
					set(level, at, x + along, beam, CZ + side, stairs(Blocks.SPRUCE_STAIRS, along < 0 ? Direction.EAST : Direction.WEST, true));
			}
		}
		for (int x : PORTALS) {
			for (int z = CZ - REACH + 1; z < CZ + REACH; z++)
				set(level, at, x, beam, z, axisState(Blocks.STRIPPED_SPRUCE_LOG, Axis.Z));
			for (int z : new int[] {CZ - 3, CZ + 3}) {
				set(level, at, x, beam - 1, z, Blocks.CHAIN.defaultBlockState());
				set(level, at, x, beam - 2, z, Blocks.LANTERN.defaultBlockState()
					.setValue(LanternBlock.HANGING, true));
			}
		}
	}

	/** Boulders and low bushes along the bank, where the levelled ground meets the hill. */
	private static void wild(ServerLevel level, BlockPos at) {
		RandomSource random = RandomSource.create(21);
		for (int i = 0; i < 46; i++) {
			int x = random.nextInt(WEST - BLEND + 1, EAST + BLEND);
			int z = random.nextInt(NORTH - BLEND + 1, SOUTH + BLEND);
			double away = away(x, z);
			if (away < 7.5 || away > BLEND - 1)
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
	private static void lamp(ServerLevel level, BlockPos at, int x, int z) {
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

	private static BlockState barrel(Direction facing) {
		return Blocks.BARREL.defaultBlockState()
			.setValue(BlockStateProperties.FACING, facing);
	}

	/** Stock coming in at the crusher, plate going out at the press, a woodpile and a bench: each heap is where it would be used. */
	private static void clutter(ServerLevel level, BlockPos at) {
		int back = CZ + 6;
		// Ore by the crusher
		int[][] ore = {{-17, 0, back - 2}, {-18, 0, back - 2}, {-19, 0, back - 2}, {-18, 0, back - 1}, {-18, 1, back - 2}};
		for (int[] cell : ore)
			set(level, at, cell[0], cell[1], cell[2], Blocks.RAW_IRON_BLOCK.defaultBlockState());
		set(level, at, -20, 0, back - 2, barrel(Direction.UP));
		// Barrels and plate at the far end
		int west = -25;
		int[][] barrels = {{west, 0, CZ + 1}, {west, 0, CZ + 2}, {west, 1, CZ + 1}, {west - 1, 0, CZ + 1}, {west - 1, 0, CZ - 2}, {west, 0, CZ - 2}};
		for (int i = 0; i < barrels.length; i++)
			set(level, at, barrels[i][0], barrels[i][1], barrels[i][2], barrel(i % 3 == 0 ? Direction.NORTH : i % 3 == 1 ? Direction.UP
				: Direction.WEST));
		set(level, at, west, 0, CZ - 3, AllBlocks.INDUSTRIAL_IRON_BLOCK.getDefaultState());
		set(level, at, west, 1, CZ - 3, Blocks.IRON_BLOCK.defaultBlockState());
		// The kiln's woodpile
		for (int x = -10; x <= -9; x++)
			for (int i = 0; i < 3; i++)
				set(level, at, x, i == 2 ? 1 : 0, CZ + 3 + (i == 2 ? 0 : i), axisState(Blocks.SPRUCE_LOG, Axis.X));
		// A fitter's bench by the stamps
		set(level, at, -4, 0, CZ + 4, Blocks.SMITHING_TABLE.defaultBlockState());
		set(level, at, -5, 0, CZ + 4, Blocks.ANVIL.defaultBlockState());
		set(level, at, -6, 0, CZ + 4, barrel(Direction.UP));
		set(level, at, -6, 1, CZ + 4, Blocks.LANTERN.defaultBlockState());
		// Drums by the fuel tank
		set(level, at, 2, 0, CZ + 6, AllBlocks.COPPER_CASING.getDefaultState());
		set(level, at, 3, 0, CZ + 6, barrel(Direction.UP));
	}

	/** The kiln the hot iron passes through: a brick tunnel over the conveyor and the line shaft, with a glowing door, and a chimney beside it. */
	static void kiln(ServerLevel level, BlockPos at, int from, int to) {
		int middle = (from + to) / 2;
		for (int x = from; x <= to; x++) {
			for (int side : new int[] {-1, 1}) {
				for (int y = 0; y <= 3; y++)
					set(level, at, x, y, CZ + side, (y == 0 ? Blocks.STONE_BRICKS : Blocks.BRICKS).defaultBlockState());
				set(level, at, x, 4, CZ + side, stairs(Blocks.BRICK_STAIRS, side < 0 ? Direction.SOUTH : Direction.NORTH, false));
			}
			set(level, at, x, 4, CZ, Blocks.BRICKS.defaultBlockState());
			set(level, at, x, 5, CZ, Blocks.BRICK_SLAB.defaultBlockState());
		}
		set(level, at, middle, 1, CZ - 1, Blocks.BLAST_FURNACE.defaultBlockState()
			.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH)
			.setValue(BlockStateProperties.LIT, true));
		int z = CZ + 3;
		for (int x = middle - 1; x <= middle + 1; x++)
			for (int dz = -1; dz <= 1; dz++) {
				boolean corner = x != middle && dz != 0;
				for (int y = 0; y <= (corner ? 3 : 5); y++)
					set(level, at, x, y, z + dz, (y == 0 ? Blocks.STONE_BRICKS : Blocks.BRICKS).defaultBlockState());
				if (corner)
					set(level, at, x, 4, z + dz, Blocks.BRICK_SLAB.defaultBlockState());
			}
		int top = 18;
		for (int y = 6; y <= top; y++)
			set(level, at, middle, y, z, (y == top - 2 ? Blocks.TERRACOTTA : Blocks.BRICKS).defaultBlockState());
		for (Direction side : Direction.Plane.HORIZONTAL) {
			BlockPos shoulder = at.offset(middle, 6, z)
				.relative(side);
			level.setBlock(shoulder, stairs(Blocks.BRICK_STAIRS, side.getOpposite(), false), Block.UPDATE_ALL);
			level.setBlock(shoulder.above(top - 6), stairs(Blocks.BRICK_STAIRS, side.getOpposite(), true), Block.UPDATE_ALL);
		}
		set(level, at, middle, top + 1, z, Blocks.CAMPFIRE.defaultBlockState()
			.setValue(CampfireBlock.LIT, true)
			.setValue(CampfireBlock.SIGNAL_FIRE, true));
	}
}
