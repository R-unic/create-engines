package com.createengines.content.effects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TurboRushTest {

	private static float held(TurboRush rush, float spool, boolean lifted, boolean antiLag, int ticks) {
		float air = rush.rush();
		for (int i = 0; i < ticks; i++)
			air = rush.step(spool, lifted, antiLag);
		return air;
	}

	@Test
	void aWheelHoldingItsSpeedOnTheThrottleMovesACruisesAir() {
		assertEquals(TurboRush.CRUISE, held(new TurboRush(), 0.7f, false, false, 100), 1e-3f);
	}

	@Test
	void aClimbingWheelRushesMoreAndSettlesAgain() {
		TurboRush rush = new TurboRush();
		held(rush, 0.2f, false, false, 100);
		float most = 0;
		for (int i = 1; i <= 20; i++)
			most = Math.max(most, rush.step(0.2f + 0.5f * i / 20, false, false));
		assertTrue(most > 1.5f, "Charging moved only " + most);
		assertTrue(most <= TurboRush.MOST);
		assertEquals(TurboRush.CRUISE, held(rush, 0.7f, false, false, 100), 1e-3f);
	}

	@Test
	void liftingOffShutsTheAirWithinHalfASecondAndAntiLagKeepsIt() {
		TurboRush rush = new TurboRush();
		held(rush, 0.7f, false, false, 100);
		assertTrue(held(rush, 0.7f, true, false, 10) < 0.25f);
		assertEquals(TurboRush.COASTING, held(rush, 0.7f, true, false, 100), 1e-3f);
		assertEquals(TurboRush.ANTI_LAG, held(rush, 0.7f, true, true, 100), 1e-3f);
	}

	@Test
	void aWheelFirstHeardAtSpeedDoesNotSeemToBeCharging() {
		TurboRush rush = new TurboRush();
		for (int i = 0; i < 40; i++)
			assertTrue(rush.step(1, false, false) <= TurboRush.CRUISE);
		rush.reset();
		assertEquals(TurboRush.COASTING, rush.rush(), 0);
		for (int i = 0; i < 40; i++)
			assertTrue(rush.step(1, false, false) <= TurboRush.CRUISE);
	}

	@Test
	void aFigureThatIsNotANumberDoesNotStick() {
		TurboRush rush = new TurboRush();
		rush.step(Float.NaN, false, false);
		rush.step(Float.POSITIVE_INFINITY, false, false);
		assertTrue(Float.isFinite(held(rush, 0.5f, false, false, 100)));
		assertEquals(TurboRush.CRUISE, rush.rush(), 1e-3f);
		assertEquals(1, TurboRush.gain(Float.NaN), 0);
	}

	@Test
	void theWhistleIsQuieterCoastingAndLouderCharging() {
		assertEquals(1, TurboRush.gain(TurboRush.CRUISE), 0);
		assertTrue(TurboRush.gain(TurboRush.COASTING) < 0.6f);
		assertTrue(TurboRush.gain(TurboRush.MOST) > 1.3f);
		float last = 0;
		for (float air = 0; air <= TurboRush.MOST + 0.5f; air += 0.05f) {
			assertTrue(TurboRush.gain(air) >= last);
			last = TurboRush.gain(air);
		}
		assertTrue(last <= 1.8f);
	}
}
