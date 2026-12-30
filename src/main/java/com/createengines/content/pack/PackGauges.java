package com.createengines.content.pack;

import org.jetbrains.annotations.Nullable;

import com.createengines.content.airflow.CarburetorBlockEntity;
import com.createengines.content.blackbox.BlackBoxBlockEntity;
import com.createengines.content.sump.SumpBlockEntity;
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
		// How full it breathes is not sent for a pack, so the lever follows the load on it
		float load = summary.availableTorque() > 0 ? summary.loadTorque() / summary.availableTorque() : 0;
		for (BlockEntity entity : miniature.getBlockEntities())
			if (entity instanceof BlackBoxBlockEntity box)
				box.show(summary.state());
			else if (entity instanceof SumpBlockEntity sump) {
				sump.show(summary);
				sump.easeOil();
			} else if (entity instanceof CarburetorBlockEntity carburetor) {
				carburetor.show(summary.rpm(), 0.25f + 0.75f * load);
				carburetor.animate();
			}
	}
}
