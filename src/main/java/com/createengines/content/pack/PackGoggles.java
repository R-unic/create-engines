package com.createengines.content.pack;

import java.util.ArrayList;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.createengines.content.GoggleLines;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.content.rotor.RotorHousingBlockEntity;
import com.createengines.engine.EngineSummary;
import com.createengines.registry.CEDataMaps;
import com.createengines.registry.CELang;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * A pack's goggles, read as a full engine's are: looking at a part of the miniature gives that part's own readout, and
 * anywhere else gives the pack's, which lists what wants servicing.
 */
final class PackGoggles {

	/** Most lines of the service list in a pack's readout, which has to fit the screen. */
	private static final int MOST = 5;

	private PackGoggles() {
	}

	/**
	 * The readout of the block of {@code view} at {@code cell}; false, adding nothing, if it has none of its own. A crankshaft's
	 * is the engine's, which the pack's own readout already gives, so it is left to that.
	 */
	static boolean part(PackView view, PackSize size, @Nullable BlockPos cell, List<Component> tooltip, boolean sneaking) {
		if (cell == null)
			return false;
		BlockEntity entity = view.level()
			.getBlockEntity(cell);
		if (!(entity instanceof IHaveGoggleInformation readout)
			|| entity instanceof CrankshaftBlockEntity && !(entity instanceof RotorHousingBlockEntity))
			return false;
		List<Component> lines = new ArrayList<>();
		if (!readout.addToGoggleTooltip(lines, sneaking) || lines.isEmpty())
			return false;
		tooltip.addAll(lines);
		GoggleLines.add(CELang.translate("goggles.pack.part", BenchtopDesigner.sizeName(size))
			.style(ChatFormatting.DARK_GRAY), tooltip, 1);
		return true;
	}

	/** The pack's own readout: its size, its engine, what wants servicing and what its sumps and batteries hold. */
	static void whole(PackedEngineBlockEntity pack, @Nullable PackView view, List<Component> tooltip, boolean sneaking) {
		CELang.translate("goggles.pack", BenchtopDesigner.sizeName(pack.size()))
			.forGoggles(tooltip);
		PackSize.Figures figures = CEDataMaps.packFigures(pack.size());
		GoggleLines.add(CELang.translate("goggles.pack.figures", Math.round(figures.output() * 100), Math.round((figures.fuel() - 1) * 100),
			Math.round(figures.cooling() * 100))
			.style(ChatFormatting.GRAY), tooltip, 1);
		EngineSummary summary = pack.summary();
		if (pack.refused())
			GoggleLines.add(CELang.translate("goggles.pack.refused")
				.style(ChatFormatting.RED), tooltip, 1);
		else if (summary != null) {
			CrankshaftBlockEntity.addEngineTooltip(tooltip, summary, sneaking);
			if (!summary.state()
				.turning())
				GoggleLines.add(CELang.translate("goggles.pack.stopped")
					.style(ChatFormatting.GOLD), tooltip, 1);
		}
		needs(pack.needs(), tooltip);
		if (view != null)
			PackReadouts.goggles(tooltip, view.level()
				.getBlockEntities(), sneaking);
	}

	/** What wants servicing, worst first. */
	private static void needs(List<PackNeed> needs, List<Component> tooltip) {
		if (needs.isEmpty())
			return;
		GoggleLines.add(CELang.translate("goggles.pack.service")
			.style(ChatFormatting.GOLD), tooltip, 1);
		List<MutableComponent> lines = PackNeed.lines(needs, true);
		for (int i = 0; i < Math.min(lines.size(), MOST); i++)
			GoggleLines.add(CELang.builder()
				.add(lines.get(i))
				.style(ChatFormatting.GRAY), tooltip, 2);
		if (lines.size() > MOST)
			GoggleLines.add(CELang.translate("goggles.pack.service.more", lines.size() - MOST)
				.style(ChatFormatting.DARK_GRAY), tooltip, 2);
	}
}
