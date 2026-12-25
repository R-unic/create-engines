package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * The shipped fuel file wins over the built-in figures in game, so a figure given to a fuel in {@link FuelSpec} and left out of
 * the file never reaches a player (plant oil's mixture tolerance once did not). Each fuel the file names is held to its constant.
 */
class ShippedFuelFileTest {

	private static double value(JsonObject fuel, String key, double fallback) {
		return fuel.has(key) ? fuel.get(key)
			.getAsDouble() : fallback;
	}

	@Test
	void everyShippedFuelBurnsAsItsBuiltInFigures() throws IOException, ReflectiveOperationException {
		JsonObject values = JsonParser
			.parseString(Files.readString(Path.of("src/main/resources/data/create_engines/data_maps/fluid/fuel.json")))
			.getAsJsonObject()
			.getAsJsonObject("values");
		int held = 0;
		for (Map.Entry<String, JsonElement> entry : values.entrySet()) {
			String id = entry.getKey();
			// Used oil is a fuel only the data map knows
			if (id.equals("create_engines:used_oil"))
				continue;
			FuelSpec builtIn = (FuelSpec) FuelSpec.class.getField(id.substring(id.indexOf(':') + 1)
				.toUpperCase(java.util.Locale.ROOT))
				.get(null);
			JsonObject file = entry.getValue()
				.getAsJsonObject();
			// The defaults are those of the data map's codec (CEDataMaps.FuelProperties)
			double autoignition = file.get("autoignition_temperature")
				.getAsDouble();
			double soot = value(file, "soot_factor", 1);
			double preignition = value(file, "preignition_temperature", 0);
			FuelSpec shipped = new FuelSpec(file.get("energy_per_mb")
				.getAsDouble(), autoignition, file.get("air_per_mb")
					.getAsDouble(), value(file, "cold_sensitivity", 1), value(file, "charge_cooling", 0), soot,
				preignition > 0 ? preignition : autoignition, value(file, "sulfur", soot), value(file, "flammability", 1),
				value(file, "heat_factor", 1)).withMixtureTolerance(value(file, "mixture_tolerance", 0));
			assertEquals(builtIn, shipped, id);
			held++;
		}
		assertTrue(held >= 4, "the fuel file has its fuels: " + held);
	}
}
