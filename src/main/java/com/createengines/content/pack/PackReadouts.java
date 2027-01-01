package com.createengines.content.pack;

import java.util.ArrayList;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.createengines.content.battery.BatteryBlockEntity;
import com.createengines.content.sump.SumpBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * The blocks inside a packed engine (benchtop designer, docs/ROADMAP-3.0.md) that are read from outside it: a Display Link against
 * any cell of the casing reads the oil sumps and batteries, and goggles on one of them in the miniature read it ({@link PackGoggles}).
 */
public final class PackReadouts {

	private PackReadouts() {
	}

	/** The sumps and batteries among {@code blocks}, which the pack has to tell its clients of as they move ({@link PackTanks}). */
	static List<BlockPos> of(Level design, List<BlockPos> blocks) {
		List<BlockPos> read = new ArrayList<>();
		for (BlockPos pos : blocks) {
			BlockEntity entity = design.getBlockEntity(pos);
			if (entity instanceof SumpBlockEntity || entity instanceof BatteryBlockEntity)
				read.add(pos);
		}
		return read;
	}

	/** The packed engine {@code source} is, as its own block or a cell of its casing; null for anything else. */
	public static @Nullable PackedEngineBlockEntity holder(@Nullable BlockEntity source) {
		return source instanceof PackedPartBlockEntity part ? part.holder()
			: source instanceof PackedEngineBlockEntity own ? own : null;
	}

	/**
	 * The blocks of {@code type} inside the packed engine that {@code source}, the pack's own block or a cell of its casing, stands
	 * for, on the server. Empty for any other block, and for a pack whose engine has not started.
	 */
	public static <T extends BlockEntity> List<T> behind(BlockEntity source, Class<T> type) {
		PackedEngineBlockEntity pack = holder(source);
		PackedEngine engine = pack == null ? null : pack.engine();
		return engine == null ? List.of() : engine.inside(type);
	}
}
