package com.createengines.content.effects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;

import org.junit.jupiter.api.Test;

/** A cooling engine's ticks: as often as its heat says, mostly faint with a loud one now and then, some in pairs. */
class CoolingTicksTest {

	private static final int SOAK = 400_000;

	@Test
	void theyComeAsOftenAsTheHeatSaysAndAThirdAreAnswered() {
		Random random = new Random(5);
		CoolingTicks ticks = new CoolingTicks();
		int fresh = 0, answers = 0;
		for (int i = 0; i < SOAK; i++)
			if (ticks.next(0.02, random.nextDouble(), random.nextFloat(), random.nextFloat()) > 0) {
				if (ticks.answering())
					answers++;
				else
					fresh++;
			}
		assertEquals(0.02, fresh / (double) SOAK, 0.002);
		// A tick that comes while one is still to be answered is not answered itself, so a little under the share
		assertEquals(CoolingTicks.ANSWERED, answers / (double) fresh, 0.04);
	}

	@Test
	void mostAreFaintAndAFewAreLoud() {
		Random random = new Random(7);
		CoolingTicks ticks = new CoolingTicks();
		int all = 0, faint = 0, loud = 0;
		for (int i = 0; i < SOAK; i++) {
			float volume = ticks.next(0.05, random.nextDouble(), random.nextFloat(), random.nextFloat());
			assertTrue(volume >= 0 && volume <= 1, "volume " + volume);
			if (volume == 0)
				continue;
			all++;
			if (volume < 0.35f)
				faint++;
			if (volume > 0.8f)
				loud++;
		}
		assertTrue(faint > 0.5 * all, faint + " of " + all + " are faint");
		assertTrue(loud > 0.04 * all && loud < 0.2 * all, loud + " of " + all + " are loud");
	}

	@Test
	void anAnswerIsFainterAndComesWithinAThirdOfASecond() {
		for (float again = 0; again < CoolingTicks.ANSWERED; again += 0.01f) {
			CoolingTicks ticks = new CoolingTicks();
			float first = ticks.next(1, 0, 0.9f, again);
			int after = 0;
			float answer = 0;
			while (answer == 0 && after < 20) {
				answer = ticks.next(0, 0.5, 0.5f, 0.5f);
				after++;
			}
			assertTrue(ticks.answering());
			assertTrue(after >= CoolingTicks.SOONEST && after <= CoolingTicks.LATEST, "answered after " + after);
			assertTrue(answer < 0.7f * first, answer + " after " + first);
		}
	}

	@Test
	void aColdEngineIsSilentWhateverItIsGiven() {
		CoolingTicks ticks = new CoolingTicks();
		for (double chance : new double[] { 0, -1, Double.NaN })
			assertEquals(0, ticks.next(chance, 0, 1, 0));
		assertFalse(ticks.answering());
	}
}
