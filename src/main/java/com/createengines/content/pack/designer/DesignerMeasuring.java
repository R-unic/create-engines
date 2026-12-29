package com.createengines.content.pack.designer;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.createengines.content.pack.PackSize;
import com.createengines.content.pack.PackedDesign;
import com.createengines.content.pack.PackedEngine;
import com.createengines.engine.EngineBench;
import com.createengines.engine.EngineController;
import com.createengines.engine.EngineFuelRate;
import com.createengines.engine.EngineSummary;
import com.createengines.engine.sim.PlateFigures;
import com.createengines.engine.sim.SustainedRating;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/**
 * The runs a designer makes of its build: the design at each size in turn, the size the designer is set to first. Each is run as
 * a pack until it has its curve, and then soaked at the speed of its most power to see what heat leaves of it. A few ticks of
 * work a tick, so a large engine does not stall the server.
 */
final class DesignerMeasuring {

	/** Most ticks spent waiting for one curve. */
	private static final int CURVE_LIMIT = 1200;
	/** Ticks of the soak run in one tick. */
	private static final int SOAK_PER_TICK = 60;

	private final Level world;
	private final BlockPos at;
	private final PackedDesign design;
	private final Deque<PackSize> waiting = new ArrayDeque<>();
	private final DesignerRun[] runs = new DesignerRun[PackSize.values().length];

	private @Nullable PackSize size;
	private @Nullable PackedEngine preview;
	private int ran;
	private @Nullable SustainedRating soak;
	private float[] rpm = new float[0], torque = new float[0];
	private float fuel;
	/** The gaps between firings of the first size run; every size fires alike. */
	private float[] firings = new float[0];

	DesignerMeasuring(Level world, BlockPos at, PackedDesign design, PackSize first) {
		this.world = world;
		this.at = at;
		this.design = design;
		waiting.add(first);
		for (PackSize each : PackSize.values())
			if (each != first)
				waiting.add(each);
		java.util.Arrays.fill(runs, DesignerRun.NONE);
	}

	boolean done() {
		return size == null && waiting.isEmpty();
	}

	/** The runs so far, by size. */
	List<DesignerRun> runs() {
		return new ArrayList<>(java.util.Arrays.asList(runs));
	}

	float[] firings() {
		return firings;
	}

	/** One tick of work. Returns whether a size has just been finished. */
	boolean tick() {
		if (size == null) {
			size = waiting.poll();
			if (size == null)
				return false;
			preview = PackedEngine.start(world, at, design, size);
			if (preview != null)
				DesignerInspection.chargeWhatItWould(preview);
			ran = 0;
			soak = null;
			return preview == null && finish(DesignerRun.NONE);
		}
		if (soak != null) {
			if (!soak.advance(SOAK_PER_TICK))
				return false;
			return finish(new DesignerRun(rpm, torque, fuel, (float) soak.held(), (float) soak.temperature()));
		}
		preview.tick();
		ran++;
		EngineController engine = preview.crank()
			.controller();
		// The curve a dynamometer would show: none of it until the engine has been run through every speed
		EngineController.Curve curve = engine == null ? null : engine.curve();
		if (curve == null || !curve.complete())
			return ran >= CURVE_LIMIT && finish(DesignerRun.NONE);
		rpm = curve.rpm()
			.clone();
		torque = curve.torque()
			.clone();
		PlateFigures figures = PlateFigures.of(rpm, torque);
		EngineSummary said = preview.summary();
		if (firings.length == 0 && said != null)
			firings = said.firingIntervals();
		if (figures == null)
			return finish(new DesignerRun(rpm, torque, 0, 1, 0));
		fuel = EngineFuelRate.at(engine, figures.powerRpm());
		soak = EngineBench.soak(engine, figures.powerRpm());
		return false;
	}

	private boolean finish(DesignerRun run) {
		runs[size.ordinal()] = run;
		size = null;
		close();
		return true;
	}

	/** Lets go of the engine being run. */
	void close() {
		if (preview != null)
			preview.close();
		preview = null;
		soak = null;
	}
}
