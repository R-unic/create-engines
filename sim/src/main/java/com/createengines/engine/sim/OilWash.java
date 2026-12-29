package com.createengines.engine.sim;

import java.util.List;

import com.createengines.api.sim.TorqueSource;

/**
 * Fuel the cylinders failed to burn washes the oil off their walls and into the sump, thinning it for every part of the
 * engine however well it is supplied; an engine that burns what it is given boils the fuel back out. Part of
 * {@link EngineSimulation}, once a rotor cycle.
 */
final class OilWash {

	/** Oil strength lost per rotor cycle, times how far the unburned share of the fuel is past what counts as rich. */
	private static final double DILUTION_PER_CYCLE = 0.06;
	/** Oil strength regained per rotor cycle spent burning what it is given. */
	private static final double BOIL_OFF_PER_CYCLE = 0.04;

	private OilWash() {
	}

	/** Fuel is only counted from cylinders that took some in, so one with nothing injected neither washes nor cleans. */
	static void cycle(List<TorqueSource> sources, Lubrication lubrication) {
		double unburned = 0;
		int injecting = 0;
		for (int i = 0; i < sources.size(); i++) {
			double fraction = sources.get(i).unburnedFraction();
			if (fraction < 0)
				continue;
			injecting++;
			unburned += fraction;
		}
		if (injecting == 0)
			return;
		double mean = unburned / injecting;
		if (!Tuning.oilDilution) {
			lubrication.setDilution(0);
			return;
		}
		if (mean > Mixture.RICH_UNBURNED)
			lubrication.dilute((mean - Mixture.RICH_UNBURNED) * DILUTION_PER_CYCLE * Balance.oilDilutionRate);
		else
			lubrication.boilOff(BOIL_OFF_PER_CYCLE);
	}
}
