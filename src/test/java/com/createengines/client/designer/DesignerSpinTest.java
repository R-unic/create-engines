package com.createengines.client.designer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The engine in the designer's view turns from the angle it stands at, whatever speed the test run tells it. */
class DesignerSpinTest {

	/** Where Create draws a part told this speed: the clock times the speed. */
	private static double drawn(float speed, float time) {
		return (double) time * speed * 0.3 % 360;
	}

	private static double apart(double degrees, double other) {
		double off = Math.abs(degrees - other) % 360;
		return Math.min(off, 360 - off);
	}

	@Test
	void aChangeOfSpeedDoesNotMakeAPartJump() {
		DesignerSpin spin = new DesignerSpin();
		float time = 40_000;
		double before = spin.turn(time, 60);
		float[] told = {60, 71, 58, 120, 33, 0, 90, -45};
		for (float rpm : told)
			for (int frame = 0; frame < 6; frame++) {
				time += 0.33f;
				double angle = spin.turn(time, rpm);
				assertEquals((time - (time - 0.33f)) * rpm * 0.3, angle - before - 360 * Math.round((angle - before) / 360), 0.5,
					"turned on by the speed alone at " + rpm);
				assertTrue(apart(drawn(DesignerSpin.speed(angle, rpm, time), time), angle) < 1, "drawn where it stands");
				before = angle;
			}
	}

	@Test
	void theSpeedGivenIsNextToTheTrueOne() {
		for (float time : new float[] {1_000, 50_000, 1_700_000})
			for (float rpm : new float[] {-256, -30, 0, 15, 256})
				for (double degrees = 0; degrees < 2000; degrees += 97) {
					float speed = DesignerSpin.speed(degrees, rpm, time);
					// Half a turn at most to make up, spread over the whole of the clock
					assertEquals(rpm, speed, 180 / (time * 0.3) + 1e-4);
					assertTrue(apart(drawn(speed, time), degrees) < 8, time + " ticks, " + rpm + " rpm, " + degrees);
				}
	}

	@Test
	void aBeltIsGivenTheSpeedThatComesToItsAngleExactly() {
		float speed = DesignerSpin.exactSpeed(5000, 10_000);
		assertEquals(5000, (double) 10_000 * speed * 0.3, 0.01);
		assertEquals(0, DesignerSpin.exactSpeed(5000, 1));
	}

	@Test
	void anEngineAtRestStandsAsItWasBuilt() {
		DesignerSpin spin = new DesignerSpin();
		spin.turn(100, 80);
		assertTrue(spin.turn(105, 80) > 0);
		spin.rest();
		assertEquals(0, spin.turn(200, 80), "nothing is turned through while it rested");
		assertEquals(0, DesignerSpin.speed(0, 0, 5_000));
	}

	@Test
	void aClockThatStallsJumpsOrGoesBackIsSurvived() {
		DesignerSpin spin = new DesignerSpin();
		spin.turn(1000, 100);
		assertEquals(0, spin.turn(900, 100), "back in time turns nothing");
		double after = spin.turn(9_000_000, 100);
		assertEquals(20 * 100 * 0.3, after, 1e-3, "a long gap is turned through only so far");
		for (float bad : new float[] {Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY}) {
			assertEquals(after, spin.turn(bad, 100));
			assertEquals(after, spin.turn(9_000_001, bad));
			assertEquals(0, DesignerSpin.speed(after, bad, 5_000));
			assertEquals(0, DesignerSpin.speed(after, 100, bad));
		}
		assertEquals(0, DesignerSpin.speed(Double.NaN, 100, 5_000));
		assertEquals(0, DesignerSpin.exactSpeed(Double.NaN, 5_000));
		assertEquals(0, DesignerSpin.exactSpeed(100, Float.NaN));
		assertEquals(100, DesignerSpin.speed(90, 100, 0), "too early to place a part by its speed");
		for (int i = 0; i < 100_000; i++) {
			double angle = spin.turn(i, i % 2 == 0 ? 1e6f : -1e6f);
			assertTrue(angle >= 0 && angle <= DesignerSpin.WRAP, "kept in range: " + angle);
		}
	}
}
