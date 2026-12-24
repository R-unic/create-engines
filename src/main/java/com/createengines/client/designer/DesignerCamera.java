package com.createengines.client.designer;

/**
 * The designer editor's camera: it circles the middle of the designer, looking straight along its line of sight (no perspective), and
 * turns a point of the screen into the ray through the design under it. Positions are in cells, screen places in pixels. Plain
 * arithmetic, so it can be tested without the game.
 */
public final class DesignerCamera {

	/** Steepest the camera looks down or up, degrees: straight down leaves nothing to tell the ways apart by. */
	public static final double MAX_PITCH = 85;
	public static final double MIN_SCALE = 6;
	public static final double MAX_SCALE = 64;

	/** How far a ray starts in front of the middle and ends behind it, cells: more than the designer across. */
	private static final double REACH = 64;

	private final double centreX, centreY, centreZ;
	private double yaw = 35;
	private double pitch = 30;
	private double scale = 16;

	public DesignerCamera(double centreX, double centreY, double centreZ) {
		this.centreX = centreX;
		this.centreY = centreY;
		this.centreZ = centreZ;
	}

	/** Degrees the design is turned about the upright axis. */
	public double yaw() {
		return yaw;
	}

	/** Degrees the camera looks down on it. */
	public double pitch() {
		return pitch;
	}

	/** Pixels to a cell. */
	public double scale() {
		return scale;
	}

	public double centreX() {
		return centreX;
	}

	public double centreY() {
		return centreY;
	}

	public double centreZ() {
		return centreZ;
	}

	public void turn(double aboutY, double down) {
		yaw = (yaw + aboutY) % 360;
		pitch = Math.max(-MAX_PITCH, Math.min(MAX_PITCH, pitch + down));
	}

	public void zoom(double notches) {
		scale = Math.max(MIN_SCALE, Math.min(MAX_SCALE, scale * Math.pow(1.2, notches)));
	}

	/**
	 * The point of the design a place of the view falls on, {@code across} pixels right and {@code down} pixels below the view's
	 * middle, at {@code depth} cells towards the viewer.
	 */
	public double[] at(double across, double down, double depth) {
		double x = across / scale, y = -down / scale, z = depth;
		// Undo the tilt (about x), then the turn (about y)
		double tilt = Math.toRadians(pitch);
		double uprightY = y * Math.cos(tilt) + z * Math.sin(tilt);
		double uprightZ = -y * Math.sin(tilt) + z * Math.cos(tilt);
		double turn = Math.toRadians(yaw);
		return new double[] {centreX + x * Math.cos(turn) - uprightZ * Math.sin(turn), centreY + uprightY,
			centreZ + x * Math.sin(turn) + uprightZ * Math.cos(turn)};
	}

	/** Where a point of the design falls in the view: pixels right of and below its middle, and cells towards the viewer. */
	public double[] project(double x, double y, double z) {
		double dx = x - centreX, dy = y - centreY, dz = z - centreZ;
		double turn = Math.toRadians(yaw);
		double turnedX = dx * Math.cos(turn) + dz * Math.sin(turn);
		double turnedZ = -dx * Math.sin(turn) + dz * Math.cos(turn);
		double tilt = Math.toRadians(pitch);
		double tiltedY = dy * Math.cos(tilt) - turnedZ * Math.sin(tilt);
		double tiltedZ = dy * Math.sin(tilt) + turnedZ * Math.cos(tilt);
		return new double[] {turnedX * scale, -tiltedY * scale, tiltedZ};
	}

	/** The near end of the ray through a place of the view. */
	public double[] near(double across, double down) {
		return at(across, down, REACH);
	}

	/** And its far end. */
	public double[] far(double across, double down) {
		return at(across, down, -REACH);
	}

	/** The way the camera looks into the design, as a player's yaw: 0 south, 90 west. */
	public float lookYaw() {
		double[] near = near(0, 0), far = far(0, 0);
		return (float) Math.toDegrees(Math.atan2(-(far[0] - near[0]), far[2] - near[2]));
	}

	/** And its pitch: positive looking down. */
	public float lookPitch() {
		return (float) pitch;
	}
}
