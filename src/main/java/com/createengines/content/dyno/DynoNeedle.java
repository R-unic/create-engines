package com.createengines.content.dyno;

/**
 * How a dynamometer's needle stands: it reads the power on the rollers against the most the engine can make, so it climbs
 * through a pull and is at the top of the dial at the speed of peak power. It is on a spring, so it swings past a new
 * figure and settles, and it trembles a little while the rollers turn. Stepped once a tick on the client.
 */
public final class DynoNeedle {

	/** The needle's sweep either side of straight up, degrees. */
	public static final float SWEEP = 70;
	private static final float SPRING = 0.12f;
	/** Share of its speed the needle keeps from one tick to the next. */
	private static final float KEPT = 0.62f;
	private static final float TREMBLE = 0.012f;

	private float value;
	private float previous;
	private float velocity;
	private int ticks;

	/**
	 * What the needle should read, 0 with the engine still and 1 at peak power.
	 *
	 * @param rpm     the speeds the curve was measured at, rising
	 * @param torque  torque at each of them
	 * @param current the engine's speed now
	 * @param rated   torque the engine is rated at for that speed, or 0 to read it off the curve
	 */
	public static float reading(float[] rpm, float[] torque, float current, float rated) {
		int points = Math.min(rpm.length, torque.length);
		float speed = Math.abs(current);
		float peak = 0;
		for (int i = 0; i < points; i++)
			peak = Math.max(peak, torque[i] * rpm[i]);
		if (peak <= 0 || speed <= 0)
			return 0;
		float now = rated > 0 ? rated : along(rpm, torque, points, speed);
		return Math.max(0, Math.min(1, now * speed / peak));
	}

	/** The curve's torque at {@code speed}, held level past either end. */
	private static float along(float[] rpm, float[] torque, int points, float speed) {
		if (speed <= rpm[0])
			return torque[0];
		for (int i = 1; i < points; i++)
			if (speed <= rpm[i])
				return torque[i - 1] + (torque[i] - torque[i - 1]) * (speed - rpm[i - 1]) / Math.max(1e-3f, rpm[i] - rpm[i - 1]);
		return torque[points - 1];
	}

	public void tick(float target) {
		previous = value;
		velocity = velocity * KEPT + (target - value) * SPRING;
		value += velocity;
		if (target > 0)
			value += (ticks++ % 2 == 0 ? TREMBLE : -TREMBLE) * Math.min(1, target * 4);
		// The stop pins at either end of the dial
		if (value < 0 || value > 1) {
			value = Math.max(0, Math.min(1, value));
			velocity = 0;
		}
		if (target <= 0 && value < 0.002f && Math.abs(velocity) < 0.002f) {
			value = 0;
			velocity = 0;
		}
	}

	/** Where it stands, 0 to 1. */
	public float value(float partialTicks) {
		return previous + (value - previous) * partialTicks;
	}

	/** Its angle from straight up, degrees: negative at rest, positive at the top of the dial. */
	public float angle(float partialTicks) {
		return -SWEEP + 2 * SWEEP * value(partialTicks);
	}
}
