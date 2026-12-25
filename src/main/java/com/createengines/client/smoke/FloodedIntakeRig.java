package com.createengines.client.smoke;

import com.createengines.gametest.TestEngine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

/** Floods the Air Intake of a {@link TestEngine}, for the client harnesses' engine that must never fire. */
public final class FloodedIntakeRig {

	private FloodedIntakeRig() {
	}

	/** Stands water in a glass box on the intake: its end is closed, so water there floods nothing. */
	public static void flood(Level level, BlockPos engine) {
		BlockPos over = engine.offset(TestEngine.AIR_INTAKE)
			.above();
		for (Direction side : Direction.Plane.HORIZONTAL)
			if (level.isEmptyBlock(over.relative(side)))
				level.setBlock(over.relative(side), Blocks.GLASS.defaultBlockState(), 3);
		level.setBlock(over, Blocks.WATER.defaultBlockState(), 3);
	}
}
