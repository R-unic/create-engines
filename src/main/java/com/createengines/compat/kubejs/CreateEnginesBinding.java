package com.createengines.compat.kubejs;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.createengines.api.EngineApi;
import com.createengines.api.EngineView;
import com.createengines.api.FiringStep;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/**
 * The {@code CreateEngines} global in scripts: {@code CreateEngines.engineAt(level, pos)} gives a read-only look at the engine
 * a block belongs to (its {@code status()}, {@code rpm()}, {@code temperature()} and the rest of {@link EngineView}), or
 * {@code null} if the block is not part of a built engine. It changes nothing.
 */
public final class CreateEnginesBinding {

	private CreateEnginesBinding() {
	}

	public static @Nullable EngineView engineAt(Level level, BlockPos pos) {
		return EngineApi.viewAt(level, pos)
			.orElse(null);
	}

	/**
	 * The firings of one cycle of that engine in order, each with its {@code angle()}, {@code cylinder()} and the rest of
	 * {@link FiringStep}; empty if there is no engine there or nothing in it is timed.
	 */
	public static List<FiringStep> firingOrder(Level level, BlockPos pos) {
		return EngineApi.firingOrder(level, pos);
	}
}
