package com.createengines.content.pack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.jetbrains.annotations.Nullable;

import com.createengines.content.battery.BatteryBlockEntity;
import com.createengines.content.sump.SumpBlockEntity;
import com.createengines.content.sump.SumpLine;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * What a player reads off the oil sumps and batteries inside a packed engine (benchtop designer, docs/ROADMAP-3.0.md), which they
 * cannot aim at: the pack's goggles carry each block's own readout, and a Display Link against any cell of the casing reads them.
 */
public final class PackReadouts {

	private PackReadouts() {
	}

	/** The blocks of a design read this way, which the pack also has to tell its clients of as they move ({@link PackTanks}). */
	static List<BlockPos> of(Level design, List<BlockPos> blocks) {
		List<BlockPos> read = new ArrayList<>();
		for (BlockPos pos : blocks) {
			BlockEntity entity = design.getBlockEntity(pos);
			if (entity instanceof SumpBlockEntity || entity instanceof BatteryBlockEntity)
				read.add(pos);
		}
		return read;
	}

	/** Adds the goggle readout of every block of {@link #shown}. */
	static void goggles(List<Component> tooltip, Iterable<BlockEntity> entities, boolean sneaking) {
		for (BlockEntity entity : shown(entities))
			((IHaveGoggleInformation) entity).addToGoggleTooltip(tooltip, sneaking);
	}

	/**
	 * The blocks among {@code entities} whose readouts a pack's goggles carry, in order: one sump of each line, then one of
	 * each battery bank.
	 */
	public static List<BlockEntity> shown(Iterable<BlockEntity> entities) {
		List<SumpBlockEntity> sumps = new ArrayList<>();
		List<BatteryBlockEntity> batteries = new ArrayList<>();
		for (BlockEntity entity : entities)
			if (entity instanceof SumpBlockEntity sump)
				sumps.add(sump);
			else if (entity instanceof BatteryBlockEntity battery)
				batteries.add(battery);
		// A level lists them in no order of its own, and the lines must not change places between frames
		Comparator<BlockEntity> byPlace = Comparator.comparing(BlockEntity::getBlockPos);
		sumps.sort(byPlace);
		batteries.sort(byPlace);
		List<BlockEntity> shown = new ArrayList<>();
		Set<BlockPos> told = new HashSet<>();
		for (SumpBlockEntity sump : sumps) {
			if (told.contains(sump.getBlockPos()))
				continue;
			for (SumpBlockEntity member : SumpLine.of(sump))
				told.add(member.getBlockPos());
			shown.add(sump);
		}
		for (BatteryBlockEntity battery : batteries) {
			if (told.contains(battery.getBlockPos()))
				continue;
			for (BatteryBlockEntity member : battery.bank())
				told.add(member.getBlockPos());
			shown.add(battery);
		}
		return shown;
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
