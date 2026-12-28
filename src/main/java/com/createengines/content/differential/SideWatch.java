package com.createengines.content.differential;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;

import net.minecraft.core.Direction.AxisDirection;

/**
 * A summing differential's inputs between its looks at them: whether one has slowed, gone or been overloaded since the last,
 * so that the output is not left giving what that input no longer makes.
 */
final class SideWatch {

	/** The least drop in an input's speed worth a look of its own, as a share of what it was. */
	private static final float SLOWED = 0.04f;

	private final SummingDifferentialBlockEntity diff;
	private float speedA;
	private float speedB;
	private boolean overA;
	private boolean overB;

	SideWatch(SummingDifferentialBlockEntity diff) {
		this.diff = diff;
	}

	/** Remembers the inputs as they are now. */
	void note() {
		KineticBlockEntity a = diff.input(AxisDirection.NEGATIVE);
		KineticBlockEntity b = diff.input(AxisDirection.POSITIVE);
		speedA = speed(a);
		speedB = speed(b);
		overA = overloaded(a);
		overB = overloaded(b);
	}

	/** Whether an input makes less than when it was last {@link #note}d. One that was overloaded then does not count again. */
	boolean weakened() {
		return weakened(diff.input(AxisDirection.NEGATIVE), speedA, overA)
			|| weakened(diff.input(AxisDirection.POSITIVE), speedB, overB);
	}

	private static boolean weakened(KineticBlockEntity input, float speed, boolean over) {
		return speed(input) < speed * (1 - SLOWED) || !over && overloaded(input);
	}

	private static float speed(KineticBlockEntity input) {
		return input == null ? 0 : Math.abs(input.getTheoreticalSpeed());
	}

	private static boolean overloaded(KineticBlockEntity input) {
		return input != null && input.isOverStressed();
	}
}
