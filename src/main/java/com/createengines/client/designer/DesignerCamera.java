package com.createengines.client.designer;

import net.minecraft.core.Direction;

/**
 * The designer editor's camera: it circles a point of the designer, looking straight along its line of sight (no perspective), and
 * turns a point of the screen into the ray through the design under it. Positions are in cells, screen places in pixels. Plain
 * arithmetic, so it can be tested without the game.
 */
public final class DesignerCamera {

	/** Steepest the camera looks down or up, degrees: straight down leaves nothing to tell the ways apart by. */
	public static final double MAX_PITCH = 85;
	public static final double MIN_SCALE = 6;
	public static final double MAX_SCALE = 64;
	/** Closest {@link #frame} goes on its own: a single block is not blown up to fill the view. */
	public static final double FRAME_SCALE = 22;

	/** How far a ray starts in front of the middle and ends behind it, cells: more than the designer across. */
	private static final double REACH = 64;
	/** Share of the view {@link #frame} fills. */
	private static final double FILL = 0.86;

	private final double startX, startY, startZ;
	private double centreX, centreY, centreZ;
	private double yaw = 35;
	private double pitch = 30;
	private double scale = 12;

	public DesignerCamera(double centreX, double centreY, double centreZ) {
		startX = this.centreX = centreX;
		startY = this.centreY = centreY;
		startZ = this.centreZ = centreZ;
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

	/** The way across the floor nearest to rightward in the view. */
	public Direction rightward() {
		return switch (Math.floorMod((int) Math.round(yaw / 90), 4)) {
			case 0 -> Direction.EAST;
			case 1 -> Direction.SOUTH;
			case 2 -> Direction.WEST;
			default -> Direction.NORTH;
		};
	}

	public void turn(double aboutY, double down) {
		yaw = (yaw + aboutY) % 360;
		pitch = Math.max(-MAX_PITCH, Math.min(MAX_PITCH, pitch + down));
	}

	/** On to the next of the four corners, from wherever the camera has been turned to. */
	public void nextCorner() {
		yaw = (Math.floor((yaw - 35) / 90 + 1e-6) + 1) * 90 + 35;
		yaw %= 360;
	}

	public void zoom(double notches) {
		scale = Math.max(MIN_SCALE, Math.min(MAX_SCALE, scale * Math.pow(1.2, notches)));
	}

	/** Draws everything larger or smaller by {@code factor}, for a view that has changed size. */
	public void resize(double factor) {
		if (Double.isFinite(factor) && factor > 0)
			scale = Math.max(MIN_SCALE, Math.min(MAX_SCALE, scale * factor));
	}

	/** Zooms with the point under a place of the view held still, so the wheel goes to what the mouse is on. */
	public void zoom(double notches, double across, double down) {
		double[] before = at(across, down, 0);
		zoom(notches);
		double[] after = at(across, down, 0);
		look(centreX + before[0] - after[0], centreY + before[1] - after[1], centreZ + before[2] - after[2]);
	}

	/** Slides the design by so many pixels, as if held by the mouse. */
	public void pan(double across, double down) {
		double[] from = at(across, down, 0), to = at(0, 0, 0);
		look(centreX - from[0] + to[0], centreY - from[1] + to[1], centreZ - from[2] + to[2]);
	}

	/** Looks at a point, held near the middle of the designer so that the build cannot be lost off the edge. */
	private void look(double x, double y, double z) {
		centreX = kept(x, startX);
		centreY = kept(y, startY);
		centreZ = kept(z, startZ);
	}

	private static double kept(double wanted, double start) {
		return Math.max(start - 10, Math.min(start + 10, wanted));
	}

	/** Puts the box between two corners in the middle of a view of this size, as large as fits. The angle is kept. */
	public void frame(double[] low, double[] high, double width, double height) {
		look((low[0] + high[0]) / 2, (low[1] + high[1]) / 2, (low[2] + high[2]) / 2);
		double across = 0, down = 0;
		for (int corner = 0; corner < 8; corner++) {
			double[] seen = project((corner & 1) == 0 ? low[0] : high[0], (corner & 2) == 0 ? low[1] : high[1],
				(corner & 4) == 0 ? low[2] : high[2]);
			across = Math.max(across, Math.abs(seen[0]) / scale);
			down = Math.max(down, Math.abs(seen[1]) / scale);
		}
		double fits = Math.min(width / 2 / Math.max(across, 1e-6), height / 2 / Math.max(down, 1e-6)) * FILL;
		scale = Math.max(MIN_SCALE, Math.min(FRAME_SCALE, fits));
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

	/**
	 * Where the ray through a place of the view crosses the plane {@code axis} (0 x, 1 y, 2 z) {@code = at}, or null when it runs
	 * along it.
	 */
	public double[] onPlane(double across, double down, int axis, double at) {
		double[] near = near(across, down), far = far(across, down);
		double run = far[axis] - near[axis];
		if (Math.abs(run) < 1e-6)
			return null;
		double along = (at - near[axis]) / run;
		if (along < 0 || along > 1)
			return null;
		double[] point = new double[3];
		for (int i = 0; i < 3; i++)
			point[i] = i == axis ? at : near[i] + (far[i] - near[i]) * along;
		return point;
	}

	/**
	 * The straight row a drag of the mouse draws: the axis that, seen on the screen, runs closest to the way the mouse has
	 * gone, and how many cells of it the drag covers. An axis seen nearly end on is never chosen.
	 *
	 * @return steps along x, y and z, all but one of them 0
	 */
	public int[] along(double across, double down) {
		double[] middle = project(centreX, centreY, centreZ);
		int best = -1;
		double nearest = Double.MAX_VALUE, far = 0;
		for (int axis = 0; axis < 3; axis++) {
			double[] on = project(centreX + (axis == 0 ? 1 : 0), centreY + (axis == 1 ? 1 : 0), centreZ + (axis == 2 ? 1 : 0));
			double x = on[0] - middle[0], y = on[1] - middle[1];
			double length = x * x + y * y;
			if (length < scale * scale / 16)
				continue;
			double cells = (across * x + down * y) / length;
			double off = Math.hypot(across - cells * x, down - cells * y);
			if (off < nearest) {
				nearest = off;
				best = axis;
				far = cells;
			}
		}
		int[] steps = new int[3];
		if (best >= 0)
			steps[best] = (int) Math.round(far);
		return steps;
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
