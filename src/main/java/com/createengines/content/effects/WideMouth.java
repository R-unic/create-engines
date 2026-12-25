package com.createengines.content.effects;

import com.createengines.content.airflow.PlainManifoldBlock;
import com.createengines.content.airflow.PortOpeningBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Whether the intake roar comes out of a Hi-flow pipe (2.8): the pipe behind the opening is wide, so the gulp is fuller and a
 * little lower. Only the sound; a mouth on a standard pipe sounds as it always did.
 */
final class WideMouth {

	/** How much louder the roar of a wide mouth is. */
	static final float LOUDER = 1.3f;
	/** How much lower it is pitched. */
	static final float LOWER = 0.9f;

	private WideMouth() {
	}

	/** Whether the opening that breathes at {@code mouth} (a point in the air just off it) sits on a Hi-flow pipe. */
	static boolean at(Level level, Vec3 mouth) {
		BlockPos air = BlockPos.containing(mouth);
		for (Direction back : Direction.values()) {
			BlockPos opening = air.relative(back);
			BlockState state = level.getBlockState(opening);
			if (state.getBlock() instanceof PortOpeningBlock && PortOpeningBlock.breathesThrough(state, back.getOpposite()))
				return level.getBlockState(opening.relative(state.getValue(PortOpeningBlock.FACING)
						.getOpposite()))
					.getBlock() instanceof PlainManifoldBlock pipe && pipe.wide();
		}
		return false;
	}
}
