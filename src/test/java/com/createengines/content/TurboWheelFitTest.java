package com.createengines.content;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;

/**
 * A turbo's spinning wheels stay inside its casing. Anything on them wider than the bearing housing between the two
 * casings must turn wholly inside one of those casings: a piece lying flush with a casing's end face flickers through it,
 * and its corners show in the gap as it turns.
 */
class TurboWheelFitTest {

	/** The turbine casing ends and the compressor casing begins at these heights; the block is modelled compressor up. */
	private static final double TURBINE_TOP = 6;
	private static final double COMPRESSOR_BOTTOM = 10;
	/** How far the narrowest part of the bearing housing and the casings reach from the shaft. */
	private static final double BEARING_RADIUS = 3.5;
	private static final double CASING_RADIUS = 7;
	private static final double CLEAR = 0.05;

	@Test
	void theWheelsStayInsideTheCasing() throws IOException {
		JsonObject json = JsonParser.parseString(Files.readString(
				Path.of("src/main/resources/assets/create_engines/models/block/turbocharger/wheel.json")))
			.getAsJsonObject();
		for (JsonElement element : json.getAsJsonArray("elements")) {
			JsonArray from = element.getAsJsonObject().getAsJsonArray("from");
			JsonArray to = element.getAsJsonObject().getAsJsonArray("to");
			double low = from.get(1).getAsDouble();
			double high = to.get(1).getAsDouble();
			// Every turn in the model is about the shaft, so a corner's distance from it is the circle it sweeps
			double radius = Math.hypot(Math.max(Math.abs(from.get(0).getAsDouble() - 8), Math.abs(to.get(0).getAsDouble() - 8)),
				Math.max(Math.abs(from.get(2).getAsDouble() - 8), Math.abs(to.get(2).getAsDouble() - 8)));
			String piece = from + " to " + to;
			assertTrue(low > 0 && high < 16 && radius < CASING_RADIUS, "wheel piece leaves the casing: " + piece);
			if (radius > BEARING_RADIUS)
				assertTrue(high <= TURBINE_TOP - CLEAR || low >= COMPRESSOR_BOTTOM + CLEAR,
					"wheel piece shows between the casings: " + piece);
		}
	}
}
