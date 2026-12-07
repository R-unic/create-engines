package com.createengines.compat.pollution;

import com.createengines.engine.sim.IntakeAir;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/** Pollution of the Realms is not wired up on the port yet: every answer is the main build's for a game without it. */
public final class PollutionCompat {

	public static final String MOD_ID = "adpother";

	private PollutionCompat() {
	}

	public static boolean active() {
		return false;
	}

	public static boolean installed() {
		return false;
	}

	public static boolean pollutedIntake() {
		return false;
	}

	public static long dirtiestAir() {
		return IntakeAir.DEFAULT_FULL;
	}

	public static long gasAtMouth(Level level, BlockPos opening) {
		return 0;
	}

	public static void release(Level level, BlockPos outlet, int carbon, int sulfur) {
	}
}
