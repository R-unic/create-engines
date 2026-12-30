package com.createengines.content;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** The recycling recipes that ship: the bands of wear leave no gap, more wear never gives more, and nothing returns more than it cost. */
class RecyclingRecipesTest {

	private static final Path RECIPES = Path.of("src/main/resources/data/create_engines/recipe/crushing/recycle");
	private static final String[] BANDS = { "new", "light", "heavy", "spent" };

	/**
	 * What one of each part is made of, as metal in nuggets: an ingot or a sheet is 9 and an andesite alloy 2. Parts of parts (precision
	 * mechanisms, electron tubes, casings, crank throws) are left out or counted low, so these are floors.
	 */
	private static final Map<String, Map<String, Double>> COSTS = Map.ofEntries(
		cost("piston", "iron", 13.5),
		cost("forged_piston", "iron", 13.5, "brass", 4.5, "gold", 4.5),
		cost("high_compression_piston", "iron", 22.5, "brass", 4.5, "gold", 4.5),
		cost("low_compression_piston", "iron", 13.5, "brass", 4.5, "gold", 4.5),
		cost("connecting_rod", "iron", 6),
		cost("light_connecting_rod", "iron", 1, "brass", 5),
		cost("heavy_connecting_rod", "iron", 10),
		cost("spark_plug", "iron", 4.5),
		cost("plasma_injection_system", "iron", 11.25, "gold", 4.5),
		cost("apex_seals", "iron", 18, "brass", 9, "copper", 9),
		cost("turbocharger", "iron", 27, "brass", 18, "copper", 18),
		cost("variable_turbocharger", "iron", 27, "brass", 27, "copper", 18, "gold", 9),
		cost("rotor_housing", "iron", 9, "brass", 9, "copper", 9),
		cost("battery", "zinc", 9, "copper", 9),
		cost("large_battery", "zinc", 27, "copper", 27, "brass", 9),
		cost("dry_cell", "zinc", 9, "copper", 9),
		cost("copper_gasket", "copper", 18),
		cost("stock_gasket"), cost("cardboard_gasket"), cost("rubber_gasket"));

	private static Map.Entry<String, Map<String, Double>> cost(String part, Object... metals) {
		Map<String, Double> made = new HashMap<>();
		for (int i = 0; i < metals.length; i += 2)
			made.put((String) metals[i], ((Number) metals[i + 1]).doubleValue());
		return Map.entry(part, made);
	}

	private static JsonObject read(Path file) throws IOException {
		try (Reader in = Files.newBufferedReader(file)) {
			return JsonParser.parseReader(in).getAsJsonObject();
		}
	}

	/** Expected items per part by id: a count, or one with a chance. */
	private static Map<String, Double> expected(JsonObject recipe) {
		Map<String, Double> out = new HashMap<>();
		for (JsonElement e : recipe.getAsJsonArray("results")) {
			JsonObject result = e.getAsJsonObject();
			double count = result.has("count") ? result.get("count").getAsInt() : 1;
			double chance = result.has("chance") ? result.get("chance").getAsDouble() : 1;
			out.merge(result.get("id").getAsString(), count * chance, Double::sum);
		}
		return out;
	}

	@Test
	void theBandsOfEveryPartMeetAndCoverAllWear() throws IOException {
		for (String part : COSTS.keySet()) {
			double reached = WornPartIngredient.FROM_NEW;
			for (String band : BANDS) {
				JsonObject in = read(RECIPES.resolve(part + "_" + band + ".json")).getAsJsonArray("ingredients").get(0).getAsJsonObject();
				assertEquals("create_engines:" + part, in.get("item").getAsString());
				double above = in.has("above") ? in.get("above").getAsDouble() : WornPartIngredient.FROM_NEW;
				assertEquals(reached, above, 1e-9, part + " " + band);
				reached = in.get("up_to").getAsDouble();
			}
			assertEquals(1, reached, 1e-9, part);
		}
	}

	@Test
	void aMoreWornPartNeverGivesMoreAndASpentOneStillGivesSomething() throws IOException {
		for (String part : COSTS.keySet()) {
			Map<String, Double> before = null;
			for (String band : BANDS) {
				Map<String, Double> now = expected(read(RECIPES.resolve(part + "_" + band + ".json")));
				assertTrue(!now.isEmpty(), part + " " + band);
				if (before != null)
					for (var entry : now.entrySet())
						assertTrue(entry.getValue() <= before.getOrDefault(entry.getKey(), 0.0), part + " " + band + " " + entry.getKey());
				before = now;
			}
		}
	}

	@Test
	void noNewPartReturnsMoreMetalThanItCost() throws IOException {
		double washed = expected(read(Path.of("src/main/resources/data/create_engines/recipe/splashing/engine_scrap.json")))
			.get("minecraft:iron_nugget");
		for (var part : COSTS.entrySet()) {
			Map<String, Double> back = expected(read(RECIPES.resolve(part.getKey() + "_new.json")));
			Map<String, Double> metals = new HashMap<>();
			metals.put("iron", washed * back.getOrDefault("create_engines:engine_scrap", 0.0));
			for (String metal : List.of("copper", "zinc", "brass"))
				metals.put(metal, back.getOrDefault("create:" + metal + "_nugget", 0.0));
			metals.put("gold", back.getOrDefault("minecraft:gold_nugget", 0.0));
			for (var metal : metals.entrySet())
				assertTrue(metal.getValue() <= part.getValue().getOrDefault(metal.getKey(), 0.0),
					part.getKey() + " gives " + metal.getValue() + " " + metal.getKey());
		}
	}

	@Test
	void everyRecipeThereIsIsOneOfThese() throws IOException {
		try (Stream<Path> files = Files.list(RECIPES)) {
			// Two more for the wrecks a failure leaves
			assertEquals(COSTS.size() * BANDS.length + 2, files.count());
		}
	}
}
