package com.createengines.engine;

import java.util.List;

import com.createengines.api.FiringStep;

/** How a firing order is put into words and numbers. Pure Java so it can be tested. */
public final class FiringWords {

	private FiringWords() {
	}

	/** An angle to a tenth of a degree, in [0, 720). */
	static float tenths(double angle) {
		return Math.floorMod(Math.round(angle * 10), (long) FiringAngles.CYCLE_TENTHS) / 10f;
	}

	/** Where a cylinder sits from its throw, given the offset in blocks, as words: up or down first, then across. */
	static String bank(int x, int y, int z) {
		StringBuilder words = new StringBuilder();
		join(words, y, "down", "up");
		join(words, z, "north", "south");
		join(words, x, "west", "east");
		return words.toString();
	}

	private static void join(StringBuilder words, int offset, String below, String above) {
		if (offset == 0)
			return;
		if (!words.isEmpty())
			words.append('-');
		words.append(offset < 0 ? below : above);
	}

	/** The firing order as text, as the Timing Tool writes it ("1-3-4-2"), or empty with nothing timed. */
	public static String sequence(List<FiringStep> steps) {
		StringBuilder text = new StringBuilder();
		for (FiringStep step : steps) {
			if (!text.isEmpty())
				text.append('-');
			text.append(step.cylinder());
		}
		return text.toString();
	}
}
