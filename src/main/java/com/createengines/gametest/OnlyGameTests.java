package com.createengines.gametest;

import java.lang.reflect.Field;
import java.util.List;
import java.util.regex.Pattern;

import com.createengines.CreateEngines;

import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.gametest.framework.TestFunction;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;

/**
 * Which GameTests this server runs: only those named, while working on them ({@code tools/ce_run.py gametest --tests
 * REGEX}, matched anywhere in a test's name, whatever its case), and only its own share when the suite is split over
 * several servers at once ({@link GameTestShards}). The full suite is what counts: a run of a few says so in its log.
 */
@EventBusSubscriber(modid = CreateEngines.MOD_ID)
public final class OnlyGameTests {

	/** A comma stands for a |, which the Windows build script would not pass on. */
	private static final String ONLY = System.getProperty("create_engines.onlyGameTests", "")
		.replace(',', '|');

	/** This server's share, as "2/4"; empty for all of them. */
	private static final String SHARD = System.getProperty("create_engines.gameTestShard", "");

	private OnlyGameTests() {
	}

	/** The test server took its list of tests when it was made, and sorts it into batches after this. */
	@SubscribeEvent
	public static void leaveOut(ServerAboutToStartEvent event) {
		if (ONLY.isEmpty() && SHARD.isEmpty() || !(event.getServer() instanceof GameTestServer server))
			return;
		List<TestFunction> tests = tests(server);
		int all = tests.size();
		if (!ONLY.isEmpty()) {
			Pattern wanted = Pattern.compile(ONLY, Pattern.CASE_INSENSITIVE);
			tests.removeIf(test -> !wanted.matcher(test.testName())
				.find());
			if (tests.isEmpty())
				throw new IllegalArgumentException("No GameTest matches " + ONLY);
			CreateEngines.LOGGER.info("ONLY {} of {} GameTests run: those matching {}", tests.size(), all, ONLY);
		}
		if (!SHARD.isEmpty())
			GameTestShards.keep(tests, SHARD);
	}

	/** The server's own list, found by what is in it: its name is another one on 1.20.1. */
	@SuppressWarnings("unchecked")
	private static List<TestFunction> tests(GameTestServer server) {
		try {
			for (Field field : GameTestServer.class.getDeclaredFields()) {
				if (!List.class.isAssignableFrom(field.getType()))
					continue;
				field.setAccessible(true);
				if (field.get(server) instanceof List<?> list && !list.isEmpty() && list.get(0) instanceof TestFunction)
					return (List<TestFunction>) list;
			}
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
		throw new IllegalStateException("The test server keeps its tests elsewhere now: none can be left out");
	}
}
