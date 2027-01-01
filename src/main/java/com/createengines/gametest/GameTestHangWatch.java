package com.createengines.gametest;

import java.lang.management.ManagementFactory;
import java.util.Map;

import com.createengines.CreateEngines;

import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.server.MinecraftServer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;

/**
 * Ends a GameTest server whose tick never finishes, and says where every thread stood. A dedicated server has vanilla's
 * watchdog for that; the test server has none, so a server thread that blocks leaves a silent process behind until
 * Gradle's time limit kills it, with nothing in the log to say why. A CI row lost twenty minutes that way. It watches for
 * as long as the server thread lives, so a server that hangs while saving its world, after its last test, is caught too.
 */
@EventBusSubscriber(modid = CreateEngines.MOD_ID)
public final class GameTestHangWatch {

	/** No tick of a healthy run comes near this, on the slowest runner there is. */
	private static final int SECONDS = Integer.getInteger("create_engines.gameTestHangSeconds", 120);

	private static final long LOOK_MILLIS = 5_000;

	private GameTestHangWatch() {
	}

	@SubscribeEvent
	public static void watch(ServerAboutToStartEvent event) {
		if (!(event.getServer() instanceof GameTestServer server))
			return;
		Thread watch = new Thread(() -> look(server), "GameTest hang watch");
		watch.setDaemon(true);
		watch.start();
	}

	private static void look(MinecraftServer server) {
		Thread thread = server.getRunningThread();
		int tick = -1;
		long since = System.nanoTime();
		while (thread.isAlive()) {
			try {
				Thread.sleep(LOOK_MILLIS);
			} catch (InterruptedException e) {
				return;
			}
			int now = server.getTickCount();
			if (now != tick) {
				tick = now;
				since = System.nanoTime();
			} else if (thread.isAlive() && System.nanoTime() - since > SECONDS * 1_000_000_000L) {
				CreateEngines.LOGGER.error("GameTest server hung: tick {} has not finished in {} s. Threads:\n{}", tick, SECONDS,
					threads());
				// The server cannot be asked to stop, its thread is the one that is stuck
				Runtime.getRuntime()
					.halt(1);
			}
		}
	}

	/** Every thread's whole stack. {@code ThreadInfo.toString} stops after eight frames, which is short of our own. */
	private static String threads() {
		StringBuilder out = new StringBuilder();
		long[] deadlocked = ManagementFactory.getThreadMXBean()
			.findDeadlockedThreads();
		if (deadlocked != null)
			out.append(deadlocked.length)
				.append(" threads are deadlocked on each other\n");
		for (Map.Entry<Thread, StackTraceElement[]> entry : Thread.getAllStackTraces()
			.entrySet()) {
			Thread thread = entry.getKey();
			out.append('"')
				.append(thread.getName())
				.append("\" ")
				.append(thread.getState())
				.append('\n');
			for (StackTraceElement frame : entry.getValue())
				out.append("\tat ")
					.append(frame)
					.append('\n');
		}
		return out.toString();
	}
}
