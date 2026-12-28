package com.createengines.content.effects;

/**
 * When a turbo's valves are heard to open, from what its engine last said of it: the blow-off valve on a redstone signal or on a
 * lift off the throttle with boost still in the pipe, and the wastegate as it swings open to hold the limit. Asked once a tick by
 * whatever stands for the turbo on the client: its own block, or the pack it is in. Pure Java, so it is tested without a game.
 */
public final class BlowOffValve {

	/** What a tick brings. */
	public enum Act {
		NOTHING,
		/** The wastegate swings open to hold the limit: a soft, high flutter. */
		CHUFFS,
		/** The blow-off valve dumps the charge: a thump, a hiss and a flutter. */
		OPENS
	}

	/** Less boost than this is let go in silence. */
	public static final float HEARD_FROM = 0.25f;
	/** Ticks between one lift off the throttle that opens the valve and the next, however the driver blips it. */
	private static final int LIFT_INTERVAL = 20;
	/** Ticks between one chuff of the wastegate and the next. */
	private static final int CHUFF_INTERVAL = 40;
	/** How much of the best boost lately is forgotten each tick. */
	private static final float FORGOTTEN = 0.01f;

	private boolean wasVenting;
	private boolean wasRegulating;
	/** Off the throttle at the last tick; true while there is nothing to go on. */
	private boolean wasLifted = true;
	private float held;
	private long lastLift = Long.MIN_VALUE / 2;
	private long lastChuff = Long.MIN_VALUE / 2;

	/**
	 * One tick.
	 *
	 * @param now     the world's clock
	 * @param density the player's effect density: half of it, twice the gap between two openings
	 * @param boost   what the compressor makes now, atmospheres; 0 with no engine
	 * @param open    the wastegate stands open
	 * @param dumping a redstone signal is what holds it open
	 * @param lifted  the engine is off the throttle, or there is none
	 */
	public Act step(long now, double density, float boost, boolean open, boolean dumping, boolean lifted) {
		// By the time a client hears of the open valve the gauge has started to fall, so the best of the last moment counts
		held = Math.max(boost, held - FORGOTTEN);
		boolean venting = open && dumping;
		boolean opens = venting && !wasVenting;
		if (!opens && lifted && !wasLifted && held >= HEARD_FROM && due(now, lastLift, LIFT_INTERVAL, density)) {
			lastLift = now;
			opens = true;
		}
		wasLifted = lifted;
		wasVenting = venting;
		boolean regulating = open && !dumping;
		boolean chuffs = !opens && regulating && !wasRegulating && boost >= HEARD_FROM && due(now, lastChuff, CHUFF_INTERVAL, density);
		wasRegulating = regulating;
		if (chuffs) {
			lastChuff = now;
			return Act.CHUFFS;
		}
		return opens && held >= HEARD_FROM ? Act.OPENS : Act.NOTHING;
	}

	/** The best boost of the last moment: what goes when the valve opens. */
	public float held() {
		return held;
	}

	/**
	 * How loud the blow-off is for the boost that goes with it: a small lift is a soft one. The game plays nothing above 1,
	 * which the default limit of 0.6 reaches, so what is past it only carries further.
	 */
	public static float loudness(float held) {
		return Math.min(1.2f, 0.2f + 1.35f * held);
	}

	/**
	 * The speed the blow-off is played at for the boost that goes with it: a little charge gets out quickly and high, a lot of
	 * it takes longer and sounds bigger, its flutter slower and deeper.
	 */
	public static float pitch(float held) {
		return Math.max(0.84f, Math.min(1.12f, 1.22f - 0.35f * held));
	}

	/** How loud the wastegate's chuff is. */
	public static float chuffLoudness(float boost) {
		return Math.min(0.9f, 0.3f + boost * 0.5f);
	}

	private static boolean due(long now, long last, int interval, double density) {
		return now - last >= Math.max(1, Math.round(interval / density));
	}
}
