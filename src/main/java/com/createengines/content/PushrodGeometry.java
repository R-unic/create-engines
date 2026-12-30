package com.createengines.content;

/**
 * The numbers behind the pushrods drawn beside a cylinder block that a cam works from the side, in pixels (sixteenths of
 * a block) as the models are drawn. Free of the game so they can be tested. The pushrod and rocker models are in the
 * frame of the block: +Y along the bore, +Z towards the cam, centred across the cam.
 */
public final class PushrodGeometry {

	/** How far a pushrod rises at full lift, in pixels. */
	public static final double LIFT_PX = 1.5;
	/** How far from the rocker's pivot the pushrod pushes it, in pixels: the lever the lift works. */
	public static final double CONTACT_PX = 3.1;
	/** Where the intake and the exhaust lobes lie along the cam's axis, in pixels from the block's corner (see the cam model). */
	public static final double INTAKE_AT = 5;
	public static final double EXHAUST_AT = 8;
	/**
	 * The valve stem a rocker works lies towards the cam: its height above the head's lower face, and where its model's
	 * origin rests along the frame's Z, so that its cap ends at the upright finger on the rocker's end.
	 */
	public static final double STEM_AT_Y = 7.5;
	public static final double STEM_BASE_Z = 17;
	/** The finger's inner face, and the rocker's pivot, as the rocker model has them. */
	public static final double FINGER_Z = 19.25;
	public static final double PIVOT_Y = 4;
	public static final double PIVOT_Z = 14;
	/** The cam's shaft beside the block: its height above the cylinder's lower face, and how far out it lies. */
	public static final double CAM_Y = 8;
	public static final double CAM_Z = 24;
	/** How far a cam lobe's back and its nose reach from its shaft (see the cam lobe model). */
	public static final double BASE_RADIUS = 3;
	public static final double NOSE_RADIUS = 5.5;
	/** Half the roller that rides a lobe. */
	public static final double ROLLER_RADIUS = 1;
	/**
	 * The bell crank between a lobe and its pushrod: it turns on a pin its bracket holds out from the block, the roller
	 * hangs on one arm over the lobe and the other reaches back towards the block to carry the rod's foot.
	 */
	public static final double BELL_Y = 12.5;
	public static final double BELL_Z = 19.5;
	public static final double ROLLER_ARM = 4.5;
	/** The arm under the rod: as long as it takes for the roller's stroke to raise the rod by {@link #LIFT_PX}. */
	public static final double ROD_ARM = ROLLER_ARM * LIFT_PX / (NOSE_RADIUS - BASE_RADIUS);
	/** Where a block's middle is, in pixels, which the models are centred on. */
	private static final double MIDDLE = 8;

	private PushrodGeometry() {
	}

	/** How far, in blocks, a pushrod has risen at {@code lift}, 0 to 1. */
	public static float rise(double lift) {
		return (float) (clamp(lift) * LIFT_PX / 16);
	}

	/**
	 * The angle, in degrees, a rocker is tipped about its pivot when the pushrod under it has risen by {@code lift}, 0 to
	 * 1: the arm's outer end goes up, which about the frame's X axis is a negative turn.
	 */
	public static float rockerAngle(double lift) {
		return (float) -Math.toDegrees(Math.asin(clamp(lift) * LIFT_PX / CONTACT_PX));
	}

	/**
	 * How far, in blocks, the finger has pushed the valve stem in at {@code lift}, 0 to 1: how far the point of the finger
	 * level with the stem has swung towards the head as the rocker tips.
	 */
	public static float stemTravel(double lift) {
		double tip = Math.toRadians(-rockerAngle(lift));
		return (float) (((STEM_AT_Y - PIVOT_Y) * Math.sin(tip) + (FINGER_Z - PIVOT_Z) * (1 - Math.cos(tip))) / 16);
	}

	/** Where the middle of the roller is, in pixels out from the cylinder's frame, resting on its lobe at {@code lift}. */
	public static double rollerZ(double lift) {
		return CAM_Z - (BASE_RADIUS + clamp(lift) * (NOSE_RADIUS - BASE_RADIUS)) - ROLLER_RADIUS;
	}

	/**
	 * The angle, in degrees, the bell crank stands from upright at {@code lift}: the one that keeps its roller on the lobe,
	 * the roller's arm leaning away from the block when positive and in towards it when negative.
	 */
	public static double crankAngle(double lift) {
		return Math.toDegrees(Math.asin((rollerZ(lift) - BELL_Z) / ROLLER_ARM));
	}

	/** Where the pin under the rod's foot is at {@code lift}, in pixels along the bore. */
	public static double footY(double lift) {
		return BELL_Y - ROD_ARM * Math.sin(Math.toRadians(crankAngle(lift)));
	}

	/** Where the pin under the rod's foot is at {@code lift}, in pixels out from the cylinder's frame. */
	public static double footZ(double lift) {
		return BELL_Z - ROD_ARM * Math.cos(Math.toRadians(crankAngle(lift)));
	}

	/** How far, in blocks, the rod's foot has moved across from its place at rest, as its arm swings. */
	public static float footShift(double lift) {
		return (float) ((footZ(lift) - footZ(0)) / 16);
	}

	/**
	 * How far, in blocks, to slide a pushrod and its rocker across the block from the middle so they sit over the lobe at
	 * {@code lobeAt} pixels along the cam's axis. {@code alignment} is +1 if the frame's X axis runs along that axis's
	 * positive direction, -1 if against it.
	 */
	public static float across(double lobeAt, int alignment) {
		return (float) (alignment * (lobeAt - MIDDLE) / 16);
	}

	private static double clamp(double lift) {
		return Math.max(0, Math.min(1, lift));
	}
}
