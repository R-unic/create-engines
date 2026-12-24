package com.createengines.registry;

import static com.createengines.CreateEngines.REGISTRATE;

import com.createengines.CreateEngines;

/** The text of the Benchtop Designer's editor. Part of {@link CELang}, which registers it. */
final class CEDesignerLang {

	private CEDesignerLang() {
	}

	static void register() {
		raw("designer.empty", "Nothing stands on the designer");
		raw("designer.this_design", "This design");
		raw("designer.not_empty", "Clear the designer before loading onto it");
		raw("designer.load_what", "Hold a recorded Blueprint or a Packed Engine to load it");
		raw("designer.record_what", "Hold a Blueprint to record the engine into");
		raw("designer.missing", "You are missing what this takes:");
		raw("designer.printed", "Printed an Engine Plan");
		raw("designer.assembled", "Built the pack from its plan");
		raw("designer.dismantled", "Took the engine apart");
		raw("viewer.packing",
			"A Benchtop Designer packs an engine into a pack casing, or prints it as an Engine Plan for a sheet of paper. A Deployer holding the plan to a casing of its size starts the engine; Deployers holding the parts it asks for finish it. Parts must be new.");
		raw("plan.blank", "Holds no design");
		raw("plan.holds", "%1$s size engine, %2$s parts and a casing");
		raw("plan.more", "  and %1$s more kinds");
		raw("assembly.next", "Next: %1$s");
		raw("assembly.fitted", "%1$s of %2$s parts fitted");
		status();
		screen();
	}

	/** Why what stands on the designer would not pack, short enough for the panel. */
	private static void status() {
		raw("designer.status.none", "Ready to pack");
		raw("designer.status.no_engine", "No working engine yet");
		raw("designer.status.several_engines", "More than one engine: pack each alone");
		raw("designer.status.coupled_lines", "Two crank lines are coupled: pack each alone");
		raw("designer.status.refused_blocks", "The marked blocks cannot be packed");
		raw("designer.status.loose_blocks", "The marked blocks belong to no engine");
	}

	private static void screen() {
		raw("designer.screen.layer", "Layer %1$s");
		raw("designer.screen.layer_down", "Layer -");
		raw("designer.screen.layer_up", "Layer +");
		raw("designer.screen.pack", "Pack");
		raw("designer.screen.load", "Load");
		raw("designer.screen.record", "Record");
		raw("designer.screen.clear", "Clear");
		raw("designer.screen.print", "Print plan");
		raw("designer.screen.empty", "Place parts on the floor of the grid");
		raw("designer.screen.too_big", "Too big to pack at this size");
		raw("designer.screen.cylinders", "Cylinders: %1$s");
		raw("designer.screen.casing", "Casing: %1$s blocks");
		raw("designer.screen.torque", "%1$s SU per RPM at %2$s RPM");
		raw("designer.screen.power", "%1$s SU at %2$s RPM");
		raw("designer.screen.measuring", "Measuring the engine...");
		raw("designer.screen.no_fuel", "Pour fuel into a head to see its figures");
		raw("designer.screen.no_power", "Makes no power: check its timing and feed");
		raw("designer.screen.help",
			"Left click places or uses what you hold. Right click takes a block, with shift a part. Middle click or R turns a block. Drag to look around, wheel to zoom, shift and wheel to change layer.");
	}

	private static void raw(String key, String value) {
		REGISTRATE.addRawLang(CreateEngines.MOD_ID + "." + key, value);
	}
}
