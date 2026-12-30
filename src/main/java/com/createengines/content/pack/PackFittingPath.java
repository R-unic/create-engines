package com.createengines.content.pack;

import java.util.ArrayList;
import java.util.List;

import org.jetbrains.annotations.Nullable;

/**
 * The way a packed engine's fitting goes from a face of its casing to the engine inside, which at its size does not reach the
 * face or stands to one side of it: straight in from the middle of the face, then across. Points and boxes are in blocks,
 * counted from the casing's lowest corner; a box is {@code {minX, minY, minZ, maxX, maxY, maxZ}}.
 * <p>
 * No Minecraft imports: the arithmetic is held by unit tests.
 */
public final class PackFittingPath {

	/** The least a fitting runs in from its face before it turns: past its flange. */
	static final double REACH = 4 / 16d;
	/** A run shorter than this is not drawn. */
	static final double SHORTEST = 1 / 32d;
	/** How far inside the engine's surface a fitting ends, so that it is seen to go in. */
	private static final double INSET = 1 / 16d;

	private PackFittingPath() {
	}

	/** One straight run along {@code axis} (0 x, 1 y, 2 z) from one point to another; {@code into} for the first, from the face. */
	public record Run(double[] from, double[] to, int axis, boolean into) {

		public double length() {
			return Math.abs(to[axis] - from[axis]);
		}
	}

	/**
	 * The point of the engine nearest the middle of a face, counting the way in and the way across together; null when the
	 * engine has no boxes.
	 */
	public static double @Nullable [] nearest(List<double[]> engine, double[] face) {
		double[] best = null;
		double bestCost = Double.MAX_VALUE;
		for (double[] box : engine) {
			double[] point = new double[3];
			double cost = 0;
			for (int axis = 0; axis < 3; axis++) {
				double inset = Math.min(INSET, (box[axis + 3] - box[axis]) / 2);
				point[axis] = Math.max(box[axis] + inset, Math.min(face[axis], box[axis + 3] - inset));
				cost += Math.abs(point[axis] - face[axis]);
			}
			if (cost < bestCost) {
				bestCost = cost;
				best = point;
			}
		}
		return best;
	}

	/**
	 * The runs from the middle of a face to {@code target}.
	 *
	 * @param face   the middle of the face
	 * @param axis   the axis the face looks along
	 * @param inward +1 or -1: the way into the casing along it
	 */
	public static List<Run> route(double[] face, int axis, int inward, double[] target) {
		double depth = Math.max(REACH, (target[axis] - face[axis]) * inward);
		double[] at = face.clone();
		double[] turn = face.clone();
		turn[axis] = face[axis] + inward * depth;
		List<Run> runs = new ArrayList<>(3);
		runs.add(new Run(at, turn, axis, true));
		for (int across = 0; across < 3; across++) {
			if (across == axis || Math.abs(target[across] - turn[across]) < SHORTEST)
				continue;
			double[] next = turn.clone();
			next[across] = target[across];
			runs.add(new Run(turn, next, across, false));
			turn = next;
		}
		return runs;
	}
}
