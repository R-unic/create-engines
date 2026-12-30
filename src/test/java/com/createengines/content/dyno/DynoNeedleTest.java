package com.createengines.content.dyno;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class DynoNeedleTest {

	private static final float[] RPM = {20, 100, 200, 300};
	private static final float[] TORQUE = {10, 12, 10, 4};
	/** Power peaks at 200 RPM: 2000. */
	private static final float PEAK = 2000;

	@Test
	void readsPowerAgainstThePeak() {
		assertEquals(1, DynoNeedle.reading(RPM, TORQUE, 200, 10), 1e-4);
		assertEquals(1200 / PEAK, DynoNeedle.reading(RPM, TORQUE, 100, 12), 1e-4);
		// No rating for the speed: read off the curve between its points
		assertEquals(150 * 11 / PEAK, DynoNeedle.reading(RPM, TORQUE, 150, 0), 1e-4);
		assertEquals(20 / 2 * 10 / PEAK, DynoNeedle.reading(RPM, TORQUE, 10, 0), 1e-4);
		assertEquals(1, DynoNeedle.reading(RPM, TORQUE, 200, 50), 1e-4, "pinned at the top of the dial");
		assertEquals(DynoNeedle.reading(RPM, TORQUE, 100, 12), DynoNeedle.reading(RPM, TORQUE, -100, 12), 1e-6);
	}

	@Test
	void readsNothingFromAStillOrEmptyCurve() {
		assertEquals(0, DynoNeedle.reading(RPM, TORQUE, 0, 10));
		assertEquals(0, DynoNeedle.reading(new float[0], new float[0], 100, 0));
		assertEquals(0, DynoNeedle.reading(RPM, new float[4], 100, 0));
	}

	@Test
	void swingsPastAndSettles() {
		DynoNeedle needle = new DynoNeedle();
		float highest = 0;
		for (int tick = 0; tick < 100; tick++) {
			needle.tick(0.6f);
			highest = Math.max(highest, needle.value(1));
		}
		assertTrue(highest > 0.63f, "overshoots: " + highest);
		assertEquals(0.6f, needle.value(1), 0.05f);
	}

	@Test
	void staysOnTheDialAndComesToRest() {
		DynoNeedle needle = new DynoNeedle();
		for (int tick = 0; tick < 60; tick++) {
			needle.tick(1);
			assertTrue(needle.value(1) >= 0 && needle.value(1) <= 1);
		}
		for (int tick = 0; tick < 100; tick++)
			needle.tick(0);
		assertEquals(0, needle.value(1));
		assertEquals(-DynoNeedle.SWEEP, needle.angle(1), 1e-4);
	}
}
