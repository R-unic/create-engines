package com.createengines.content.effects;

/**
 * How hard an exhaust blows on what is in front of it. Idling it stirs nothing; revved, loaded or boosted it reaches a few
 * blocks and throws up what is loose there.
 */
public final class GroundWash {

	/** Weaker than this, nothing is stirred. */
	private static final float STILL = 0.12f;
	private static final float SHORTEST = 1;
	private static final float FURTHEST = 3.5f;

	private GroundWash() {
	}

	/**
	 * The strength of the blast, 0 to 1; 0 is too weak to stir anything.
	 *
	 * @param rev   the engine's speed against flat out
	 * @param load  the share of its torque being asked of it
	 * @param boost pressure above the air's, in atmospheres
	 */
	public static float strength(float rev, float load, float boost) {
		float speed = Math.min(1, Math.abs(rev));
		float blast = speed * (0.55f + 0.45f * Math.max(0, Math.min(1, load))) + 0.4f * speed * Math.max(0, Math.min(1.5f, boost));
		return blast < STILL ? 0 : Math.min(1, blast);
	}

	/** How far from the outlet's mouth a blast of this strength still stirs, blocks. */
	public static float reach(float strength) {
		return strength <= 0 ? 0 : SHORTEST + (FURTHEST - SHORTEST) * strength;
	}

	/** How much of the strength is left at {@code distance} from the mouth, 0 to 1. */
	public static float at(float strength, float distance) {
		float reach = reach(strength);
		return reach <= 0 || distance > reach ? 0 : strength * (1 - 0.6f * distance / reach);
	}
}
