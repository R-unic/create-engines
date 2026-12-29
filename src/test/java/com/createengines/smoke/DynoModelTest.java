package com.createengines.smoke;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.createengines.smoke.PrecisionHeadZFightTest.Box;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

/** The dynamometer's model ({@code tools/models/fittings.py}, {@code dyno()}). Its read-out once hung in the air. */
class DynoModelTest {

	private static final Path MODEL = Path.of("src/main/resources/assets/create_engines/models/block/dyno/block.json");
	private static final double EPS = 1e-6;

	@Test
	void everyElementRestsOnSomethingThatReachesTheGround() throws IOException {
		List<Box> loose = boxes();
		List<Box> held = new ArrayList<>(loose.stream().filter(b -> b.from()[1] <= EPS).toList());
		loose.removeAll(held);
		for (int i = 0; i < held.size(); i++) {
			Box support = held.get(i);
			List<Box> found = loose.stream().filter(b -> joined(support, b)).toList();
			held.addAll(found);
			loose.removeAll(found);
		}
		assertTrue(loose.isEmpty(), "floating elements: " + loose.stream()
			.map(b -> java.util.Arrays.toString(b.from()) + " to " + java.util.Arrays.toString(b.to())).toList());
	}

	/** Whether two boxes overlap or share part of a face; meeting only along an edge or at a corner does not hold. */
	private static boolean joined(Box a, Box b) {
		int touching = 0;
		for (int axis = 0; axis < 3; axis++) {
			double shared = Math.min(a.to()[axis], b.to()[axis]) - Math.max(a.from()[axis], b.from()[axis]);
			if (shared < -EPS)
				return false;
			if (shared <= EPS)
				touching++;
		}
		return touching <= 1;
	}

	private static List<Box> boxes() throws IOException {
		try (var reader = Files.newBufferedReader(MODEL)) {
			JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
			List<Box> out = new ArrayList<>();
			for (var e : root.getAsJsonArray("elements")) {
				double[] from = new double[3], to = new double[3];
				for (int i = 0; i < 3; i++) {
					from[i] = e.getAsJsonObject().getAsJsonArray("from").get(i).getAsDouble();
					to[i] = e.getAsJsonObject().getAsJsonArray("to").get(i).getAsDouble();
				}
				out.add(new Box(from, to));
			}
			return out;
		}
	}
}
