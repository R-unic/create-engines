package com.createengines.content;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class VoiceBudgetTest {

	@Test
	void noMoreVoicesThanTheCapAreEverAllowed() {
		VoiceBudget budget = new VoiceBudget(3);
		assertTrue(budget.tryStart(new Object(), 0, 2));
		assertFalse(budget.tryStart(new Object(), 100, 3));
		assertFalse(budget.tryStart(new Object(), 100, 50));
	}

	@Test
	void anOwnerRestsAfterItsVoiceFinishes() {
		VoiceBudget budget = new VoiceBudget(10);
		Object owner = new Object();
		budget.finished(owner, 100);
		assertFalse(budget.tryStart(owner, 100, 0));
		assertFalse(budget.tryStart(owner, 100 + VoiceBudget.REST_TICKS - 1, 0));
		assertTrue(budget.tryStart(owner, 100 + VoiceBudget.REST_TICKS, 0));
	}

	@Test
	void aVoiceThatHadBeenPlayingAndRanDryIsReplacedAtOnce() {
		VoiceBudget budget = new VoiceBudget(10);
		Object owner = new Object();
		budget.finished(owner, 10);
		budget.lost(owner, 500, VoiceBudget.REST_TICKS, true);
		assertTrue(budget.tryStart(owner, 500, 0));
	}

	@Test
	void aVoiceLostYoungOrNeverPlayedStillRests() {
		VoiceBudget budget = new VoiceBudget(10);
		Object young = new Object();
		budget.lost(young, 500, VoiceBudget.REST_TICKS - 1, true);
		assertFalse(budget.tryStart(young, 500, 0));
		Object silent = new Object();
		budget.lost(silent, 500, 4000, false);
		assertFalse(budget.tryStart(silent, 500, 0));
		assertTrue(budget.tryStart(silent, 500 + VoiceBudget.REST_TICKS, 0));
	}

	/**
	 * A mod that culls far sounds refuses a note while it still goes by where the camera was before a teleport. Resting as
	 * if a voice had finished, on top of the second it took to notice, left the engine silent for three.
	 */
	@Test
	void aRefusedStartIsTriedAgainShortlyAndLaterWhileStillRefused() {
		VoiceBudget budget = new VoiceBudget(10);
		Object owner = new Object();
		long now = 100;
		for (int wait : new int[] {VoiceBudget.REFUSED_REST, 2 * VoiceBudget.REFUSED_REST, VoiceBudget.MOST_REFUSED_REST,
			VoiceBudget.MOST_REFUSED_REST}) {
			assertTrue(budget.tryStart(owner, now, 0));
			budget.refused(owner, now);
			assertFalse(budget.tryStart(owner, now + wait - 1, 0), "waits " + wait);
			now += wait;
		}
		assertTrue(budget.tryStart(owner, now, 0));
		budget.accepted(owner);
		budget.refused(owner, now);
		assertTrue(budget.tryStart(owner, now + VoiceBudget.REFUSED_REST, 0), "once taken, a refusal is a first one again");
	}

	/** However long it is refused (master volume at zero), an owner starts no more often than its longest wait. */
	@Test
	void anOwnerRefusedForeverDoesNotChurn() {
		VoiceBudget budget = new VoiceBudget(10);
		Object owner = new Object();
		int starts = 0;
		for (long tick = 0; tick < 12_000; tick++)
			if (budget.tryStart(owner, tick, 0)) {
				starts++;
				budget.refused(owner, tick);
			}
		assertTrue(starts <= 12_000 / VoiceBudget.MOST_REFUSED_REST + 3, "starts " + starts);
	}

	@Test
	void aRefusedStartDoesNotUseUpTheSecondsStarts() {
		VoiceBudget budget = new VoiceBudget(1000);
		for (int i = 0; i < 100; i++) {
			Object owner = new Object();
			assertTrue(budget.tryStart(owner, 500, 0), "start " + i);
			budget.refused(owner, 500);
		}
	}

	@Test
	void startsInOneWindowAreCappedAcrossOwners() {
		VoiceBudget budget = new VoiceBudget(1000);
		int allowed = 0;
		for (int i = 0; i < 100; i++)
			if (budget.tryStart(new Object(), 500, 0))
				allowed++;
		assertEquals(VoiceBudget.STARTS_PER_WINDOW, allowed);
		assertTrue(budget.tryStart(new Object(), 500 + VoiceBudget.WINDOW_TICKS, 0));
	}

	/** A flapping dry engine: its source asks to start every tick for ten minutes. Starts stay far below one per tick. */
	@Test
	void aFlappingSourceCannotChurnVoices() {
		VoiceBudget budget = new VoiceBudget(16);
		Object owner = new Object();
		int starts = 0;
		long lastStart = Long.MIN_VALUE;
		for (long tick = 0; tick < 12_000; tick++) {
			if (lastStart != Long.MIN_VALUE && tick - lastStart == 5)
				budget.finished(owner, tick); // the voice lives five ticks, then the engine drops it
			if (tick - lastStart >= 5 && budget.tryStart(owner, tick, 0)) {
				starts++;
				lastStart = tick;
			}
		}
		assertTrue(starts <= 12_000 / VoiceBudget.REST_TICKS + 1, "starts " + starts);
	}

	@Test
	void manyOwnersDoNotLeakAndAnotherWorldsClockIsForgotten() {
		VoiceBudget budget = new VoiceBudget(16);
		for (int i = 0; i < 10_000; i++)
			budget.finished(new Object(), i);
		budget.prune(10_000);
		assertTrue(budget.remembered() <= 500, "remembered " + budget.remembered());
		budget.finished(new Object(), 1_000_000);
		budget.prune(5);
		assertEquals(0, budget.remembered());
	}

	@Test
	void extremeClocksNeverThrowOrBlockForever() {
		VoiceBudget budget = new VoiceBudget(4);
		Object owner = new Object();
		budget.finished(owner, Long.MAX_VALUE / 2);
		assertTrue(budget.tryStart(owner, 0, 0));
		budget.clear();
		assertTrue(budget.tryStart(owner, Long.MIN_VALUE / 2, 0));
		assertEquals(0, budget.remembered());
	}
}
