package com.createengines.content.governor;

/**
 * How a governor's moving parts stand, stepped once a client tick: the spindle's turn, how far the flyweights have swung
 * out, and where a Variable Governor's hand throttle is. Pure, so it is unit tested.
 * <p>
 * The weights are read against the speed being held, as a real governor's spring sets them: partly out on its speed,
 * further out above it, drooping when a load drags the engine under it.
 */
public final class GovernorMotion {

	/** The most the spindle turns in a tick, degrees: past about a quarter turn a tick, two weights seem to run backwards. */
	public static final float MOST_SPIN = 48;
	/** The engine speed at which the spindle turns at half of {@link #MOST_SPIN}. */
	private static final float HALF_SPIN_RPM = 120;
	/** How far out the weights ride on the held speed, 0 to 1. */
	public static final float ON_SPEED = 0.7f;
	/** The arm's angle from hanging straight down, degrees, at rest and flung right out. */
	public static final float REST_ANGLE = 45;
	public static final float OUT_ANGLE = 80;
	/** How far up the spindle the sleeve rides with the weights right out, pixels. */
	public static final float SLEEVE_RISE = 1.6f;
	/** Where the east weight's arm hangs from, pixels: the model generator's GOVERNOR_PIVOT. */
	public static final float PIVOT_X = 8.8f, PIVOT_Y = 14.5f;
	/** The hand throttle's angle either side of upright, degrees: toward the low end with no signal. */
	public static final float LEVER_THROW = 35;

	private static final float SPIN_UP = 0.12f;
	private static final float SPIN_DOWN = 0.04f;
	private static final float SWING = 0.15f;
	/** The share of its way left that the lever covers in a tick: nearly there in three, a hand's quick push. */
	private static final float LEVER_EASE = 0.6f;
	/** Under this many degrees a tick a spindle with nothing driving it has stopped. */
	private static final float STILL = 0.5f;

	private float angle;
	private float speed;
	private float lift, lastLift;
	private float lever, lastLever;

	/**
	 * One tick. {@code rpm} is what the engine last read at (0 off one), {@code held} the speed being held, and
	 * {@code command} the redstone strength a Variable Governor's lever follows.
	 */
	public void tick(float rpm, float held, int command) {
		boolean turning = Float.isFinite(rpm) && rpm >= 1;
		float wanted = turning ? MOST_SPIN * rpm / (rpm + HALF_SPIN_RPM) : 0;
		speed += (wanted - speed) * (wanted > speed ? SPIN_UP : SPIN_DOWN);
		if (!turning && speed < STILL)
			speed = 0;
		angle = (angle + speed) % 360;

		lastLift = lift;
		float out = turning && held > 0 ? Math.min(1, ON_SPEED * rpm / held) : 0;
		lift += (out - lift) * SWING;

		lastLever = lever;
		float throttle = Math.max(0, Math.min(15, command)) / 15f;
		lever += (throttle - lever) * LEVER_EASE;
	}

	/** How fast the spindle is turning, degrees a tick. */
	public float speed() {
		return speed;
	}

	/** The spindle's turn, degrees, {@code partial} of the way through the current tick. */
	public float angle(float partial) {
		return angle - speed * (1 - partial);
	}

	/** How far out the weights are, 0 (at rest) to 1. */
	public float lift(float partial) {
		return lastLift + (lift - lastLift) * partial;
	}

	/** The arm's angle from hanging straight down, degrees. */
	public float armAngle(float partial) {
		return REST_ANGLE + (OUT_ANGLE - REST_ANGLE) * lift(partial);
	}

	/** The hand throttle's tilt, degrees about +z: positive leans it toward the low end. */
	public float leverAngle(float partial) {
		float at = lastLever + (lever - lastLever) * partial;
		return LEVER_THROW * (1 - 2 * at);
	}
}
