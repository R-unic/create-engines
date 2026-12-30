package com.createengines.content.pack;

import org.jetbrains.annotations.Nullable;

import com.createengines.content.blackbox.BlackBoxBlockEntity;
import com.createengines.engine.EngineSummary;

import net.createmod.catnip.levelWrappers.SchematicLevel;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * The lamps and gauges of a packed engine's miniature. Nothing in a miniature ticks or is synced, so the client hands each
 * one what the pack's own summary says of the engine.
 */
final class PackGauges {

	private PackGauges() {
	}

	/** One client tick of every gauge drawn in {@code miniature}. */
	static void animate(SchematicLevel miniature, @Nullable EngineSummary summary) {
		if (summary == null)
			return;
		for (BlockEntity entity : miniature.getBlockEntities())
			if (entity instanceof BlackBoxBlockEntity box)
				box.show(summary.state());
	}
}
