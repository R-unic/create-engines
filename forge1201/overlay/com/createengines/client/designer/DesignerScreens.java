package com.createengines.client.designer;

import com.createengines.registry.CEMenus;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Binds the Benchtop Designer's menu to its screen. Forge 1.20.1 has no event for it: it is done in client setup. */
public final class DesignerScreens {

	private DesignerScreens() {
	}

	public static void register(IEventBus modEventBus) {
		modEventBus.addListener(DesignerScreens::bind);
	}

	private static void bind(FMLClientSetupEvent event) {
		event.enqueueWork(() -> MenuScreens.register(CEMenus.BENCHTOP_DESIGNER.get(), BenchtopDesignerScreen::new));
	}
}
