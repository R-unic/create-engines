package com.createengines.compat.pollution;

import java.util.function.ToLongFunction;

import javax.annotation.Nullable;

import com.createengines.config.CEConfig;
import com.createengines.engine.sim.IntakeAir;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/**
 * Pollution of the Realms is not wired up on the port yet: every answer is the main build's for a game without it. The
 * GameTests' stand-in for the gas in the air is kept, read the same way as on the main build, so the intake tests run.
 */
public final class PollutionCompat {

	public static final String MOD_ID = "adpother";

	/** Stands in for the gas in the air when a GameTest runs without the pollution mod; null in a running game. */
	private static volatile @Nullable ToLongFunction<BlockPos> standIn;

	private PollutionCompat() {
	}

	/** For GameTests only: the steps of gas round a mouth, in place of the mod's own, or null to go back to the mod. */
	public static void standInForTests(@Nullable ToLongFunction<BlockPos> held) {
		standIn = held;
	}

	public static boolean active() {
		return false;
	}

	public static boolean installed() {
		return false;
	}

	public static boolean pollutedIntake() {
		return CEConfig.POLLUTED_INTAKE.get() && standIn != null;
	}

	/** The steps of gas that count as the dirtiest air: the area cap where the server sets one, so one number is not two. */
	public static long dirtiestAir() {
		int cap = CEConfig.POLLUTION_AREA_CAP.get();
		return cap > 0 ? cap : IntakeAir.DEFAULT_FULL;
	}

	public static long gasAtMouth(Level level, BlockPos opening) {
		if (!(level instanceof ServerLevel))
			return 0;
		ToLongFunction<BlockPos> test = standIn;
		return test != null ? test.applyAsLong(opening) : 0;
	}

	public static void release(Level level, BlockPos outlet, int carbon, int sulfur) {
	}

	/** A Flare Stack's gas into the air above it: nothing on the port, as {@link #release}. */
	public static void releaseAbove(Level level, BlockPos stack, int carbon, int sulfur) {
	}
}
