package com.createengines.content.cylinder;

import com.createengines.engine.sim.CamProfile;

/**
 * Lays a two-stroke's turn of the crank over the marks a four-stroke's effects read, so the flash, the gas in the bore and
 * the puffs need no second set: in the two-stroke's cycle degrees (720 to one turn, 0 at bottom dead centre) the charge
 * comes in until its exhaust closes, is squeezed to top dead centre, burns until its exhaust opens and then blows out.
 * Kept free of the game so it can be tested.
 */
final class TwoStrokeLook {

	private static final double CYCLE = 720;
	/** Where a four-stroke's exhaust opens, which is where its effects throw their smoke. */
	private static final double PUFF = CamProfile.BASIC.exhaustOpen();

	private TwoStrokeLook() {
	}

	/** The cycle degrees of a crankcase engine whose piston is {@code pastTopDeadCentre} crank degrees past the top. */
	static double crankcaseCycle(double pastTopDeadCentre) {
		double cycle = (2 * pastTopDeadCentre + 360) % CYCLE;
		return cycle < 0 ? cycle + CYCLE : cycle;
	}

	/** The four-stroke's cycle degrees that show what a two-stroke with these ports is doing at {@code cycle}. */
	static double of(double cycle, CamProfile ports) {
		double shut = ports.exhaustClose();
		double open = ports.exhaustOpen();
		if (cycle < shut)
			return 180 * cycle / shut;
		if (cycle < 360)
			return 180 + 180 * (cycle - shut) / (360 - shut);
		if (cycle < open)
			return 360 + (PUFF - 360) * (cycle - 360) / (open - 360);
		return PUFF + (CYCLE - PUFF) * (cycle - open) / (CYCLE - open);
	}
}
