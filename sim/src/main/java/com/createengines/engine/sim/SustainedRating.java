package com.createengines.engine.sim;

/**
 * What an engine keeps of its torque when it is worked flat out until its block stops warming, which a dynamometer's curve, taken
 * at one temperature, does not say. A copy of the engine is held at one speed with its racks open: first at the warm temperature,
 * for the figure it starts from, then heating until it has settled. Run a few ticks at a time, since the whole of it is too much
 * for one.
 */
public final class SustainedRating {

	/** Ticks before the first figure is taken: long enough for a turbo to spool. */
	private static final int SPOOL = 120;
	/** Ticks of heating: many times what a block takes to settle. */
	private static final int HEATING = 1200;
	/** Ticks each figure is the average of, so that where in a cycle the run stops does not matter. */
	private static final int READING = 40;

	/** Ticks the whole run takes. */
	public static final int TICKS = SPOOL + HEATING;

	private final EngineSimulation engine;
	private final double omega;
	private final int direction;
	private int ran;
	private double fresh, settled;

	/**
	 * @param live the engine as it stands, with its block's surface and its cooling
	 * @param rpm  the speed it is worked at, the one it makes its most power at
	 */
	public SustainedRating(EngineSimulation live, double rpm) {
		engine = Dynamometer.rig(live, false);
		engine.thermal()
			.setTemperature(Thermal.NORMAL);
		BenchCooling.match(live, engine);
		omega = EngineSimulation.rpmToOmega(rpm);
		direction = live.direction();
	}

	/** Runs up to {@code ticks} more. Returns whether the run is over. */
	public boolean advance(int ticks) {
		for (int i = 0; i < ticks && ran < TICKS; i++) {
			if (ran == SPOOL)
				engine.setThermalLive(true);
			engine.tickDriven(omega, direction);
			ran++;
			if (ran > SPOOL - READING && ran <= SPOOL)
				fresh += engine.netTorque() / READING;
			if (ran > TICKS - READING)
				settled += engine.netTorque() / READING;
		}
		return ran >= TICKS;
	}

	/** The torque it starts with, warm, in the simulation's own units; 0 until the run has passed it. */
	public double fresh() {
		return ran >= SPOOL ? fresh : 0;
	}

	/** The share of that it still makes once its block has settled, 0 to 1; 1 for an engine that makes none to lose. */
	public double held() {
		return ran < TICKS || fresh <= 0 ? 1 : SimMath.clamp(settled / fresh, 0, 1);
	}

	/** The temperature of its block now, in the simulation's own units ({@link Thermal}). */
	public double temperature() {
		return engine.thermal()
			.temperature();
	}
}
