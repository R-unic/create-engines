package com.createengines.client.designer;

import com.createengines.registry.CEMenus;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/** Binds the Benchtop Designer's menu to its screen. */
public final class DesignerScreens {

	private DesignerScreens() {
	}

	public static void register(IEventBus modEventBus) {
		modEventBus.addListener(DesignerScreens::bind);
	}

	private static void bind(RegisterMenuScreensEvent event) {
		event.register(CEMenus.BENCHTOP_DESIGNER.get(), BenchtopDesignerScreen::new);
	}
}
