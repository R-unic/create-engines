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
	/** Where the pin at the foot of a pushrod is at rest: its height, and the rod's own distance out. */
	public static final double EYE_Y = 10;
	public static final double ROD_Z = 17.125;
	/** The distance between the pins of the link from the roller up to the pushrod, as its model is drawn. */
	public static final double LINK_PX = 3.5;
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

	/** How far apart the roller's pin and the pushrod's are at {@code lift}, in pixels. */
	public static double linkLength(double lift) {
		return Math.hypot(ROD_Z - rollerZ(lift), eyeAbove(lift));
	}

	/**
	 * The turn about the frame's X axis, in degrees, that stands the link from the roller's pin to the pushrod's: none when
	 * it runs straight along the bore, negative as it leans in towards the block.
	 */
	public static float linkAngle(double lift) {
		return (float) Math.toDegrees(Math.atan2(ROD_Z - rollerZ(lift), eyeAbove(lift)));
	}

	/** How far the pin at the pushrod's foot is above the roller's. */
	private static double eyeAbove(double lift) {
		return EYE_Y + clamp(lift) * LIFT_PX - CAM_Y;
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
