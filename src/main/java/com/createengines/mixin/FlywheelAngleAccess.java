package com.createengines.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import com.simibubi.create.content.kinetics.flywheel.FlywheelBlockEntity;

/**
 * The angle Create draws its Flywheel's wheel at, which only the block entity's own tick adds to and nothing else can set.
 * {@link com.createengines.client.FlywheelPose} sets it for a flywheel that is drawn but never ticks. Where the mixin does not
 * apply, a flywheel is not an instance of this and its wheel stands still in those pictures, as it did before.
 */
@Mixin(value = FlywheelBlockEntity.class, remap = false)
public interface FlywheelAngleAccess {

	@Accessor("angle")
	float createEngines$angle();

	@Accessor("angle")
	void createEngines$setAngle(float angle);
}
