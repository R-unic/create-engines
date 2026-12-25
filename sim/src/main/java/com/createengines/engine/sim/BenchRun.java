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
		fullLoad = torqueAtMostPower(measured.curve());
	}

	/** The torque of a curve at the speed it makes its most power, however fast that is. */
	static double torqueAtMostPower(double[] curve) {
		double most = 0, torque = 0;
		for (int i = 0; i < curve.length; i++) {
			double power = curve[i] * Dynamometer.speed(i);
			most = Math.max(most, power);
			if (power == most)
				torque = curve[i];
		}
		return torque;
	}

	/** The torque the brake holds fully on; 0 until the curve is whole. */
	double fullLoad() {
		return fullLoad;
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
		stalled = engine.rpm() < STALLED_RPM ? stalled + 1 : 0;
		if (stalled >= RESTART_AFTER && throttle > 0)
			start(engine.direction());
	}

	private static double share(double of) {
		return Double.isNaN(of) ? 0 : SimMath.clamp(of, 0, 1);
	}

	public double rpm() {
		return engine.rpm();
	}

	public boolean stalled() {
		return stalled > 0;
	}

	/** The temperature of its block, in the simulation's own units ({@link Thermal}). */
	public double temperature() {
		return engine.thermal()
			.temperature();
	}
}
