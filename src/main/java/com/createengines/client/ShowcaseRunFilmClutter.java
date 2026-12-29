package com.createengines.client;

import static com.createengines.client.ShowcaseRun.CZ;
import static com.createengines.client.ShowcaseRun.set;
import static com.createengines.client.ShowcaseRunFilmYard.stairs;
import static com.createengines.client.ShowcaseRunWorks.axisState;

import com.simibubi.create.AllBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SlabType;

/** What lies about where people work, each heap where it would be used. Part of {@link ShowcaseRunFilm}. */
final class ShowcaseRunFilmClutter {

	private ShowcaseRunFilmClutter() {
	}

	private static BlockState barrel(Direction facing) {
		return Blocks.BARREL.defaultBlockState()
			.setValue(BlockStateProperties.FACING, facing);
	}

	private static void heap(ServerLevel level, BlockPos at, Block block, int[]... cells) {
		for (int[] cell : cells)
			set(level, at, cell[0], cell[1], cell[2], block.defaultBlockState());
	}

	static void build(ServerLevel level, BlockPos at) {
		int line = ShowcaseRunFilmWing.LINE;
		// Ore tipped at the wing's north door, with a barrow of it on the way in
		heap(level, at, Blocks.RAW_IRON_BLOCK, new int[][] {{line - 3, 0, -18}, {line - 2, 0, -18}, {line - 3, 0, -19}, {line - 2, 0, -19},
			{line - 4, 0, -18}, {line - 3, 1, -18}});
		heap(level, at, Blocks.COBBLESTONE_SLAB, new int[][] {{line - 1, 0, -19}, {line - 4, 0, -19}, {line - 2, 1, -18}});
		set(level, at, line + 2, 0, -18, barrel(Direction.UP));
		set(level, at, line + 3, 0, -18, barrel(Direction.NORTH));
		// Raw iron by the arm's barrel
		heap(level, at, Blocks.RAW_IRON_BLOCK, new int[][] {{line + 4, 0, -11}, {line + 4, 0, -12}, {line + 4, 1, -12}});
		// The kiln's woodpile, under the eaves on the open side
		for (int z = -6; z <= -5; z++)
			for (int i = 0; i < 3; i++)
				set(level, at, line + 7 - (i == 2 ? 0 : i), i == 2 ? 1 : 0, z, axisState(Blocks.SPRUCE_LOG, Axis.Z));
		// A fitter's bench by the presses
		set(level, at, -9, 0, CZ + 4, Blocks.SMITHING_TABLE.defaultBlockState());
		set(level, at, -8, 0, CZ + 4, Blocks.ANVIL.defaultBlockState()
			.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
		set(level, at, -7, 0, CZ + 4, barrel(Direction.UP));
		set(level, at, -7, 1, CZ + 4, Blocks.LANTERN.defaultBlockState());
		// Finished plate on a pallet, waiting
		for (int x = -7; x <= -6; x++)
			for (int z = CZ - 4; z <= CZ - 3; z++) {
				set(level, at, x, 0, z, ShowcaseRunFilmTrain.slab(Blocks.SPRUCE_SLAB, SlabType.TOP));
				if (x == -7 || z == CZ - 3)
					set(level, at, x, 1, z, Blocks.HEAVY_WEIGHTED_PRESSURE_PLATE.defaultBlockState());
			}
		// Stores against the hall's west end, inside
		int west = -21;
		set(level, at, west, 0, CZ + 4, barrel(Direction.UP));
		set(level, at, west, 1, CZ + 4, barrel(Direction.EAST));
		set(level, at, west + 1, 0, CZ + 4, barrel(Direction.NORTH));
		set(level, at, west, 0, CZ + 3, AllBlocks.INDUSTRIAL_IRON_BLOCK.getDefaultState());
		// Drums by the fuel tank, and a step to its valve
		set(level, at, 2, 0, CZ + 6, AllBlocks.COPPER_CASING.getDefaultState());
		set(level, at, 3, 0, CZ + 6, barrel(Direction.UP));
		set(level, at, -1, 0, CZ + 5, stairs(Blocks.STONE_BRICK_STAIRS, Direction.EAST, false));
	}
}
