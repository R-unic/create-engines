package com.createengines.api;

import java.util.List;
import java.util.Optional;

import com.createengines.engine.ApiBridge;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/**
 * The public, read-only way to ask about an engine. <b>Frozen</b> at API 1.0 (see {@link ApiVersion}): nothing here is removed or changed before the next major version, and additions are minor versions.
 * under its own version. Nothing here changes an engine.
 */
public final class EngineApi {

	private EngineApi() {
	}

	/**
	 * The engine that the block at {@code pos} belongs to (any block of it: a crankshaft, cylinder, head or starter), or
	 * empty if it is not part of a built engine or the engine has not reported yet.
	 */
	public static Optional<EngineView> viewAt(Level level, BlockPos pos) {
		return ApiBridge.viewAt(level, pos);
	}

	/**
	 * <b>Added in API 2.0.</b> The firings of one 720 degree cycle of the engine the block at {@code pos} belongs to, in the
	 * order they happen: the cylinders a camshaft times and the rotors. Empty if the block is not part of a built engine, the
	 * engine has not reported yet, nothing is timed, or {@code level} is on the client. The list cannot be changed.
	 */
	public static List<FiringStep> firingOrder(Level level, BlockPos pos) {
		return ApiBridge.firingOrder(level, pos);
	}

	/**
	 * <b>Added in API 1.5.</b> The angle, in degrees from 0 up to 360, at which the mod itself draws the crankshaft block at
	 * {@code pos} at {@code renderTime} (the partial tick plus the game time, as a block entity renderer or visual has it): the
	 * engine's turning, the block's throw angle, the shaft phase and a throw's surge. An addon's pistons and linkages that
	 * turn by this stay in step with the mod's own parts, including a phase lead between two cranks. For the client; nothing
	 * is allocated. {@link Float#NaN} if there is no crankshaft block at {@code pos}.
	 */
	public static float crankAngle(Level level, BlockPos pos, float renderTime) {
		return ApiBridge.crankAngle(level, pos, renderTime);
	}

	/**
	 * <b>Added in API 1.5.</b> Which way the crankshaft block at {@code pos} turns: 1 the way the angle from
	 * {@link #crankAngle} grows, -1 the other way, 0 standing still or if there is no crankshaft block there.
	 */
	public static int crankDirection(Level level, BlockPos pos) {
		return ApiBridge.crankDirection(level, pos);
	}
}
