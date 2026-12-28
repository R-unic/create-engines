package com.createengines.gametest;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.createengines.CreateEngines;

import net.minecraft.gametest.framework.TestFunction;

/**
 * Splits the GameTests over several servers that run at once ({@code gradlew gameTests}, gradle/gametest-shards.gradle),
 * each a process with a world of its own. Every server works the split out for itself from the same list, so it is the
 * same split in all of them; the line logged here is how the run is checked for that (every test in exactly one share).
 *
 * <p>The tests of no named batch are dealt out one by one, longest time limit first, so each server has its share of the
 * long ones, and keeps them in that order: the server cuts such tests into batches of 50 as they come, a batch lasts as
 * long as its slowest test, and so the long ones wait together and not one in every batch. A named batch stays whole, for
 * what is set up before it and put back after it.
 */
final class GameTestShards {

	/** The batch the game gives a test that names none. */
	private static final String UNNAMED = "defaultBatch";

	private GameTestShards() {
	}

	/** Leaves in the list only the share {@code shard} names ("2/4"), longest time limit first. */
	static void keep(List<TestFunction> tests, String shard) {
		String[] parts = shard.split("/");
		int index = Integer.parseInt(parts[0]) - 1;
		int count = Integer.parseInt(parts[1]);
		if (index < 0 || index >= count)
			throw new IllegalArgumentException("No such GameTest shard: " + shard);

		List<TestFunction> sorted = new ArrayList<>(tests);
		sorted.sort(Comparator.<TestFunction>comparingInt(test -> -test.maxTicks())
			.thenComparing(test -> test.batchName())
			.thenComparing(test -> test.testName()));
		StringBuilder names = new StringBuilder();
		Map<String, List<TestFunction>> units = new LinkedHashMap<>();
		List<TestFunction> mine = new ArrayList<>();
		int unnamed = 0;
		for (TestFunction test : sorted) {
			names.append(test.testName())
				.append('\n');
			if (!UNNAMED.equals(test.batchName()))
				units.computeIfAbsent(test.batchName(), batch -> new ArrayList<>())
					.add(test);
			else if (unnamed++ % count == index)
				mine.add(test);
		}
		// Dealt from the last server back, so the first does not get both the longest test and the longest batch
		int dealt = 0;
		for (List<TestFunction> batch : units.values())
			if (count - 1 - dealt++ % count == index)
				mine.addAll(batch);

		int all = tests.size();
		tests.clear();
		tests.addAll(mine);
		CreateEngines.LOGGER.info("SHARD {}: {} of {} GameTests, list {}", shard, mine.size(), all,
			Integer.toHexString(names.toString()
				.hashCode()));
	}
}
