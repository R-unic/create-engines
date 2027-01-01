package com.createengines.gametest;

import java.lang.reflect.Field;
import java.util.Queue;

import com.createengines.CreateEngines;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerChunkCache;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** That the test server cannot spin for good in the game's chunk unloading, as CI's rows did ({@code GameTestUnloadMixin}). */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class ChunkUnloadGameTests {

	/** Enough to tell one run from many, few enough that a pass without the bound still ends. */
	private static final int AGAIN = 1000;

	/** Its own batch: it puts a task of its own among the chunks being unloaded, and drives the pass itself. */
	@GameTest(template = "empty", batch = "chunk-unload")
	public static void anUnloadThatQueuesItselfAgainWaitsForTheNextPass(GameTestHelper helper) {
		ServerChunkCache chunks = helper.getLevel()
			.getChunkSource();
		Queue<Runnable> queue = unloadQueue(chunks.chunkMap);
		// As a chunk that generation still holds does: back into the queue it was just taken from
		int[] runs = {0};
		Runnable task = new Runnable() {
			@Override
			public void run() {
				if (++runs[0] < AGAIN)
					queue.add(this);
			}
		};
		queue.add(task);
		// With no limit on its time, as the server passes while it stops
		chunks.tick(() -> true, false);
		queue.remove(task);
		helper.assertTrue(runs[0] == 1, "the pass should run what was queued when it began, once: it ran " + runs[0] + " times");
		helper.succeed();
	}

	/** The chunk map's only queue, found by its type: its name is another one on 1.20.1. */
	@SuppressWarnings("unchecked")
	private static Queue<Runnable> unloadQueue(ChunkMap map) {
		try {
			for (Field field : ChunkMap.class.getDeclaredFields()) {
				if (field.getType() != Queue.class)
					continue;
				field.setAccessible(true);
				return (Queue<Runnable>) field.get(map);
			}
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
		throw new IllegalStateException("The chunk map keeps its unloads elsewhere now");
	}
}
