package com.createengines.engine.sim;

/**
 * A copy of an engine running free on the bench, to be tried out: a throttle that opens its racks and a brake that loads its
 * shaft. It burns no fuel of the engine's and boils off none of its coolant. A copy that stalls is turned over again after a
 * moment, so that letting the throttle go is not the end of the run.
 */
public final class BenchRun {

	/** Revolutions a minute it is turned over to, to start it. */
	private static final double STARTING_RPM = 300;
	/** Slower than this it has stalled. */
	private static final double STALLED_RPM = 5;
	/** Ticks it stands stalled before it is turned over again. */
	private static final int RESTART_AFTER = 30;

	private final EngineSimulation engine;
	private final double maxOmega;
	/** The curve of the engine, taken a speed a tick, for how hard the brake can hold it. */
	private final Dynamometer.Measurement measured;
	private double fullLoad;
	private int stalled;

	/**
	 * @param live   the engine as it stands, with its block's surface and its cooling
	 * @param maxRpm the fastest its crank may turn, as its network would hold it
	 */
	public BenchRun(EngineSimulation live, double maxRpm) {
		measured = new Dynamometer.Measurement(live, maxRpm);
		engine = Dynamometer.rig(live, false);
		BenchCooling.match(live, engine);
		engine.setThermalLive(true);
		maxOmega = EngineSimulation.rpmToOmega(maxRpm);
		start(live.direction());
	}

	/** One speed more of the curve; once it is whole the brake fully on is the torque at the speed of most power. */
	private void measure() {
		if (fullLoad > 0 || !measured.advance())
			return;
		double[] curve = measured.curve();
		double most = 0;
		for (int i = 0; i < curve.length && i < Dynamometer.SPEEDS.length; i++)
			if (curve[i] * Dynamometer.speed(i) > most) {
				most = curve[i] * Dynamometer.speed(i);
				fullLoad = curve[i];
			}
	}

	private void start(int direction) {
		engine.restore(engine.angle(), EngineSimulation.rpmToOmega(STARTING_RPM), direction);
		stalled = 0;
	}

	/**
	 * One tick of the run.
	 *
	 * @param throttle how far the racks are open, 0 to 1
	 * @param load     how hard the brake is on, 0 to 1
	 */
	public void tick(double throttle, double load) {
		measure();
		for (CylinderModel cylinder : engine.cylinders())
			cylinder.rack = share(throttle);
		engine.tickFree(share(load) * fullLoad, maxOmega);
		if (engine.rpm() >= STALLED_RPM)
			stalled = 0;
		else if (++stalled >= RESTART_AFTER && throttle > 0)
			start(engine.direction());
	}

	private static double share(double of) {
		return of > 0 ? Math.min(1, of) : 0;
	}

	public double rpm() {
		return engine.rpm();
	}

	public boolean stalled() {
		return engine.rpm() < STALLED_RPM;
	}

	/** The temperature of its block, in the simulation's own units ({@link Thermal}). */
	public double temperature() {
		return engine.thermal()
			.temperature();
	}
}
