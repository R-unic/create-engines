package com.createengines.client.bench;

import com.createengines.registry.CEMenus;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/** Binds the Engine Bench's menu to its screen. */
public final class BenchScreens {

	private BenchScreens() {
	}

	public static void register(IEventBus modEventBus) {
		modEventBus.addListener(BenchScreens::bind);
	}

	private static void bind(RegisterMenuScreensEvent event) {
		event.register(CEMenus.ENGINE_BENCH.get(), EngineBenchScreen::new);
	}
}
