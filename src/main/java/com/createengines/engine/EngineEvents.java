package com.createengines.engine;

import com.createengines.api.EngineStatus;
import com.createengines.api.EngineStateChangeEvent;
import com.createengines.api.EngineMilestoneEvent;
import com.createengines.CreateEngines;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.Event;
import net.neoforged.neoforge.common.NeoForge;

/**
 * How the engine reports to the public events. A listener (another mod's, or a script's) that throws must not stop an
 * engine ticking, so every post is guarded and a failure is logged. Only engines standing in the world are reported: a
 * Packed Engine's own runs in a design level, which has no server and whose positions mean nothing outside it.
 */
public final class EngineEvents {

	private EngineEvents() {
	}

	public static void stateChanged(Level level, BlockPos primary, EngineState from, EngineState to) {
		post(level, new EngineStateChangeEvent(level, primary, EngineStatus.valueOf(from.name()), EngineStatus.valueOf(to.name())));
	}

	public static void milestone(Level level, BlockPos primary, String milestone) {
		post(level, new EngineMilestoneEvent(level, primary, milestone));
	}

	private static void post(Level level, Event event) {
		if (!(level instanceof ServerLevel))
			return;
		try {
			NeoForge.EVENT_BUS.post(event);
		} catch (RuntimeException e) {
			CreateEngines.LOGGER.error("A listener of {} failed; the engine carries on", event.getClass()
				.getSimpleName(), e);
		}
	}
}
