package com.createengines.content.pack;

import java.util.ArrayList;
import java.util.List;

/**
 * The outline and collision of a packed engine (benchtop designer, docs/ROADMAP-3.0.md): the design's own shapes at its size,
 * cut into the cells of the casing. A box is {@code {minX, minY, minZ, maxX, maxY, maxZ}} in blocks.
 * <p>
 * No Minecraft imports: the arithmetic is held by unit tests.
 */
public final class PackOutline {

	/** A cell's boxes are snapped outwards to this many to a block, so a small design does not make a shape of slivers. */
	private static final double GRID = 16;

	private PackOutline() {
	}

	/**
	 * The boxes of one cell of the casing, counted from the cell's own corner.
	 *
	 * @param design  the design's boxes, counted from the design's lowest corner, in full-size blocks
	 * @param inset   how far in from the casing's lowest corner the design's stands, {@code {x, y, z}} in full-size blocks
	 * @param divisor the pack size's divisor
	 * @param cell    the cell's place in the casing, {@code {x, y, z}}
	 */
	public static List<double[]> cell(List<double[]> design, int[] inset, int divisor, int[] cell) {
		List<double[]> boxes = new ArrayList<>();
		next: for (double[] full : design) {
			double[] box = new double[6];
			for (int axis = 0; axis < 3; axis++) {
				double low = Math.max(0, (full[axis] + inset[axis]) / divisor - cell[axis]);
				double high = Math.min(1, (full[axis + 3] + inset[axis]) / divisor - cell[axis]);
				if (high <= low)
					continue next;
				box[axis] = Math.floor(low * GRID + 1e-6) / GRID;
				box[axis + 3] = Math.ceil(high * GRID - 1e-6) / GRID;
			}
			for (double[] other : boxes)
				if (holds(other, box))
					continue next;
			boxes.removeIf(other -> holds(box, other));
			boxes.add(box);
		}
		return boxes;
	}

	private static boolean holds(double[] outer, double[] inner) {
		for (int axis = 0; axis < 3; axis++)
			if (inner[axis] < outer[axis] || inner[axis + 3] > outer[axis + 3])
				return false;
		return true;
	}
}
