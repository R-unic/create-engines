package com.createengines.registry;

import static com.createengines.CreateEngines.REGISTRATE;

import com.createengines.CreateEngines;

/** What a Packed Engine, its item and its casings say about themselves. Part of {@link CELang}, which registers it. */
final class CEPackLang {

	private CEPackLang() {
	}

	static void register() {
		raw("goggles.pack.unpack", "Sneak and wrench: unpack to full size, %1$s x %2$s x %3$s blocks");
		raw("goggles.pack.help", "Right-click with an empty hand: how to use it");

		raw("pack.help.title", "%1$s size Packed Engine");
		raw("pack.help.shaft", "Shaft: out of the %1$s face");
		raw("pack.help.start", "Start: put a powered Starter or Heavy Starter against any side, pinion towards it");
		raw("pack.help.starter_fitted", "Start: the Starter against it needs power and a signal, and the engine needs fuel");
		raw("pack.help.running", "Running. If it stalls, runs dry or goes under water, its Starter has to crank it again");
		raw("pack.help.fuel.any", "Fuel: pipe it into any face, or pour it in with a bucket or Jerry Can");
		raw("pack.help.fuel.faces", "Fuel: pipe it into the %1$s face, or pour it in with a bucket or Jerry Can");
		raw("pack.help.fuel.unknown", "Fuel: pipe it in where the design's pipes reach the edge, or any face if none do");
		raw("pack.help.fluids", "Oil and coolant: pipe or pour into any face");
		raw("pack.help.redstone", "Redstone: put a Pack Controller against it, set what it controls on its dial, and power the controller");
		raw("value.pack_control", "Controls");
		raw("pack_control.throttle", "Throttle");
		raw("pack_control.governor", "Governor");
		raw("pack_control.fuel_cut", "Fuel Cut");
		raw("pack_control.compression_brake", "Compression Brake");
		raw("pack_control.exhaust_brake", "Exhaust Brake");
		raw("pack_control.turbo", "Turbo Wastegate");
		raw("pack_control.supercharger", "Supercharger Bypass");
		raw("pack_control.nitrous", "Nitrous");
		raw("goggles.pack_control", "Pack Controller: %1$s");
		raw("goggles.pack_control.no_pack", "Not against a running Packed Engine");
		raw("goggles.pack_control.none", "The engine has no such part");
		raw("goggles.pack_control.parts", "Parts: %1$s, signal %2$s");
		raw("pack.help.unpack",
			"Unpack: sneak and wrench it. It needs %1$s x %2$s x %3$s blocks, reaching away from you; hold a wrench on it to see where");
		raw("pack.help.parts", "No room? Break it, load it onto a Benchtop Designer and press Clear to get the parts back");

		raw("pack.help.service", "Wear: click a part with a Service Kit or a new part. No need to unpack it");
		raw("pack.help.look", "Goggles: look at a part of it to read that part");
		raw("pack.help.dials", "Settings: hold a wrench on a part and turn the wheel with Ctrl held; use the wrench for its next setting");
		raw("pack.dial", "%1$s: %2$s (Ctrl + wheel)");
		raw("pack.dial.more", "%1$s: %2$s (Ctrl + wheel, right-click for the next)");
		raw("goggles.pack.part", "In a %1$s size Packed Engine");
		raw("goggles.pack.service", "Needs service:");
		raw("goggles.pack.service.more", "and %1$s more");
		raw("pack.need.no_piston", "No piston");
		raw("pack.need.no_rod", "No connecting rod");
		raw("pack.service.done", "Serviced: nothing else needs work");
		raw("pack.service.left", "Serviced: %1$s more to do");
		raw("pack.service.nothing", "Nothing in this engine needs that");
		raw("pack.service.seized", "A seized piston has to be knocked out with a Service Kit first");
		raw("display_source.engine_service", "Engine Service List");
		raw("display.service.none", "Nothing needs service");

		raw("pack.preview.clear", "Sneak and wrench to unpack here: %1$s x %2$s x %3$s");
		raw("pack.preview.blocked", "Unpacking needs %1$s x %2$s x %3$s: clear the red blocks, or walk round to turn it");
		raw("pack.unpack.blocked.hint",
			"Hold the wrench on it to see the space. Walk round it to turn that space, or load it onto a Benchtop Designer and press Clear for the parts");

		raw("tooltip.pack.empty", "Holds no engine: a Benchtop Designer packs one");
		raw("tooltip.pack.size", "%1$s size, stands in %2$s, unpacks to %3$s blocks");
		raw("tooltip.pack.run", "Place it, give it fuel, and put a powered Starter against it");
		raw("tooltip.pack.unpack", "Sneak and wrench the placed engine to unpack it");
		raw("tooltip.pack_casing", "A Benchtop Designer packs an engine into this; unpacking gives it back");
	}

	private static void raw(String key, String value) {
		REGISTRATE.addRawLang(CreateEngines.MOD_ID + "." + key, value);
	}
}
