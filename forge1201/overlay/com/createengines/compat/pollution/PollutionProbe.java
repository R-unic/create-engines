package com.createengines.compat.pollution;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/**
 * Pollution of the Realms is not wired up on the port yet. The GameTests only read the air when the mod is in the run, so
 * every call here is a mistake and says so, rather than answering "no gas".
 */
public final class PollutionProbe {

	private PollutionProbe() {
	}

	public static long carbonAround(Level level, BlockPos centre, int radius) {
		throw notWired();
	}

	public static long sulfurAround(Level level, BlockPos centre, int radius) {
		throw notWired();
	}

	private static UnsupportedOperationException notWired() {
		return new UnsupportedOperationException("Pollution of the Realms is not wired up on the Forge 1.20.1 port");
	}
}
