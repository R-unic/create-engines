package com.createengines.content.display;

import java.util.List;

import com.createengines.content.pack.PackReadouts;
import com.createengines.content.sump.SumpBlockEntity;
import com.createengines.content.sump.SumpLine;
import com.createengines.registry.CELang;
import com.simibubi.create.api.behaviour.display.DisplaySource;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkContext;
import com.simibubi.create.content.redstone.displayLink.target.DisplayTargetStats;

import net.minecraft.network.chat.MutableComponent;

/**
 * A Display Link set against an oil sump: what is in each of its four tanks, in millibuckets, one tank to a line. Pans joined
 * in a row are read as one. Set against a packed engine, it reads the sumps inside, added up.
 */
public class SumpDisplaySource extends DisplaySource {

	@Override
	public List<MutableComponent> provideText(DisplayLinkContext context, DisplayTargetStats stats) {
		List<SumpBlockEntity> pans = context.getSourceBlockEntity() instanceof SumpBlockEntity sump ? SumpLine.of(sump)
			: PackReadouts.behind(context.getSourceBlockEntity(), SumpBlockEntity.class);
		if (pans.isEmpty())
			return List.of();
		int oil = 0, used = 0, coolant = 0, pilot = 0;
		for (SumpBlockEntity pan : pans) {
			oil += pan.tank()
				.getFluidAmount();
			used += pan.usedTank()
				.getFluidAmount();
			coolant += pan.coolantTank()
				.getFluidAmount();
			pilot += pan.pilotTank()
				.getFluidAmount();
		}
		return List.of(CELang.translate("display.sump.oil", oil)
			.component(),
			CELang.translate("display.sump.used", used)
				.component(),
			CELang.translate("display.sump.coolant", coolant)
				.component(),
			CELang.translate("display.sump.pilot", pilot)
				.component());
	}

	@Override
	public int getPassiveRefreshTicks() {
		return EngineReadout.REFRESH_TICKS;
	}
}
