package com.createengines.content.pack;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

/** Which part of a miniature a look is on, whatever its outline rounds out to (docs/ROADMAP-3.0.md, benchtop designer). */
class PackSightTest {

	/** A block, one beside it, and a low one beyond that. */
	private static final List<double[]> BOXES = List.of(new double[] {0, 0, 0, 1, 1, 1}, new double[] {1, 0, 0, 2, 1, 1},
		new double[] {2, 0, 0, 3, 0.25, 1});
	private static final double[] DOWN = {0, -1, 0};
	/** A sixteenth of a world block in the design's blocks, at a ninth. */
	private static final double SLACK = 9 / 16.0;

	@Test
	void aLookThroughTheRoundingReadsThePartBehindIt() {
		assertEquals(0, first(new double[] {0.5, 1.5, 0.5}, DOWN));
		assertEquals(1, first(new double[] {1.01, 1.5, 0.5}, DOWN));
		assertEquals(2, first(new double[] {2.5, 0.75, 0.5}, DOWN));
	}

	@Test
	void aPointOnAFaceBelongsToThePartGoneInto() {
		assertEquals(1, first(new double[] {1, 1, 0.5}, new double[] {1, -1, 0}));
		assertEquals(0, first(new double[] {1, 1, 0.5}, new double[] {-1, -1, 0}));
		// A rounding's width past the face it was struck on
		assertEquals(0, first(new double[] {0.5, 1 - 1e-9, 0.5}, DOWN));
	}

	@Test
	void theNearestPartOnTheWayWins() {
		assertEquals(0, first(new double[] {-1, 0.5, 0.5}, new double[] {1, 0, 0}));
		assertEquals(1, first(new double[] {4, 0.5, 0.5}, new double[] {-1, 0, 0}));
	}

	@Test
	void aPartIsNotReadFromBehindTheLook() {
		assertEquals(1, first(new double[] {1.5, 1, 0.5}, new double[] {1, 0, 0}));
	}

	@Test
	void aLookThatOnlyClipsTheRoundingGetsTheNearestPart() {
		// Along the top of the row, a little over it: nearest the low block's neighbour, then the low block itself
		assertEquals(1, first(new double[] {1.8, 1.3, 0.5}, new double[] {0, 0, 1}));
		assertEquals(2, first(new double[] {2.6, 0.5, 0.5}, new double[] {0, 0, 1}));
	}

	@Test
	void aLookFurtherOffThanTheRoundingIsOnNothing() {
		assertEquals(-1, first(new double[] {0.5, 2, 0.5}, new double[] {0, 0, 1}));
		assertEquals(-1, PackSight.first(List.of(), new double[3], DOWN, SLACK));
	}

	private static int first(double[] from, double[] toward) {
		return PackSight.first(BOXES, from, toward, SLACK);
	}
}
