package com.createengines.content.pack;

import java.util.List;

/**
 * Which box of a design a line of sight is on. A pack's outline is its design's boxes snapped out to whole pixels
 * ({@link PackOutline}), which at a ninth is over half a block of the design: too coarse to say which part is meant, so that
 * is read from the boxes themselves. A box is {@code {minX, minY, minZ, maxX, maxY, maxZ}} in blocks.
 * <p>
 * No Minecraft imports: the arithmetic is held by unit tests.
 */
public final class PackSight {

	/** Less than any part is thick, and more than the rounding in a point taken from the world. */
	private static final double EPSILON = 1e-7;

	private PackSight() {
	}

	/**
	 * The place in {@code boxes} of the box met first going from {@code from} along {@code toward}. A line that meets none has
	 * only clipped the outline's rounding, and gets the box nearest {@code from}, if that is no further off than {@code slack}
	 * on any axis; -1 beyond that.
	 */
	public static int first(List<double[]> boxes, double[] from, double[] toward, double slack) {
		int found = -1;
		double best = Double.POSITIVE_INFINITY;
		for (int i = 0; i < boxes.size(); i++) {
			double at = entry(boxes.get(i), from, toward);
			if (at < best) {
				best = at;
				found = i;
			}
		}
		if (found >= 0)
			return found;
		best = slack + EPSILON;
		for (int i = 0; i < boxes.size(); i++) {
			double off = gap(boxes.get(i), from);
			if (off < best) {
				best = off;
				found = i;
			}
		}
		return found;
	}

	/** How far along the line, from {@code from} on, it goes into the box; infinity if it never does. */
	private static double entry(double[] box, double[] from, double[] toward) {
		double in = 0;
		double out = Double.POSITIVE_INFINITY;
		for (int axis = 0; axis < 3; axis++) {
			double low = box[axis] - from[axis];
			double high = box[axis + 3] - from[axis];
			if (toward[axis] == 0) {
				if (low > 0 || high < 0)
					return Double.POSITIVE_INFINITY;
				continue;
			}
			double one = low / toward[axis];
			double other = high / toward[axis];
			in = Math.max(in, Math.min(one, other));
			out = Math.min(out, Math.max(one, other));
		}
		// A box only left, or only touched, is not one gone into
		return out - in > EPSILON ? in : Double.POSITIVE_INFINITY;
	}

	/** How far {@code from} stands off the box, along whichever axis that is most. */
	private static double gap(double[] box, double[] from) {
		double off = 0;
		for (int axis = 0; axis < 3; axis++)
			off = Math.max(off, Math.max(box[axis] - from[axis], from[axis] - box[axis + 3]));
		return off;
	}
}
