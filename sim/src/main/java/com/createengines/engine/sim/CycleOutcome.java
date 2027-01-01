package com.createengines.engine.sim;

import com.createengines.api.sim.Chamber;

/** Names what a finished cycle came to, from its figures. Shared by {@link CylinderModel} and {@link Chamber}. */
final class CycleOutcome {

	private CycleOutcome() {
	}

	/** {@link #settle(CycleStats, double)} for a full-size four-stroke's floor of air. */
	static void settle(CycleStats current) {
		settle(current, CylinderModel.MIN_FRESH_AIR);
	}

	/**
	 * Sets {@code current.result} from what the cycle did.
	 *
	 * @param leastAir the fresh charge below which the cylinder had no air to burn
	 */
	static void settle(CycleStats current, double leastAir) {
		if (current.fuelInjected <= 0 && current.oilBled <= 0)
			// A MAF sensor that cut the shot to nothing did so because there was nothing to burn it with
			current.result = current.mafCut > 0 && current.freshAirAtInjection < leastAir ? CycleResult.NO_AIR
				: CycleResult.NO_FUEL;
		else if (current.fuelBurned > 0)
			current.result = CycleResult.FIRED;
		else if (current.freshAirAtInjection < leastAir)
			current.result = CycleResult.NO_AIR;
		else if (current.deadSparks > 0 && current.sparks == 0)
			current.result = CycleResult.NO_SPARK;
		else if (current.flameOut < 0)
			current.result = CycleResult.TOO_LEAN;
		else if (current.flameOut == 2)
			current.result = CycleResult.FOULED;
		else if (current.flameOut > 0)
			current.result = CycleResult.TOO_RICH;
		else
			current.result = CycleResult.NO_IGNITION;
	}
}
