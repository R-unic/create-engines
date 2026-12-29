package com.createengines.content.pack;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;

import org.junit.jupiter.api.Test;

/** A pack's fittings: from the middle of a casing face to the engine inside, straight in and then across. */
class PackFittingPathTest {

	/** A one-block pack's east face. */
	private static final double[] EAST = {1, 0.5, 0.5};

	@Test
	void anEngineShortOfTheFaceIsReachedStraightIn() {
		List<PackFittingPath.Run> runs = PackFittingPath.route(EAST, 0, -1, new double[] {0.25, 0.5, 0.5});
		assertEquals(1, runs.size());
		assertEquals(0.75, runs.get(0)
			.length(), 1e-9);
		assertEquals(true, runs.get(0)
			.into());
	}

	@Test
	void anEngineToOneSideIsReachedByTurningAcross() {
		List<PackFittingPath.Run> runs = PackFittingPath.route(EAST, 0, -1, new double[] {0.5, 0.125, 0.25});
		assertEquals(3, runs.size());
		assertArrayEquals(new double[] {0.5, 0.5, 0.5}, runs.get(0)
			.to(), 1e-9);
		assertArrayEquals(new double[] {0.5, 0.125, 0.5}, runs.get(1)
			.to(), 1e-9);
		assertArrayEquals(new double[] {0.5, 0.125, 0.25}, runs.get(2)
			.to(), 1e-9);
	}

	@Test
	void aFittingClearsItsFlangeBeforeItTurns() {
		// The engine's shaft ends in the face itself, below the middle of it
		List<PackFittingPath.Run> runs = PackFittingPath.route(new double[] {0, 0.5, 0.5}, 0, 1, new double[] {0, 0.125, 0.5});
		assertEquals(PackFittingPath.REACH, runs.get(0)
			.length(), 1e-9);
		assertEquals(PackFittingPath.REACH, runs.get(1)
			.to()[0], 1e-9);
	}

	@Test
	void theNearestPointIsJustInsideTheNearestBox() {
		double[] point = PackFittingPath.nearest(List.of(new double[] {0, 0, 0, 0.25, 0.25, 0.25},
			new double[] {0, 0, 0, 0.75, 0.75, 0.75}), EAST);
		assertArrayEquals(new double[] {0.6875, 0.5, 0.5}, point, 1e-9);
	}

	@Test
	void aSliverIsMetAtItsMiddle() {
		double[] point = PackFittingPath.nearest(List.<double[]>of(new double[] {0.5, 0.5, 0.5, 0.5625, 0.5625, 0.5625}), EAST);
		assertArrayEquals(new double[] {0.53125, 0.53125, 0.53125}, point, 1e-9);
	}

	@Test
	void anEmptyEngineHasNoNearestPoint() {
		assertNull(PackFittingPath.nearest(List.of(), EAST));
	}
}
