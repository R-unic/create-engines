package com.createengines.content.airflow;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CarburetorMotionTest {

	private static CarburetorMotion run(float rpm, float charge, int ticks) {
		CarburetorMotion motion = new CarburetorMotion();
		for (int i = 0; i < ticks; i++)
			motion.tick(rpm, charge);
		return motion;
	}

	/** Times the stem goes down and comes back over {@code ticks} ticks, and the deepest it went. */
	private static float[] gulps(CarburetorMotion motion, float rpm, float charge, int ticks) {
		int count = 0;
		float deepest = 0;
		boolean down = false;
		for (int i = 0; i < ticks; i++) {
			motion.tick(rpm, charge);
			float dip = motion.dip(1);
			assertTrue(dip >= 0 && dip <= CarburetorMotion.DIP, "dip " + dip);
			deepest = Math.max(deepest, dip);
			if (dip > 0 && !down)
				count++;
			down = dip > 0;
		}
		return new float[] {count, deepest};
	}

	@Test
	void theLeverFollowsHowFullItBreathes() {
		assertEquals(-CarburetorMotion.SWING, new CarburetorMotion().leverAngle(1), 1e-4);
		assertEquals(0, run(100, 0.5f, 100).leverAngle(1), 0.1f);
		assertEquals(CarburetorMotion.SWING, run(100, 1.6f, 100).leverAngle(1), 0.1f);
	}

	@Test
	void theStemGulpsFasterWithSpeed() {
		float[] slow = gulps(run(60, 1, 50), 60, 1, 400);
		float[] fast = gulps(run(180, 1, 50), 180, 1, 400);
		assertTrue(fast[0] > slow[0] * 2, slow[0] + " then " + fast[0]);
		assertTrue(fast[1] > 0.6f, "a full breath pulls it well down: " + fast[1]);
	}

	@Test
	void aClosedThrottleBarelyMovesItAndAStoppedEngineNotAtAll() {
		assertTrue(gulps(run(60, 0, 50), 60, 0, 200)[1] < 0.35f);
		CarburetorMotion motion = run(100, 1, 100);
		for (int i = 0; i < 100; i++)
			motion.tick(0, 1);
		assertEquals(0, motion.dip(1));
		assertEquals(-CarburetorMotion.SWING, motion.leverAngle(1), 1e-4);
	}
}
