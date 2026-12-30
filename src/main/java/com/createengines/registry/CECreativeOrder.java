package com.createengines.registry;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The order the creative tab lists items in: grouped by what they are for, not by the order they were registered in.
 * An item with no place here (a new one) goes after every listed one in registration order, so it is never lost, and a
 * game test fails until it is given a place. Each section is drawn under its own header, and each family inside it starts a
 * row of its own ({@link CreativeSectionLayout}).
 */
public final class CECreativeOrder {

	/**
	 * One titled block of the tab. The key names its title, {@code itemGroup.create_engines.section.<key>}. A row is a family
	 * of items that starts a new line of the grid.
	 */
	public record Section(String key, List<List<String>> rows) {

		/** Every item of the section, row after row. */
		public List<String> items() {
			return rows.stream()
				.flatMap(List::stream)
				.toList();
		}
	}

	/** Registry paths, section by section and row by row, as the tab draws them. */
	private static final List<Section> SECTIONS = List.of(
		// The engine itself: the bottom end and flywheels, then the top end
		section("engine",
			row("crankshaft", "crank_throw", "light_crank_throw", "heavy_crank_throw", "balanced_crank_throw", "cast_flywheel",
				"dual_mass_flywheel"),
			row("cylinder", "precision_cylinder", "ported_cylinder", "precision_ported_cylinder", "cylinder_head",
				"precision_cylinder_head", "rotor_housing", "cam_lobe", "camshaft")),

		// Parts fitted into it
		section("parts",
			row("piston", "forged_piston", "low_compression_piston", "high_compression_piston", "piston_ring", "connecting_rod",
				"light_connecting_rod", "heavy_connecting_rod", "split_pin"),
			row("rotor", "lightweight_rotor", "low_compression_rotor", "high_compression_rotor", "precision_rotor", "apex_seals"),
			row("stock_gasket", "rubber_gasket", "cardboard_gasket", "copper_gasket"),
			row("spark_plug", "ignition_coil", "plasma_injection_system", "fuel_injector", "precision_injector", "injector_assist"),
			row("engine_scrap", "engine_wreckage", "scrapped_head")),

		// Air on its way into the engine
		section("airflow",
			row("air_intake", "air_filter", "intake_manifold", "hi_flow_intake_manifold", "carburetor", "throttle",
				"butterfly_valve", "maf_sensor"),
			row("turbocharger", "variable_turbocharger", "supercharger", "variable_supercharger", "intercooler")),

		// What leaves it: the exhaust, then the brakes, the heat and the oil
		section("exhaust",
			row("exhaust_manifold", "hi_flow_exhaust_manifold", "exhaust_outlet", "muffler", "soot_trap", "rain_cap", "flare_stack"),
			row("compression_brake", "brake_rocker", "exhaust_brake", "radiator", "heat_exchanger", "sump", "oil_filter")),

		// Fuel: the fuels in buckets, the other fluids, the refinery and what comes out of it
		section("fuel",
			row("gasoline_bucket", "diesel_bucket", "kerosene_bucket", "ethanol_bucket", "methanol_bucket", "plant_oil_bucket",
				"glycerin_bucket", "wood_liquor_bucket", "sugar_mash_bucket"),
			row("jerry_can", "nitre_solution_bucket", "nitrous_oxide_bucket", "engine_oil_bucket", "used_oil_bucket",
				"coolant_bucket"),
			row("reboiler", "column_section", "catalyst_section", "condenser", "compression_condenser", "nitrous_vaporiser",
				"compost_cake", "nitre", "soot")),

		// Starting and electrics, then governing and the driveline
		section("power",
			row("starter", "heavy_starter", "alternator", "dry_cell", "battery", "large_battery"),
			row("governor", "variable_governor", "transmission", "differential", "torsen_differential", "center_differential",
				"summing_differential")),

		// Instruments and service, then design, then Engine Packs
		section("tools",
			row("timing_tool", "headphones", "dyno", "black_box", "service_kit", "creative_service_kit", "maker_plate"),
			row("blueprint", "framed_blueprint", "bank_builder", "benchtop_designer", "engine_plan"),
			row("half_pack_casing", "quarter_pack_casing", "eighth_pack_casing", "engine_assembly", "packed_engine",
				"pack_controller")),

		// Decoration. The encased shafts and cogwheels have no item of their own, but keep a place in case one gets one
		section("casings",
			row("engine_casing", "engine_louvred_casing", "engine_riveted_casing", "engine_window_casing"),
			row("engine_cased_shaft", "engine_louvred_cased_shaft", "engine_riveted_cased_shaft", "engine_window_cased_shaft"),
			row("engine_cased_cogwheel", "engine_louvred_cased_cogwheel", "engine_riveted_cased_cogwheel",
				"engine_window_cased_cogwheel"),
			row("engine_cased_large_cogwheel", "engine_louvred_cased_large_cogwheel", "engine_riveted_cased_large_cogwheel",
				"engine_window_cased_large_cogwheel")));

	/** The section of an item with no place: it has a header of its own, after every other. */
	public static final String OTHER = "other";

	private static final List<String> ORDER = SECTIONS.stream()
		.flatMap(section -> section.items()
			.stream())
		.toList();

	private static final Map<String, Integer> RANK = new HashMap<>();

	/** For each listed path, its row counted through every section. */
	private static final Map<String, Integer> LINE = new HashMap<>();

	/** How many rows are declared, so also the row of every item with no place. */
	private static final int LINES;

	static {
		for (int i = 0; i < ORDER.size(); i++)
			RANK.put(ORDER.get(i), i);
		int line = 0;
		for (Section section : SECTIONS)
			for (List<String> row : section.rows()) {
				for (String path : row)
					LINE.put(path, line);
				line++;
			}
		LINES = line;
	}

	private CECreativeOrder() {
	}

	@SafeVarargs
	private static Section section(String key, List<String>... rows) {
		return new Section(key, List.of(rows));
	}

	private static List<String> row(String... items) {
		return List.of(items);
	}

	/** Every section, in the order the tab draws them; {@link #OTHER} is not among them. */
	public static List<Section> sections() {
		return SECTIONS;
	}

	/** Which section a registry path is in, as an index into {@link #sections()}, or one past the last for {@link #OTHER}. */
	public static int sectionOf(String path) {
		for (int i = 0; i < SECTIONS.size(); i++)
			if (SECTIONS.get(i)
				.items()
				.contains(path))
				return i;
		return SECTIONS.size();
	}

	/** The title key of the section at this index, as {@link #sectionOf} numbers them. */
	public static String titleKey(int section) {
		return "itemGroup.create_engines.section." + (section < SECTIONS.size() ? SECTIONS.get(section)
			.key() : OTHER);
	}

	/** The place of a registry path in the tab, or past every listed one if it has none. */
	public static int rank(String path) {
		return RANK.getOrDefault(path, ORDER.size());
	}

	/** Which declared row a registry path is in; every item with no place shares the one after the last. */
	public static int lineOf(String path) {
		return LINE.getOrDefault(path, LINES);
	}

	public static boolean isPlaced(String path) {
		return RANK.containsKey(path);
	}

	static List<String> order() {
		return ORDER;
	}
}
