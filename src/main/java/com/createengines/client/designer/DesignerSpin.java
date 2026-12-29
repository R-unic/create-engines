package com.createengines.client.designer;

/**
 * How far the engine in the designer's view has turned, and what speed to give each part so that it is drawn there. Create poses a
 * turning part at clock time times speed, so a part told a new speed jumps to another angle: an engine on test changes speed every
 * other tick, and would twitch without end. Instead one angle is added up from the speed, and each part is given the speed, within
 * a small fraction of a turn a minute of the true one, whose product with the clock is that angle. Plain arithmetic, so it can be
 * tested without the game.
 */
public final class DesignerSpin {

	/** Degrees the added angle is wrapped at: whole turns for any part geared to the crank by halves, thirds or their like. */
	static final double WRAP = 360.0 * 6 * 64;
	/** Longest gap between frames that is still turned through, ticks. */
	private static final double MAX_GAP = 20;
	/** Degrees a tick to a turn a minute, as Create turns its shafts. */
	private static final double PER_TICK = 0.3;

	private double angle;
	private double last = Double.NaN;

	/** Turns the crank on to {@code time}, ticks of the clock, at {@code rpm}; returns the degrees it stands at, not under 0. */
	public double turn(float time, float rpm) {
		if (!Float.isFinite(time) || !Float.isFinite(rpm)) {
			last = Double.NaN;
			return angle;
		}
		if (!Double.isNaN(last)) {
			double gap = Math.max(0, Math.min(MAX_GAP, time - last));
			angle = (angle + gap * rpm * PER_TICK) % WRAP;
			if (angle < 0)
				angle += WRAP;
		}
		last = time;
		return angle;
	}

	/** Stands the engine as it is built: nothing has turned. */
	public void rest() {
		angle = 0;
		last = Double.NaN;
	}

	/**
	 * The speed to give a part that stands at {@code degrees} and turns at {@code rpm}: the nearest to {@code rpm} whose turning
	 * since the clock's start comes to that angle, whole turns aside.
	 */
	public static float speed(double degrees, float rpm, float time) {
		double per = time * PER_TICK;
		if (!Double.isFinite(degrees) || !Float.isFinite(rpm) || !Float.isFinite(time))
			return 0;
		if (per < 1)
			return rpm;
		double off = (degrees - per * rpm) % 360;
		if (off >= 180)
			off -= 360;
		else if (off < -180)
			off += 360;
		return (float) (rpm + off / per);
	}

	/**
	 * For a part whose picture does not come round every turn, a belt's run of texture: the speed whose turning since the clock's
	 * start is exactly {@code degrees}, however far from the true one.
	 */
	public static float exactSpeed(double degrees, float time) {
		double per = time * PER_TICK;
		return !Double.isFinite(degrees) || !(per >= 1) ? 0 : (float) (degrees / per);
	}
}
