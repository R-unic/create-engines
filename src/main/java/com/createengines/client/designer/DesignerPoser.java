package com.createengines.client.designer;

import java.util.Map;

import com.createengines.client.FlywheelPose;
import com.createengines.content.camshaft.CamshaftBlockEntity;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.content.airflow.CarburetorBlockEntity;
import com.createengines.content.governor.GovernorBlockEntity;
import com.createengines.content.pack.PackView;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;

import net.createmod.catnip.animation.AnimationTickHolder;
import net.createmod.catnip.levelWrappers.SchematicLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Turns the drive line of the designer's view, every part from the one angle {@link DesignerSpin} adds up, so that shafts, cogs,
 * crank, pistons and cams stay in step through any change of speed, and moves its governors. Call once a frame, before the
 * view is drawn.
 */
final class DesignerPoser {

	private final DesignerSpin spin = new DesignerSpin();
	private SchematicLevel shown;
	private Map<BlockPos, Float> ratios = Map.of();
	/** The client tick the governors were last stepped on. */
	private int stepped;
	/** The most ticks of their movement made up at once, after the view has been out of sight. */
	private static final int CATCH_UP = 5;

	/** Stands the engine as built, or with {@code running}, turns it on at {@code shaft} rotations a minute for the crank. */
	void pose(SchematicLevel build, float shaft, boolean running) {
		if (build != shown) {
			shown = build;
			ratios = PackView.ratios(build);
			spin.rest();
		}
		float time = AnimationTickHolder.getRenderTime(build);
		float rpm = running ? shaft : 0;
		govern(build, rpm, running);
		double angle = 0;
		if (running)
			angle = spin.turn(time, rpm);
		else
			spin.rest();
		for (Map.Entry<BlockPos, Float> entry : ratios.entrySet()) {
			if (!(build.getBlockEntity(entry.getKey()) instanceof KineticBlockEntity part))
				continue;
			float ratio = entry.getValue();
			double degrees = angle * ratio;
			part.setSpeed(part instanceof BeltBlockEntity ? DesignerSpin.exactSpeed(degrees, time)
				: DesignerSpin.speed(degrees, rpm * ratio, time));
			FlywheelPose.set(part);
			// The engine's own parts keep an angle of their own, which would drift from the shafts': it is set outright
			if (part instanceof CrankshaftBlockEntity crank)
				crank.pose(time, degrees);
			else if (part instanceof CamshaftBlockEntity cam)
				cam.pose(time, degrees);
		}
	}

	/** A governor steps by the tick, not the frame, and reads the crank's speed against the speed it is set to hold. */
	private void govern(SchematicLevel build, float rpm, boolean running) {
		int now = AnimationTickHolder.getTicks();
		int ticks = Math.min(CATCH_UP, Math.max(0, now - stepped));
		stepped = now;
		if (ticks == 0)
			return;
		for (BlockEntity entity : build.getBlockEntities())
			if (entity instanceof CarburetorBlockEntity carburetor) {
				carburetor.show(running ? Math.abs(rpm) : 0, 0.5f);
				for (int i = 0; i < ticks; i++)
					carburetor.animate();
			} else if (entity instanceof GovernorBlockEntity governor) {
				governor.show(Math.abs(rpm), (float) governor.governedSpeed(), 0);
				for (int i = 0; i < ticks; i++)
					governor.animate(running);
			}
	}
}
