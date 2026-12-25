package com.createengines.content.pack;

import java.util.ArrayList;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.createengines.content.turbo.TurbochargerBlockEntity;
import com.createengines.engine.TurboStatus;

import net.createmod.catnip.levelWrappers.SchematicLevel;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * The turbos of a packed engine's design. Their wheels turn by ticking, which nothing in a design level does, so the server sends
 * how fast the fastest of them spins and the client turns the ones it draws by that.
 */
final class PackTurbos {

	/** The change in spool that is worth telling the client of. */
	private static final float NOTICED = 0.1f;

	private final SchematicLevel level;
	private final List<TurbochargerBlockEntity> turbos = new ArrayList<>();

	private PackTurbos(SchematicLevel level) {
		this.level = level;
		for (BlockEntity entity : level.getBlockEntities())
			if (entity instanceof TurbochargerBlockEntity turbo)
				turbos.add(turbo);
	}

	/** The turbos of {@code level}: {@code last}, when that is what it holds. */
	static PackTurbos of(@Nullable PackTurbos last, SchematicLevel level) {
		return last != null && last.level == level ? last : new PackTurbos(level);
	}

	/** How fast the fastest wheel spins, as {@link TurboStatus#spool} counts it; 0 with none. */
	float spool() {
		float most = 0;
		for (TurbochargerBlockEntity turbo : turbos) {
			TurboStatus status = turbo.status();
			if (status != null)
				most = Math.max(most, status.spool());
		}
		return most;
	}

	/** Whether a client told {@code sent} would show a wheel plainly wrong at {@code now}. */
	static boolean differs(float now, float sent) {
		return Math.abs(now - sent) >= NOTICED || (now < 0.02f) != (sent < 0.02f);
	}

	/** One client tick of every wheel. */
	void turn(float spool) {
		for (TurbochargerBlockEntity turbo : turbos)
			turbo.turnWheel(spool);
	}
}
