package com.createengines.client.bench;

import com.createengines.registry.CEMenus;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Binds the Engine Bench's menu to its screen. Forge 1.20.1 has no event for it: it is done in client setup. */
public final class BenchScreens {

	private BenchScreens() {
	}

	public static void register(IEventBus modEventBus) {
		modEventBus.addListener(BenchScreens::bind);
	}

	private static void bind(FMLClientSetupEvent event) {
		event.enqueueWork(() -> MenuScreens.register(CEMenus.ENGINE_BENCH.get(), EngineBenchScreen::new));
	}
}
