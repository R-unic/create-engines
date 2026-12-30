package com.createengines.content;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** A Jake brake's bark: a run of cracks from each release, cut into the gap to the next, with no noise in it. */
class NoteJakeTest {

	private static final int RATE = EngineNoteSynth.SAMPLE_RATE;

	private static float[] release(float muffle, float apart, double seconds) {
		NoteJake jake = new NoteJake();
		jake.release(0, 1, 0.5f, muffle, apart);
		float[] out = new float[(int) (seconds * RATE)];
		for (int i = 0; i < out.length; i++) {
			jake.advance();
			out[i] = muffle > 0.5f ? jake.shut() : jake.open();
		}
		return out;
	}

	/** How many times the level jumps up out of what was dying away: one for each crack. */
	private static int cracks(float[] samples) {
		int window = RATE / 500;
		double before = 0;
		int count = 0;
		int since = window * 4;
		for (int start = 0; start + window <= samples.length; start += window) {
			double most = 0;
			for (int i = start; i < start + window; i++)
				most = Math.max(most, Math.abs(samples[i]));
			since += window;
			if (most > before * 1.6 && most > 4 && since > window * 2) {
				count++;
				since = 0;
			}
			before = most;
		}
		return count;
	}

	@Test
	void aSlowEnginesReleaseRattlesThenIsQuiet() {
		float[] out = release(0, 3, 0.4);
		assertTrue(cracks(out) >= 6, "one release should hammer many times, not pop once: " + cracks(out));
		for (int i = (int) (0.25 * RATE); i < out.length; i++)
			assertTrue(Math.abs(out[i]) < 0.1f, "and be over before the next: " + out[i]);
	}

	@Test
	void aFastEnginesRunIsCutIntoTheGap() {
		int slow = cracks(release(0, 3, 0.4));
		int fast = cracks(release(0, 30, 0.4));
		assertTrue(fast >= 1 && fast <= 4 && fast < slow, "fast " + fast + " against slow " + slow);
	}

	@Test
	void aBarkIsTheSameEveryTime() {
		float[] first = release(0, 8, 0.2);
		float[] second = release(0, 8, 0.2);
		for (int i = 0; i < first.length; i++)
			assertEquals(first[i], second[i]);
	}

	@Test
	void itRingsOutAndClears() {
		NoteJake jake = new NoteJake();
		assertFalse(jake.sounding());
		jake.release(0, 1, 0.5f, 0, 0);
		assertTrue(jake.sounding());
		for (int i = 0; i < RATE; i++)
			jake.advance();
		assertFalse(jake.sounding());
		jake.release(0, 1, 0.5f, 0, 3);
		jake.clear();
		assertFalse(jake.sounding());
		jake.advance();
		assertEquals(0, jake.open());
	}
}
