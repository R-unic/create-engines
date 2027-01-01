package com.createengines.client;

import static com.createengines.client.ShowcaseRun.set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * The loading bank beside the truck's tail: brick on a stone foot, a timber deck as high as the truck's bed, and steps up to it from
 * the yard. From the ground nobody sees the bed, so nobody could put anything on it. Part of {@link ShowcaseRunFilm}.
 */
final class ShowcaseRunFilmBank {

	private static final int WEST = 19;
	private static final int EAST = 22;
	/** As near to the truck as somebody may stand ({@link ShowcaseRunFilmPath#lane}). */
	private static final int NORTH = -1;
	private static final int SOUTH = 0;
	private static final int HIGH = 3;

	private ShowcaseRunFilmBank() {
	}

	static void build(ServerLevel level, BlockPos at) {
		for (int x = WEST; x <= EAST; x++)
			for (int z = NORTH; z <= SOUTH; z++) {
				boolean corner = (x == WEST || x == EAST) && z == SOUTH;
				set(level, at, x, 0, z, (corner ? Blocks.CHISELED_STONE_BRICKS : (x + z) % 3 == 0 ? Blocks.MOSSY_STONE_BRICKS : Blocks.STONE_BRICKS).defaultBlockState());
				set(level, at, x, 1, z, (corner ? Blocks.STONE_BRICKS : Blocks.BRICKS).defaultBlockState());
				set(level, at, x, HIGH - 1, z, ShowcaseRunFilmHall.TIMBER.defaultBlockState()
					.setValue(BlockStateProperties.AXIS, x == WEST || x == EAST ? Axis.Z : Axis.X));
				clear(level, at, x, HIGH, z);
			}
		// One flight along the truck's side, past the lamp post
		BlockState step = Blocks.STONE_BRICK_STAIRS.defaultBlockState()
			.setValue(StairBlock.FACING, Direction.EAST);
		for (int up = 0; up < HIGH - 1; up++) {
			int x = WEST - HIGH + 1 + up;
			for (int y = 0; y < up; y++)
				set(level, at, x, y, NORTH, Blocks.STONE_BRICKS.defaultBlockState());
			set(level, at, x, up, NORTH, step);
			clear(level, at, x, up + 1, NORTH);
		}
	}

	/** Room to stand there, whatever grew. */
	private static void clear(ServerLevel level, BlockPos at, int x, int from, int z) {
		for (int y = from; y < from + 2; y++)
			set(level, at, x, y, z, Blocks.AIR.defaultBlockState());
	}
}
