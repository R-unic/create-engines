package com.createengines.content.display;

import java.util.List;

import com.createengines.content.pack.EngineStats;
import com.createengines.content.pack.PackNeed;
import com.createengines.registry.CELang;
import com.simibubi.create.api.behaviour.display.DisplaySource;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkContext;
import com.simibubi.create.content.redstone.displayLink.target.DisplayTargetStats;

import net.minecraft.network.chat.MutableComponent;

/**
 * What wants servicing on an engine, one kind of part to a line and failures first, set against a crankshaft block or any cell
 * of a packed engine: "Rod thrown", "Piston 42% worn", "2 x Gasket blown". For a board that says when to get the kit out.
 */
public class EngineServiceDisplaySource extends DisplaySource {

	@Override
	public List<MutableComponent> provideText(DisplayLinkContext context, DisplayTargetStats stats) {
		List<PackNeed> needs = EngineStats.needs(context.level(), context.getSourcePos());
		if (needs == null)
			return List.of(CELang.translate("display.engine.none")
				.component());
		if (needs.isEmpty())
			return List.of(CELang.translate("display.service.none")
				.component());
		return PackNeed.lines(needs, false);
	}

	@Override
	public int getPassiveRefreshTicks() {
		return EngineReadout.REFRESH_TICKS;
	}
}
