package com.createengines.registry;

import static com.createengines.CreateEngines.REGISTRATE;

import com.createengines.CreateEngines;

/** The text of the Engine Bench's editor. Part of {@link CELang}, which registers it. */
final class CEBenchLang {

	private CEBenchLang() {
	}

	static void register() {
		raw("bench.empty", "Nothing stands on the bench");
		raw("bench.this_design", "This design");
		raw("bench.not_empty", "Clear the bench before loading onto it");
		raw("bench.load_what", "Hold a recorded Blueprint or a Packed Engine to load it");
		raw("bench.record_what", "Hold a Blueprint to record the engine into");
		status();
		screen();
	}

	/** Why what stands on the bench would not pack, short enough for the panel. */
	private static void status() {
		raw("bench.status.none", "Ready to pack");
		raw("bench.status.no_engine", "No working engine yet");
		raw("bench.status.several_engines", "More than one engine: pack each alone");
		raw("bench.status.coupled_lines", "Two crank lines are coupled: pack each alone");
		raw("bench.status.refused_blocks", "The marked blocks cannot be packed");
		raw("bench.status.loose_blocks", "The marked blocks belong to no engine");
	}

	private static void screen() {
		raw("bench.screen.layer", "Layer %1$s");
		raw("bench.screen.layer_down", "Layer -");
		raw("bench.screen.layer_up", "Layer +");
		raw("bench.screen.pack", "Pack");
		raw("bench.screen.load", "Load");
		raw("bench.screen.record", "Record");
		raw("bench.screen.clear", "Clear");
		raw("bench.screen.empty", "Place parts on the floor of the grid");
		raw("bench.screen.too_big", "Too big to pack at this size");
		raw("bench.screen.cylinders", "Cylinders: %1$s");
		raw("bench.screen.casing", "Casing: %1$s blocks");
		raw("bench.screen.torque", "%1$s SU per RPM at %2$s RPM");
		raw("bench.screen.power", "%1$s SU at %2$s RPM");
		raw("bench.screen.measuring", "Measuring the engine...");
		raw("bench.screen.no_fuel", "Pour fuel into a head to see its figures");
		raw("bench.screen.no_power", "Makes no power: check its timing and feed");
		raw("bench.screen.help",
			"Left click places or uses what you hold. Right click takes a block, with shift a part. Middle click or R turns a block. Drag to look around, wheel to zoom, shift and wheel to change layer.");
	}

	private static void raw(String key, String value) {
		REGISTRATE.addRawLang(CreateEngines.MOD_ID + "." + key, value);
	}
}
