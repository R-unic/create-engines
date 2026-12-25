package com.createengines.content.effects;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.createengines.content.effects.BlowOffValve.Act;

class BlowOffValveTest {

	private static Act on(BlowOffValve valve, long now, float boost) {
		return valve.step(now, 1, boost, false, false, false);
	}

	private static Act lifted(BlowOffValve valve, long now, float boost) {
		return valve.step(now, 1, boost, false, false, true);
	}

	@Test
	void liftingOffWithBoostInThePipeOpensItOnce() {
		BlowOffValve valve = new BlowOffValve();
		assertEquals(Act.NOTHING, on(valve, 0, 0.8f));
		assertEquals(Act.OPENS, lifted(valve, 1, 0.8f));
		assertEquals(Act.NOTHING, lifted(valve, 2, 0.7f));
	}

	@Test
	void theBoostOfTheLastMomentCountsWhenTheGaugeHasFallenAlready() {
		BlowOffValve valve = new BlowOffValve();
		on(valve, 0, 0.8f);
		assertEquals(Act.OPENS, lifted(valve, 1, 0));
		assertEquals(0.79f, valve.held(), 1e-4f);
	}

	@Test
	void itIsSilentWithNothingToDumpAndWhenNothingIsKnownYet() {
		BlowOffValve valve = new BlowOffValve();
		assertEquals(Act.NOTHING, lifted(valve, 0, 1));
		BlowOffValve slack = new BlowOffValve();
		on(slack, 0, 0.1f);
		assertEquals(Act.NOTHING, lifted(slack, 1, 0.1f));
	}

	@Test
	void aBlippedThrottleOpensItAtMostOnceASecondAndLessOftenAtLowDensity() {
		for (double density : new double[] {1, 0.5}) {
			BlowOffValve valve = new BlowOffValve();
			int opened = 0;
			for (int now = 0; now < 200; now++)
				if (valve.step(now, density, 1, false, false, now % 2 == 1) == Act.OPENS)
					opened++;
			assertEquals(density == 1 ? 10 : 5, opened);
		}
	}

	@Test
	void redstoneDumpsTheChargeAndTheLimitOnlyChuffs() {
		BlowOffValve valve = new BlowOffValve();
		on(valve, 0, 0.8f);
		assertEquals(Act.CHUFFS, valve.step(1, 1, 0.8f, true, false, false));
		assertEquals(Act.NOTHING, valve.step(2, 1, 0.8f, true, false, false));
		assertEquals(Act.OPENS, valve.step(3, 1, 0.8f, true, true, false));
	}
}
