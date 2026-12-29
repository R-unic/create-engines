package com.createengines.client;

import static com.createengines.client.ShowcaseRun.CY;
import static com.createengines.client.ShowcaseRun.CZ;
import static com.createengines.client.ShowcaseRun.set;
import static com.createengines.client.ShowcaseRunWorks.axisState;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

/**
 * The mill hall's roof over the film's works. The roof is low copper gone green from
 * the eaves up, on timber trusses, with a raised vent along the ridge that lets the light and the smoke through; the sides stay
 * open to the camera. Part of {@link ShowcaseRunFilm}.
 */
final class ShowcaseRunFilmHall {

	/** The height of the portals' crossbeams, clear of the machines. */
	static final int BEAM = CY + 6;
	/** The roof's length, how far its eaves are from the middle, and how far the raised vent reaches. */
	private static final int WEST = -25;
	private static final int EAST = 1;
	private static final int EAVES = 7;
	private static final int VENT = 1;

	/** Copper from the brown of the ridge to the green of the eaves. */
	private static final Block[] COPPER = {Blocks.WAXED_EXPOSED_CUT_COPPER_SLAB, Blocks.WAXED_WEATHERED_CUT_COPPER_SLAB,
		Blocks.WAXED_OXIDIZED_CUT_COPPER_SLAB};

	private ShowcaseRunFilmHall() {
	}

	static void roof(ServerLevel level, BlockPos at, int[] portals) {
		int eaves = BEAM + 2;
		SimplexNoise noise = new SimplexNoise(RandomSource.create(9));
		RandomSource random = RandomSource.create(9);
		for (int x = WEST; x <= EAST; x++)
			for (int z = -EAVES; z <= EAVES; z++) {
				int off = Math.abs(z);
				boolean vent = off <= VENT;
				double age = off / (double) EAVES * 1.9 + 0.8 * noise.getValue(x * 0.18, z * 0.3) + 0.4 * random.nextDouble();
				// Half a block up for each block in; the vent stands a block over the rest
				int halves = EAVES - off - 2 + (vent ? 2 : 0);
				BlockState slab = COPPER[Math.max(0, Math.min(2, (int) age))].defaultBlockState()
					.setValue(SlabBlock.TYPE, halves % 2 == 0 ? SlabType.BOTTOM : SlabType.TOP);
				place(level, at.offset(x, eaves + Math.floorDiv(halves, 2), CZ + z), slab);
			}
		// Iron bars close the vent's sides to the birds, not to the light
		for (int x = WEST; x <= EAST; x++)
			for (int side : new int[] {-VENT, VENT})
				ShowcaseRunFilmYard.shaped(level, at.offset(x, eaves + 2, CZ + side), Blocks.IRON_BARS.defaultBlockState());
		for (int x : portals) {
			// A king post up to the vent and two struts under the slope
			for (int y = eaves - 1; y <= eaves + 2; y++)
				place(level, at.offset(x, y, CZ), axisState(Blocks.STRIPPED_SPRUCE_LOG, Axis.Y));
			for (int side : new int[] {-1, 1})
				for (int y = eaves - 1; y <= eaves; y++)
					place(level, at.offset(x, y, CZ + 3 * side), axisState(Blocks.STRIPPED_SPRUCE_LOG, Axis.Y));
		}
	}

	/**
	 * Boards in the gables, a low stone wall along the north side with the way in left open, and the west end closed by a
	 * timber-framed wall that is mostly window, which the evening sun comes through.
	 */
	static void walls(ServerLevel level, BlockPos at, int[] portals, int reach) {
		int east = portals[0];
		int west = portals[portals.length - 1];
		for (int x : new int[] {east, west})
			for (int z = -reach + 1; z < reach; z++)
				for (int y = BEAM + 1; y <= BEAM + 2; y++)
					if (y == BEAM + 1 || Math.abs(z) < 3)
						place(level, at.offset(x, y, CZ + z), Math.abs(z) < 3 && y == BEAM + 1 ? Blocks.BROWN_STAINED_GLASS.defaultBlockState()
							: Blocks.SPRUCE_PLANKS.defaultBlockState());
		for (int x = west + 1; x < portals[1]; x++) {
			set(level, at, x, 0, CZ - reach, Blocks.STONE_BRICKS.defaultBlockState());
			set(level, at, x, 1, CZ - reach, Blocks.STONE_BRICK_SLAB.defaultBlockState());
		}
		int wall = west - 1;
		for (int z = -reach; z <= reach; z++) {
			boolean post = Math.abs(z) == reach || Math.abs(z) == 2;
			for (int y = 0; y <= BEAM; y++) {
				BlockState state = y == 0 ? Blocks.STONE_BRICKS.defaultBlockState()
					: post ? axisState(Blocks.STRIPPED_SPRUCE_LOG, Axis.Y)
						: y == 2 || y == 6 || y == BEAM ? axisState(Blocks.STRIPPED_SPRUCE_LOG, Axis.Z)
							: y == 1 ? Blocks.BRICKS.defaultBlockState()
								: y > 6 ? Blocks.SPRUCE_PLANKS.defaultBlockState() : Blocks.GLASS_PANE.defaultBlockState();
				BlockPos pos = at.offset(wall, y, CZ + z);
				if (level.getBlockState(pos)
					.canBeReplaced() || level.getBlockState(pos)
						.is(Blocks.SPRUCE_STAIRS))
					ShowcaseRunFilmYard.shaped(level, pos, state);
			}
		}
	}

	/** A film set's lights: unseen, and only so bright that the machines read under the roof. */
	static void lights(ServerLevel level, BlockPos at) {
		for (int x = WEST + 2; x < EAST; x += 4)
			for (int side : new int[] {-3, 3})
				place(level, at.offset(x, 4, CZ + side), Blocks.LIGHT.defaultBlockState()
					.setValue(BlockStateProperties.LEVEL, 13));
	}

	/** Nothing the roof meets on its way, such as the chimney, is cut by it. */
	private static void place(ServerLevel level, BlockPos pos, BlockState state) {
		if (level.getBlockState(pos)
			.canBeReplaced())
			level.setBlock(pos, state, Block.UPDATE_ALL);
	}
}
