package com.createengines.content.sump;

/**
 * How the oil stands behind a sump's windows: how deep, how its surface slops about on a rough engine, and how dark it has
 * gone with use. Heights are in pixels above the block's foot.
 */
public final class SumpOil {

	/** The floor of the pan and the top of its windows. */
	public static final float FLOOR = 4;
	public static final float BRIM = 11;
	/** The least depth a pan with any oil in it shows. */
	private static final float LEAST = 0.3f;
	/** The most one corner of the surface stands off level: a smooth engine's ripple, and a rough one's slop. */
	private static final float RIPPLE = 0.12f;
	private static final float SLOP = 1.4f;
	/** Roughness at which the oil slops as much as it ever does. */
	private static final float ROUGHEST = 0.3f;

	private SumpOil() {
	}

	/** Where the surface lies when still, with the pan {@code share} full; {@link #FLOOR} when it is empty. */
	public static float surface(float share) {
		if (share <= 0)
			return FLOOR;
		return FLOOR + Math.max(LEAST, Math.min(1, share) * (BRIM - FLOOR));
	}

	/**
	 * Where a point {@code pixels} along its own pan lies along the whole line, -1 at the oil's west or north end to 1 at the
	 * other: a line of pans slops as one surface. A pan on its own has its two sides at -1 and 1.
	 *
	 * @param sides  pixels from the block's side to the oil's, at an end of a line
	 * @param index  how many pans of the line lie west or north of this one
	 * @param length how many pans the line has
	 */
	public static float along(float pixels, float sides, int index, int length) {
		return -1 + 2 * (index * 16 + pixels - sides) / (length * 16 - 2 * sides);
	}

	/**
	 * The height of one corner of the surface.
	 *
	 * @param share     how full the pan is, 0 to 1
	 * @param x         -1 to 1: where the corner lies from west to east, see {@link #along}
	 * @param z         -1 to 1: and from north to south
	 * @param time      ticks
	 * @param turning   whether the engine is turning; oil in a still one lies level
	 * @param roughness share of the engine's rating its uneven running takes off
	 */
	public static float corner(float share, float x, float z, float time, boolean turning, float roughness) {
		float level = surface(share);
		if (!turning || share <= 0)
			return level;
		float height = RIPPLE + (SLOP - RIPPLE) * Math.max(0, Math.min(1, roughness / ROUGHEST));
		double wave = x * Math.sin(time * 0.55) * 0.65 + z * Math.cos(time * 0.73) * 0.35;
		return Math.max(FLOOR, Math.min(BRIM, (float) (level + height * wave)));
	}

	/**
	 * What fresh oil's colour is multiplied by at this {@code condition}, 1 new to 0 spent: towards a muddy near black.
	 *
	 * @param channel 0 red, 1 green, 2 blue
	 */
	public static float darkening(float condition, int channel) {
		float spent = 1 - Math.max(0, Math.min(1, condition));
		float most = channel == 0 ? 0.68f : channel == 1 ? 0.76f : 0.78f;
		return 1 - most * spent;
	}
}
