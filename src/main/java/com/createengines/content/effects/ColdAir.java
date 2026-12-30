package com.createengines.content.effects;

/**
 * How cold the air round an exhaust is for its looks: the water in the gas condenses into a white plume in a cold biome or
 * high up. Looks only; what the air does to the engine's power is the simulation's business.
 */
public final class ColdAir {

	/** A biome's temperature below which breath starts to show. */
	private static final float SHOWS_BELOW = 0.35f;
	/** How far below that the plume is as thick as it gets. */
	private static final float THICKEST = 0.5f;
	/** The height above which the air cools, and by how much of a biome's temperature a block. */
	private static final double COOLS_FROM = 128;
	private static final float PER_BLOCK = 0.004f;

	private ColdAir() {
	}

	/**
	 * @param temperature the biome's, as the game counts it: 0 a snowy plain, 0.8 a plain
	 * @param height      y
	 * @return 0 for air too warm to show anything, up to 1
	 */
	public static float chill(float temperature, double height) {
		float here = temperature - (float) Math.max(0, height - COOLS_FROM) * PER_BLOCK;
		return Math.max(0, Math.min(1, (SHOWS_BELOW - here) / THICKEST));
	}
}
