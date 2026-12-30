package com.createengines.content;

/**
 * Where a drawn cam lobe's nose points, so that it is against its follower while the simulation has that follower
 * lifted. Free of the game so it can be tested.
 */
public final class CamPhase {

	private CamPhase() {
	}

	/**
	 * The angle, in degrees, to turn a lobe to about its cam's axis. {@code toward} is the angle that points its nose at
	 * the follower, {@code sense} is -1 for a cam turning backwards, {@code base} is the degrees the cam has travelled
	 * past the lobe's set angle, and {@code peak} the point of the 720 degree cycle where the follower's lift is highest:
	 * the cam is there when it has turned {@code (peak - 360) / 2} past the lobe angle.
	 */
	public static float noseAngle(double toward, double sense, double base, double peak) {
		return (float) ((toward + sense * (base - (peak - 360) / 2)) % 360);
	}
}
