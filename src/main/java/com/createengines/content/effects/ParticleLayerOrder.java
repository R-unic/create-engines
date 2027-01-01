package com.createengines.content.effects;

import java.util.Arrays;
import java.util.Comparator;

/**
 * The mod's own particle layers, in the order they are drawn: gas, then the depth of the gas, then flame, then glow, so a
 * flame is always painted over exhaust smoke. All are drawn after vanilla's layers.
 */
public enum ParticleLayerOrder {

	/** Puffs of smoke, steam and air, drawn where they are and leaving no depth. */
	GAS(false, false),
	/**
	 * The same puffs again, leaving depth and no colour, so clouds (which vanilla draws after particles) cannot paint over
	 * them. Each lies {@link #GAS_DEPTH_PUSH} blocks farther than the puff appears, so a flame at the pipe mouth is not
	 * cut out by a puff nearer the camera. Only the depth is moved: drawn there, a puff near the ground or a wall would
	 * sink into it, and take its light from inside the block.
	 */
	GAS_DEPTH(true, false),
	/** Tongues of exhaust flame. */
	FLAME(true, false),
	/** Blobs added to what is behind them, so crowds of them brighten instead of covering each other. */
	GLOW(false, true);

	/** How far, in blocks along the line of sight, a gas puff's depth lies behind the puff as it appears. */
	public static final double GAS_DEPTH_PUSH = 1.5;

	private final boolean writesDepth;
	private final boolean additive;

	/**
	 * How much a gas puff {@code distance} blocks from the camera is moved along its line of sight to lie
	 * {@link #GAS_DEPTH_PUSH} farther away. It stays where it appears on screen once drawn this much bigger.
	 */
	public static double gasPushScale(double distance) {
		return distance < 1.0e-3 ? 1 : 1 + GAS_DEPTH_PUSH / distance;
	}

	ParticleLayerOrder(boolean writesDepth, boolean additive) {
		this.writesDepth = writesDepth;
		this.additive = additive;
	}

	public boolean writesDepth() {
		return writesDepth;
	}

	/** Whether the layer leaves the picture as it was, and is drawn only for the depth it writes. */
	public boolean depthOnly() {
		return this == GAS_DEPTH;
	}

	public boolean additive() {
		return additive;
	}

	/**
	 * Sorts new layer instances into the order the particle engine will draw them, which for layers that are not
	 * vanilla's is NeoForge's: by identity hash code. The instance for a layer is then the one at its ordinal.
	 */
	public static <T> T[] inDrawOrder(T[] instances) {
		Arrays.sort(instances, Comparator.comparingInt(System::identityHashCode));
		return instances;
	}
}
