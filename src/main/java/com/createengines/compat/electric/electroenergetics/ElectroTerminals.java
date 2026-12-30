package com.createengines.compat.electric.electroenergetics;

import java.util.Map;

import com.createengines.CreateEngines;
import com.createengines.registry.CEBlocks;
import com.george_vi.electroenergetics.devices.device.SimulatedDeviceType;

import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

/**
 * The Create: Electro Energetics devices behind the Battery and the Alternator, registered only where that mod is installed,
 * and the places its wires clip on.
 */
@EventBusSubscriber(modid = CreateEngines.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public class ElectroTerminals {

	private static final String MOD = "electroenergetics";

	// No signature here may name a type of the other mod: the annotation scan reads them all, installed or not
	@SubscribeEvent
	public static void register(RegisterEvent event) {
		if (ModList.get()
			.isLoaded(MOD))
			Devices.register(event);
	}

	/** Apart, so that nothing of the other mod is loaded where it is not installed. */
	public static final class Devices {

		private static SimulatedDeviceType<TerminalDevice> battery;
		private static SimulatedDeviceType<TerminalDevice> alternator;

		@SuppressWarnings("unchecked")
		private static void register(RegisterEvent event) {
			ResourceKey<net.minecraft.core.Registry<SimulatedDeviceType<?>>> key =
				ResourceKey.createRegistryKey(ResourceLocation.fromNamespaceAndPath(MOD, "simulated_device_type"));
			event.register(key, helper -> {
				battery = type("battery_terminals");
				alternator = type("alternator_terminals");
				helper.register(battery.id(), battery);
				helper.register(alternator.id(), alternator);
			});
		}

		private static SimulatedDeviceType<TerminalDevice> type(String name) {
			return new SimulatedDeviceType<>(CreateEngines.asResource(name),
				(self, level, pos, devices) -> new TerminalDevice(level, pos, devices, self));
		}

		public static SimulatedDeviceType<TerminalDevice> battery() {
			return battery;
		}

		public static SimulatedDeviceType<TerminalDevice> alternator() {
			return alternator;
		}
	}

	/** Node positions are within the block. A Battery's posts on its lid, the brass one first and positive. */
	public static Map<Integer, Vec3> batteryNodes() {
		return Map.of(0, new Vec3(5.25 / 16, 15.5 / 16, 7.25 / 16), 1, new Vec3(10.75 / 16, 15.5 / 16, 7.25 / 16));
	}

	/** On the Alternator's top, or on its north side when the shaft stands upright. */
	public static Map<Integer, Vec3> alternatorNodes(BlockState state) {
		return switch (state.getValue(BlockStateProperties.AXIS)) {
			case X -> Map.of(0, new Vec3(.5, 15 / 16.0, 5 / 16.0), 1, new Vec3(.5, 15 / 16.0, 11 / 16.0));
			case Z -> Map.of(0, new Vec3(5 / 16.0, 15 / 16.0, .5), 1, new Vec3(11 / 16.0, 15 / 16.0, .5));
			case Y -> Map.of(0, new Vec3(5 / 16.0, .5, 2 / 16.0), 1, new Vec3(11 / 16.0, .5, 2 / 16.0));
		};
	}
}
