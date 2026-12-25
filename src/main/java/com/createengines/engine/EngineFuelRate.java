package com.createengines.engine;

/** What an engine burns flat out, taken with its torque curve, for a screen that tells a design's figures before it is built. */
public final class EngineFuelRate {

	private EngineFuelRate() {
	}

	/** Fuel burnt at full load at the point of {@link EngineController#curve} nearest {@code rpm}, mB a minute, as goggles count it. */
	public static float at(EngineController engine, float rpm) {
		return engine.ratings.fuelAt(rpm);
	}
}
