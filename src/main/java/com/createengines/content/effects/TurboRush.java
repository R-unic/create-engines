package com.createengines.content.effects;

/**
 * How much air a turbo is heard to move, from what its engine last said of it: next to none off the throttle, where the wheel only
 * coasts, a cruise's worth on it, and more while the wheel is still climbing. The whistle's rush of air and its loudness follow
 * it. Asked once a tick by whatever stands for the turbo on the client: its own block, or the pack it is in. Pure Java, so it is
 * tested without a game.
 */
public final class TurboRush {

	/** Off the throttle: the wheel coasts with next to nothing going through it. */
	public static final float COASTING = 0.1f;
	/** Off the throttle with anti-lag burning ahead of the turbine, which keeps the wheel driven. */
	public static final float ANTI_LAG = 0.7f;
	/** On the throttle with the wheel holding its speed: the whistle as it was made. */
	public static final float CRUISE = 1;
	/** Charging as hard as it is heard to. */
	public static final float MOST = 2;

	/** The whistle's loudness while coasting, against its loudness at a cruise. */
	private static final float COASTING_GAIN = 0.55f;
	/** The same while charging its hardest. */
	private static final float MOST_GAIN = 1.35f;
	/** How much more air for each share of design speed the wheel is ahead of where it lately was. */
	private static final float CHARGE = 3.5f;
	/** The share of the way the lately figure closes on the wheel each tick: about half a second behind it. */
	private static final float FOLLOWS = 0.08f;
	/** The share of the way the air moves each tick, building and dying. */
	private static final float BUILDS = 0.3f;
	private static final float DIES = 0.2f;

	/** The wheel's speed lately; not a number until one has been seen. */
	private float lately = Float.NaN;
	private float rush = COASTING;

	/**
	 * One tick.
	 *
	 * @param spool   the wheel's speed, a share of its design speed
	 * @param lifted  the engine is off the throttle
	 * @param antiLag fuel is burning ahead of the turbine
	 * @return the air now, {@link #COASTING} to {@link #MOST}
	 */
	public float step(float spool, boolean lifted, boolean antiLag) {
		float wheel = Float.isFinite(spool) ? Math.max(0, spool) : 0;
		lately = Float.isNaN(lately) ? wheel : lately + (wheel - lately) * FOLLOWS;
		float wanted = lifted ? antiLag ? ANTI_LAG : COASTING : Math.min(MOST, CRUISE + CHARGE * Math.max(0, wheel - lately));
		rush += (wanted - rush) * (wanted > rush ? BUILDS : DIES);
		return rush;
	}

	public float rush() {
		return rush;
	}

	/** Forgets the wheel, for when its engine has gone. */
	public void reset() {
		lately = Float.NaN;
		rush = COASTING;
	}

	/** What the whistle's loudness is multiplied by for this much air; 1 at a cruise, and for what is not a number. */
	public static float gain(float rush) {
		if (rush < CRUISE)
			return COASTING_GAIN + (1 - COASTING_GAIN) * Math.max(0, rush - COASTING) / (CRUISE - COASTING);
		return rush > CRUISE ? 1 + (MOST_GAIN - 1) * Math.min(1, (rush - CRUISE) / (MOST - CRUISE)) : 1;
	}
}
