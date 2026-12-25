package com.createengines.content.display;

import com.createengines.api.EngineApi;
import com.createengines.engine.EngineSummary;
import com.createengines.engine.FiringWords;
import com.createengines.registry.CELang;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkContext;
import com.simibubi.create.content.redstone.displayLink.source.SingleLineDisplaySource;
import com.simibubi.create.content.redstone.displayLink.target.DisplayTargetStats;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * The firing order on one line ("1-3-4-2"), cylinders numbered as {@link com.createengines.api.FiringStep} numbers them, for
 * a display board or a row of nixie tubes. A crankshaft that is not a built engine says "No engine", and an engine with no
 * cylinder timed shows a dash.
 */
public class EngineFiringOrderDisplaySource extends SingleLineDisplaySource {

	@Override
	protected MutableComponent provideLine(DisplayLinkContext context, DisplayTargetStats stats) {
		EngineSummary engine = EngineReadout.summary(context);
		EngineReadout.noteDisplayed(context, engine);
		if (engine == null)
			return CELang.translate("display.engine.none")
				.component();
		String order = FiringWords.sequence(EngineApi.firingOrder(context.level(), context.getSourcePos()));
		return Component.literal(order.isEmpty() ? "-" : order);
	}

	@Override
	protected boolean allowsLabeling(DisplayLinkContext context) {
		return true;
	}

	@Override
	public int getPassiveRefreshTicks() {
		return EngineReadout.REFRESH_TICKS;
	}
}
