package com.createengines.client.designer;

import java.util.Map;

import com.createengines.content.camshaft.CamshaftBlockEntity;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.content.pack.PackView;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;

import net.createmod.catnip.animation.AnimationTickHolder;
import net.createmod.catnip.levelWrappers.SchematicLevel;
import net.minecraft.core.BlockPos;

/**
 * Turns the drive line of the designer's view, every part from the one angle {@link DesignerSpin} adds up, so that shafts, cogs,
 * crank, pistons and cams stay in step through any change of speed. Call once a frame, before the view is drawn.
 */
final class DesignerPoser {

	private final DesignerSpin spin = new DesignerSpin();
	private SchematicLevel shown;
	private Map<BlockPos, Float> ratios = Map.of();

	/** Stands the engine as built, or with {@code running}, turns it on at {@code shaft} rotations a minute for the crank. */
	void pose(SchematicLevel build, float shaft, boolean running) {
		if (build != shown) {
			shown = build;
			ratios = PackView.ratios(build);
			spin.rest();
		}
		float time = AnimationTickHolder.getRenderTime(build);
		float rpm = running ? shaft : 0;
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
			// The engine's own parts keep an angle of their own, which would drift from the shafts': it is set outright
			if (part instanceof CrankshaftBlockEntity crank)
				crank.pose(time, degrees);
			else if (part instanceof CamshaftBlockEntity cam)
				cam.pose(time, degrees);
		}
	}
}
