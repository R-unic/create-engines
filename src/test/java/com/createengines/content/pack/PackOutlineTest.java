package com.createengines.content.pack;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

/** A pack's outline: the design's boxes at its size, cut into cells (docs/ROADMAP-3.0.md, benchtop designer, stage 1). */
class PackOutlineTest {

	private static final int[] CORNER = new int[3];

	@Test
	void aBoxShrinksWithTheDesign() {
		List<double[]> boxes = PackOutline.cell(List.<double[]>of(new double[] {0, 0, 0, 1, 1, 1}), CORNER, 2, new int[] {0, 0, 0});
		assertEquals(1, boxes.size());
		assertArrayEquals(new double[] {0, 0, 0, 0.5, 0.5, 0.5}, boxes.get(0), 1e-9);
	}

	@Test
	void aBoxAcrossTwoCellsIsCutBetweenThem() {
		List<double[]> design = List.<double[]>of(new double[] {1, 0, 0, 3, 1, 1});
		assertArrayEquals(new double[] {0.5, 0, 0, 1, 0.5, 0.5}, PackOutline.cell(design, CORNER, 2, new int[] {0, 0, 0})
			.get(0), 1e-9);
		assertArrayEquals(new double[] {0, 0, 0, 0.5, 0.5, 0.5}, PackOutline.cell(design, CORNER, 2, new int[] {1, 0, 0})
			.get(0), 1e-9);
		assertEquals(0, PackOutline.cell(design, CORNER, 2, new int[] {2, 0, 0})
			.size());
	}

	@Test
	void sliversAreSnappedOutToPixels() {
		// A third of a pixel at an eighth of the size
		double[] box = PackOutline.cell(List.<double[]>of(new double[] {0.1, 0.1, 0.1, 0.25, 0.25, 0.25}), CORNER, 8, new int[] {0, 0, 0})
			.get(0);
		assertArrayEquals(new double[] {0, 0, 0, 0.0625, 0.0625, 0.0625}, box, 1e-9);
	}

	@Test
	void aBoxInsideAnotherIsDropped() {
		List<double[]> design = List.of(new double[] {0.5, 0.5, 0.5, 1, 1, 1}, new double[] {0, 0, 0, 2, 2, 2},
			new double[] {1, 1, 1, 1.5, 1.5, 1.5});
		assertEquals(1, PackOutline.cell(design, CORNER, 2, new int[] {0, 0, 0})
			.size());
	}
}
