package com.createengines.content.airflow;

/**
 * How a carburetor's moving parts stand: the throttle lever on its lid swings with how full the engine is breathing, and
 * the stem in the middle dips with each gulp of air, quicker as the engine turns faster. Stepped once a tick on the client.
 */
public final class CarburetorMotion {

	/** The lever's swing either side of straight out, degrees. */
	public static final float SWING = 35;
	/** How far the stem dips at most, pixels. */
	public static final float DIP = 0.75f;
	/** Engine revolutions to one gulp, so that it can be followed by eye. */
	private static final float REVS_PER_GULP = 2;
	/** The most gulps shown in a tick: any more and they would not be seen at all. */
	private static final float MOST = 0.23f;
	private static final float EASE = 0.3f;

	private float opening;
	private float previousOpening;
	/** Gulps gone by, and as of the last tick; kept small so it stays exact. */
	private float phase;
	private float previousPhase;
	private float strength;
	private float previousStrength;

	/**
	 * @param rpm    the engine's speed
	 * @param charge how full its breaths are, 0 to 1; more, on boost, is held at 1
	 */
	public void tick(float rpm, float charge) {
		previousOpening = opening;
		previousPhase = phase;
		previousStrength = strength;
		float speed = Math.abs(rpm);
		float wanted = speed > 0 ? Math.max(0, Math.min(1, charge)) : 0;
		opening += (wanted - opening) * EASE;
		strength += ((speed > 0 ? 0.4f + 0.6f * wanted : 0) - strength) * EASE;
		phase += Math.min(MOST, speed / 60 / 20 / REVS_PER_GULP * 2);
		if (phase >= 1) {
			float whole = (float) Math.floor(phase);
			phase -= whole;
			previousPhase -= whole;
		}
		if (speed == 0 && strength < 0.01f)
			strength = 0;
		if (speed == 0 && opening < 0.01f)
			opening = 0;
	}

	/** The lever's angle from the middle of its swing, degrees: shut at one end, wide open at the other. */
	public float leverAngle(float partialTicks) {
		float at = previousOpening + (opening - previousOpening) * partialTicks;
		return -SWING + 2 * SWING * at;
	}

	/** How far down the stem is, pixels. */
	public float dip(float partialTicks) {
		float at = previousPhase + (phase - previousPhase) * partialTicks;
		float pull = (float) Math.max(0, Math.sin(at * 2 * Math.PI));
		return DIP * pull * (previousStrength + (strength - previousStrength) * partialTicks);
	}
}
