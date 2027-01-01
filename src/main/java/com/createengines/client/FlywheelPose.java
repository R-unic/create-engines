package com.createengines.client;

import com.createengines.mixin.FlywheelAngleAccess;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;

import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Turns Create's Flywheel where it is drawn but never ticked: a packed engine's miniature and the designer's view. Create draws
 * the wheel at an angle its tick adds up, so there it is set to its shaft's, which comes from the speed and the clock. Call it
 * each frame, after the speed is set.
 */
public final class FlywheelPose {

	private FlywheelPose() {
	}

	public static void set(KineticBlockEntity part) {
		if (part instanceof FlywheelAngleAccess wheel)
			wheel.createEngines$setAngle((float) Math.toDegrees(KineticBlockEntityRenderer.getAngleForBe(part, part.getBlockPos(),
				part.getBlockState()
					.getValue(BlockStateProperties.AXIS))));
	}
}
