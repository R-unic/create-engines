package com.createengines.gametest;

import java.lang.reflect.Field;
import java.util.Collection;
import java.util.List;
import java.util.regex.Pattern;

import com.createengines.CreateEngines;

import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.gametest.framework.TestFunction;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;

/**
 * Runs a few GameTests alone while working on them ({@code tools/ce_run.py gametest --tests REGEX}, matched anywhere in a test's
 * name, whatever its case). The full suite is what counts: a run of a few says so in its log.
 */
@EventBusSubscriber(modid = CreateEngines.MOD_ID)
public final class OnlyGameTests {

	/** A comma stands for a |, which the Windows build script would not pass on. */
	private static final String ONLY = System.getProperty("create_engines.onlyGameTests", "")
		.replace(',', '|');

	private OnlyGameTests() {
	}

	/** The test server took its list of tests when it was made, and sorts it into batches after this. */
	@SubscribeEvent
	public static void leaveOut(ServerAboutToStartEvent event) {
		if (ONLY.isEmpty() || !(event.getServer() instanceof GameTestServer server))
			return;
		Collection<?> tests = tests(server);
		int all = tests.size();
		Pattern wanted = Pattern.compile(ONLY, Pattern.CASE_INSENSITIVE);
		tests.removeIf(test -> !wanted.matcher(((TestFunction) test).testName())
			.find());
		if (tests.isEmpty())
			throw new IllegalArgumentException("No GameTest matches " + ONLY);
		CreateEngines.LOGGER.info("ONLY {} of {} GameTests run: those matching {}", tests.size(), all, ONLY);
	}

	/** The server's own list, found by what is in it: its name is another one on 1.20.1. */
	private static Collection<?> tests(GameTestServer server) {
		try {
			for (Field field : GameTestServer.class.getDeclaredFields()) {
				if (!Collection.class.isAssignableFrom(field.getType()))
					continue;
				field.setAccessible(true);
				if (field.get(server) instanceof List<?> list && !list.isEmpty() && list.get(0) instanceof TestFunction)
					return list;
			}
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
		throw new IllegalStateException("The test server keeps its tests elsewhere now: --tests cannot leave any out");
	}
}
