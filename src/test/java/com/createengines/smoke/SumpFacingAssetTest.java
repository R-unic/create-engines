package com.createengines.smoke;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * The oil pan's blockstate, built of parts so that pans in a line read as one long pan. A pan on its own is the whole
 * model ({@code block.json}, which the item shows), turned so that its drain plug, modelled to the south, faces the way
 * the pan does.
 */
class SumpFacingAssetTest {

	private static final Map<String, Integer> TURNS = Map.of("south", 0, "west", 90, "north", 180, "east", 270);
	private static final List<String> SIDES = List.of("north", "east", "south", "west");

	@Test
	void aPanOnItsOwnIsTheWholeModelTurnedFromSouth() throws IOException {
		for (var turn : TURNS.entrySet())
			assertEquals(sorted(boxes("block", turn.getValue())), sorted(shown(turn.getKey(), Set.of())), turn.getKey());
	}

	/** Along a joined side the pan and its cover reach the block's edge, and no post or plug stands there. */
	@Test
	void joinedSidesRunOnToTheBlocksEdge() throws IOException {
		List<String> middle = shown("south", Set.of("east", "west"));
		assertEquals(4 + 2 * 5 + 1, middle.size(), "a middle pan is its core, two joins and the drain plug: " + middle);
		assertTrue(middle.contains("0.0,0.0,2.0,2.0,2.0,14.0"), "the pan runs to the west edge: " + middle);
		assertTrue(middle.contains("14.0,0.0,2.0,16.0,2.0,14.0"), "and to the east: " + middle);

		List<String> westEnd = shown("south", Set.of("east"));
		List<String> eastEnd = shown("south", Set.of("west"));
		String cap = sorted(boxes("cap", 0)).getFirst();
		String breather = sorted(boxes("breather", 0)).getFirst();
		assertTrue(westEnd.contains(cap) && !westEnd.contains(breather), "the filler cap is at a line's west end");
		assertTrue(eastEnd.contains(breather) && !eastEnd.contains(cap), "and the breather at its other end");
	}

	/** Every box of every part that applies to a pan of this facing with these sides joined. */
	private static List<String> shown(String facing, Set<String> joined) throws IOException {
		JsonObject state = JsonParser
			.parseString(Files.readString(Path.of("src/generated/resources/assets/create_engines/blockstates/sump.json")))
			.getAsJsonObject();
		List<String> boxes = new ArrayList<>();
		parts: for (JsonElement element : state.getAsJsonArray("multipart")) {
			JsonObject part = element.getAsJsonObject();
			if (part.has("when"))
				for (var condition : part.getAsJsonObject("when")
					.entrySet()) {
					String wanted = condition.getValue()
						.getAsString();
					String is = SIDES.contains(condition.getKey()) ? String.valueOf(joined.contains(condition.getKey())) : facing;
					if (!wanted.equals(is))
						continue parts;
				}
			JsonObject apply = part.getAsJsonObject("apply");
			String model = apply.get("model")
				.getAsString();
			assertTrue(model.startsWith("create_engines:block/sump/"), model);
			boxes.addAll(boxes(model.substring(model.lastIndexOf('/') + 1), apply.has("y") ? apply.get("y")
				.getAsInt() : 0));
		}
		return boxes;
	}

	/** A model's boxes turned clockwise as seen from above, each as "x0,y0,z0,x1,y1,z1". */
	private static List<String> boxes(String model, int turn) throws IOException {
		JsonObject json = JsonParser
			.parseString(Files.readString(Path.of("src/main/resources/assets/create_engines/models/block/sump/" + model + ".json")))
			.getAsJsonObject();
		List<String> boxes = new ArrayList<>();
		for (JsonElement element : json.getAsJsonArray("elements")) {
			double[] from = point(element.getAsJsonObject(), "from");
			double[] to = point(element.getAsJsonObject(), "to");
			for (int quarter = 0; quarter < turn / 90; quarter++) {
				double[] a = {16 - from[2], from[1], from[0]};
				double[] b = {16 - to[2], to[1], to[0]};
				from = new double[] {Math.min(a[0], b[0]), a[1], Math.min(a[2], b[2])};
				to = new double[] {Math.max(a[0], b[0]), b[1], Math.max(a[2], b[2])};
			}
			boxes.add(from[0] + "," + from[1] + "," + from[2] + "," + to[0] + "," + to[1] + "," + to[2]);
		}
		return boxes;
	}

	private static double[] point(JsonObject element, String key) {
		var array = element.getAsJsonArray(key);
		return new double[] {array.get(0)
			.getAsDouble(), array.get(1)
				.getAsDouble(), array.get(2)
					.getAsDouble()};
	}

	private static List<String> sorted(List<String> boxes) {
		String[] sorted = boxes.toArray(String[]::new);
		Arrays.sort(sorted);
		return List.of(sorted);
	}
}
