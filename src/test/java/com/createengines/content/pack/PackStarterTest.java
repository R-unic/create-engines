package com.createengines.content.pack;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.createengines.engine.Diagnosis.Cause;
import com.createengines.engine.EngineState;

class PackStarterTest {

	/** Looks at a standing engine for this many ticks, and counts the times it is turned over. */
	private static int tries(PackStarter starter, Cause cause, int fuel, long signals, int ticks) {
		int tries = 0;
		for (int i = 0; i < ticks; i += PackStarter.LOOK_EVERY)
			if (starter.look(EngineState.STALLED, cause, false, fuel, signals))
				tries++;
		return tries;
	}

	private static PackStarter ranOn(int fuel) {
		PackStarter starter = new PackStarter();
		starter.look(EngineState.RUNNING, Cause.NONE, true, fuel, 0);
		return starter;
	}

	@Test
	void aDryEngineIsLeftAloneUntilItHasFuel() {
		PackStarter starter = ranOn(50);
		assertEquals(0, tries(starter, Cause.NO_FUEL, 0, 0, 10_000));
		assertTrue(tries(starter, Cause.NO_FUEL, 100, 0, PackStarter.FIRST_REST) == 1, "Fuel again, it is turned over within two seconds");
	}

	@Test
	void anEngineHeldShutIsTriedOnceAndThenOnlyWhenSomethingChanges() {
		PackStarter starter = ranOn(500);
		assertEquals(1, tries(starter, Cause.NO_FUEL, 500, 7, 20_000));
		assertEquals(1, tries(starter, Cause.NO_FUEL, 500, 0, 20_000), "The signal went, so it is worth one try");
	}

	@Test
	void anEngineTooWeakForItsLoadIsTriedLessAndLessOften() {
		PackStarter starter = ranOn(500);
		int first = tries(starter, Cause.NONE, 500, 0, 2000);
		int later = tries(starter, Cause.NONE, 500, 0, 12_000);
		assertTrue(first >= 3, "A few tries at first: " + first);
		assertTrue(later <= 12_000 / PackStarter.LONGEST_REST + 1, "then about one a minute: " + later);
	}

	@Test
	void fuelThatTricklesInDoesNotPutTheTryOffForEver() {
		PackStarter starter = ranOn(0);
		int tries = 0;
		for (int i = 0; i < 100; i++)
			if (starter.look(EngineState.STALLED, Cause.NO_FUEL, false, i, 0))
				tries++;
		assertTrue(tries >= 5 && tries <= 100 * PackStarter.LOOK_EVERY / PackStarter.FIRST_REST, "Tried now and then: " + tries);
	}

	@Test
	void aTurningOrBrokenEngineIsNotTouched() {
		PackStarter starter = ranOn(500);
		for (int i = 0; i < 100; i++) {
			assertFalse(starter.look(EngineState.COASTING, Cause.NONE, true, 500, 0));
			assertFalse(starter.look(EngineState.BROKEN, Cause.BUILD, false, 500, 0));
		}
	}
}
