package com.createengines.content.governor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.createengines.content.PartBoxes;

/** What a governor's moving parts do, and that they stay inside the block's outline while they do it. */
class GovernorMotionTest {

	private static GovernorMotion after(int ticks, float rpm, float held, int command) {
		GovernorMotion motion = new GovernorMotion();
		for (int i = 0; i < ticks; i++)
			motion.tick(rpm, held, command);
		return motion;
	}

	@Test
	void itStandsStillOffARunningEngine() {
		GovernorMotion motion = after(100, 0, 0, 0);
		assertEquals(0, motion.speed());
		assertEquals(0, motion.angle(1));
		assertEquals(GovernorMotion.REST_ANGLE, motion.armAngle(1));
	}

	@Test
	void theSpindleTurnsFasterWithTheEngineAndNeverSoFastThatItSeemsToRunBack() {
		float idle = after(200, 80, 80, 0).speed();
		float fast = after(200, 256, 256, 0).speed();
		assertTrue(idle > 10 && fast > idle, idle + " then " + fast);
		assertTrue(after(400, 1e6f, 80, 0).speed() <= GovernorMotion.MOST_SPIN);
	}

	@Test
	void theWeightsShowWhetherTheEngineIsOnItsSpeed() {
		float under = after(200, 50, 100, 0).lift(1);
		float on = after(200, 100, 100, 0).lift(1);
		float over = after(200, 200, 100, 0).lift(1);
		assertEquals(GovernorMotion.ON_SPEED, on, 0.01);
		assertTrue(under < on - 0.2 && over > on + 0.2, under + ", " + on + ", " + over);
		assertTrue(over <= 1);
	}

	@Test
	void itRunsDownAndSettlesAfterTheEngineStops() {
		GovernorMotion motion = after(200, 100, 100, 0);
		motion.tick(0, 0, 0);
		assertTrue(motion.speed() > 0, "a spinning spindle does not stop dead");
		for (int i = 0; i < 200; i++)
			motion.tick(0, 0, 0);
		assertEquals(0, motion.speed());
		assertEquals(0, motion.lift(1), 0.01);
	}

	@Test
	void theTurnRunsSmoothlyThroughTheWrap() {
		GovernorMotion motion = after(200, 100, 100, 0);
		for (int i = 0; i < 40; i++) {
			float before = motion.angle(1);
			motion.tick(100, 100, 0);
			// The start of a tick is where the last one ended, whichever side of 360 either falls
			float gap = Math.floorMod(Math.round((motion.angle(0) - before) * 1000), 360_000) / 1000f;
			assertTrue(gap < 0.01 || gap > 359.99, "jumped " + gap);
		}
	}

	@Test
	void theLeverFollowsTheSignalFromOneEndToTheOther() {
		assertEquals(GovernorMotion.LEVER_THROW, after(1, 0, 0, 0).leverAngle(1), 0.01);
		assertEquals(-GovernorMotion.LEVER_THROW, after(60, 0, 0, 15).leverAngle(1), 0.01);
		assertEquals(-GovernorMotion.LEVER_THROW, after(60, 0, 0, 99).leverAngle(1), 0.01);
		float half = after(1, 0, 0, 15).leverAngle(1);
		assertTrue(half < GovernorMotion.LEVER_THROW && half > -GovernorMotion.LEVER_THROW, "it throws over, not jumps");
		float soon = after(3, 0, 0, 15).leverAngle(1);
		assertTrue(soon < -0.8f * GovernorMotion.LEVER_THROW, "all but there in three ticks, it is at " + soon);
	}

	@Test
	void nonsenseReadingsLeaveItStill() {
		GovernorMotion motion = after(50, Float.NaN, Float.NaN, -4);
		assertEquals(0, motion.speed());
		assertEquals(0, motion.lift(1));
	}

	/** A weight, 2.2 pixels square, at every angle of its arm and every turn of the spindle. */
	@Test
	void theWeightsNeverLeaveTheOutlineOrCutIntoTheLid() {
		for (double angle = GovernorMotion.REST_ANGLE; angle <= GovernorMotion.OUT_ANGLE; angle++) {
			double a = Math.toRadians(angle);
			double out = GovernorMotion.PIVOT_X - 8 + 4 * Math.sin(a);
			double up = GovernorMotion.PIVOT_Y - 4 * Math.cos(a);
			double reach = 1.1 * (Math.sin(a) + Math.cos(a));
			assertTrue(up - reach >= 10, "into the lid at " + angle);
			// Its furthest corner from the spindle's axis, which is as far as it gets to any side as it turns
			double radius = Math.hypot(out + reach, 1.1);
			assertInside(PartBoxes.GOVERNOR, 8 + radius, up + reach, 8 + radius);
			assertInside(PartBoxes.GOVERNOR, 8 - radius, up + reach, 8 - radius);
		}
	}

	@Test
	void theKnobNeverLeavesTheOutline() {
		for (double angle = -GovernorMotion.LEVER_THROW; angle <= GovernorMotion.LEVER_THROW; angle++) {
			double a = Math.toRadians(angle);
			// The knob's upper corners, 4.3 pixels up the lever from its pivot and 1.2 either side
			for (double side : new double[] {-1.2, 1.2}) {
				double x = 8 + side * Math.cos(a) - 4.3 * Math.sin(a);
				double y = 11.5 + 4.3 * Math.cos(a) + side * Math.sin(a);
				assertInside(PartBoxes.VARIABLE_GOVERNOR, x, y, 8);
			}
		}
	}

	private static void assertInside(double[][] shape, double x, double y, double z) {
		for (double[] b : shape)
			if (x >= b[0] && x <= b[3] && y >= b[1] && y <= b[4] && z >= b[2] && z <= b[5])
				return;
		throw new AssertionError("outside the outline: " + x + ", " + y + ", " + z);
	}
}
