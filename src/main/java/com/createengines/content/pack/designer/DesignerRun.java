package com.createengines.content.pack.designer;

import java.util.Arrays;

import org.jetbrains.annotations.Nullable;

import com.createengines.engine.sim.PlateFigures;

import net.minecraft.nbt.CompoundTag;

/**
 * What one size of the design on a designer did when it was run: its dynamometer curve and what heat leaves of it.
 *
 * @param rpm         the engine speeds of the curve
 * @param torque      the torque at each, stress capacity for each RPM
 * @param fuel        fuel burnt at full load at the speed of most power, mB a minute
 * @param held        the share of its torque it keeps when worked flat out until its block stops warming, 0 to 1
 * @param temperature its block's temperature then, in the simulation's units
 */
public record DesignerRun(float[] rpm, float[] torque, float fuel, float held, float temperature) {

	/** A size not yet run, or one whose design would not start. */
	public static final DesignerRun NONE = new DesignerRun(new float[0], new float[0], 0, 1, 0);

	/** Most points of a curve that are read. */
	private static final int MOST_POINTS = 64;

	/** Its peaks, or null when it makes no power. */
	public @Nullable PlateFigures figures() {
		return PlateFigures.of(rpm, torque);
	}

	CompoundTag save() {
		CompoundTag tag = new CompoundTag();
		tag.putIntArray("rpm", bits(rpm));
		tag.putIntArray("torque", bits(torque));
		tag.putFloat("fuel", fuel);
		tag.putFloat("held", held);
		tag.putFloat("temperature", temperature);
		return tag;
	}

	static DesignerRun load(CompoundTag tag) {
		float[] rpm = floats(tag.getIntArray("rpm"));
		float[] torque = floats(tag.getIntArray("torque"));
		if (rpm.length == 0 || rpm.length != torque.length)
			return NONE;
		return new DesignerRun(rpm, torque, tag.getFloat("fuel"), tag.getFloat("held"), tag.getFloat("temperature"));
	}

	private static int[] bits(float[] values) {
		int[] bits = new int[values.length];
		for (int i = 0; i < values.length; i++)
			bits[i] = Float.floatToIntBits(values[i]);
		return bits;
	}

	private static float[] floats(int[] bits) {
		float[] values = new float[Math.min(MOST_POINTS, bits.length)];
		for (int i = 0; i < values.length; i++)
			values[i] = Float.intBitsToFloat(bits[i]);
		return values;
	}

	@Override
	public boolean equals(Object other) {
		return other instanceof DesignerRun run && Arrays.equals(rpm, run.rpm) && Arrays.equals(torque, run.torque) && fuel == run.fuel
			&& held == run.held && temperature == run.temperature;
	}

	@Override
	public int hashCode() {
		return Arrays.hashCode(torque) * 31 + Float.hashCode(held);
	}
}
