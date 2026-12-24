package com.createengines.registry;

import com.createengines.CreateEngines;
import com.createengines.content.pack.bench.EngineBenchMenu;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The mod's menus: the screens that hold slots. Their screens are bound on the client, so that a server never names one. */
public final class CEMenus {

	private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, CreateEngines.MOD_ID);

	public static final DeferredHolder<MenuType<?>, MenuType<EngineBenchMenu>> ENGINE_BENCH = MENUS.register("engine_bench",
		() -> IMenuTypeExtension.create((id, inventory, buffer) -> EngineBenchMenu.client(CEMenus.ENGINE_BENCH.get(), id, inventory,
			buffer.readBlockPos())));

	public static void register(IEventBus modEventBus) {
		MENUS.register(modEventBus);
	}

	private CEMenus() {
	}
}
