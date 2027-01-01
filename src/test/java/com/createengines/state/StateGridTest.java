package com.createengines.state;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

/** The grid answers what vanilla's table of neighbouring states would. */
class StateGridTest {

	private static final List<String> FACINGS = List.of("north", "east", "south", "west");
	private static final List<Boolean> FLAGS = List.of(true, false);
	private static final List<Integer> LEVELS = List.of(0, 1, 2);

	/** Every combination of the three, each state named by its values. */
	private static Map<Map<String, Object>, String> states() {
		Map<Map<String, Object>, String> states = new LinkedHashMap<>();
		for (String facing : FACINGS)
			for (Boolean lit : FLAGS)
				for (Integer level : LEVELS) {
					Map<String, Object> values = Map.of("facing", facing, "lit", lit, "level", level);
					states.put(values, name(values));
				}
		return states;
	}

	private static String name(Map<String, Object> values) {
		return values.get("facing") + " " + values.get("lit") + " " + values.get("level");
	}

	private static Map<String, List<?>> axes() {
		Map<String, List<?>> axes = new LinkedHashMap<>();
		axes.put("facing", FACINGS);
		axes.put("lit", FLAGS);
		axes.put("level", LEVELS);
		return axes;
	}

	@Test
	void everyNeighbourIsTheStateWithThatOneValueChanged() {
		Map<Map<String, Object>, String> states = states();
		StateGrid<String, String> grid = new StateGrid<>(axes(), states);
		for (Map<String, Object> own : states.keySet()) {
			int at = grid.indexOf(own);
			axes().forEach((axis, values) -> {
				for (Object value : values) {
					Map<String, Object> wanted = new HashMap<>(own);
					wanted.put(axis, value);
					// Vanilla holds no neighbour for the value a state already has
					assertEquals(value.equals(own.get(axis)) ? null : name(wanted), grid.neighbour(at, axis, value),
						() -> name(own) + ", " + axis + " to " + value);
				}
			});
		}
	}

	@Test
	void whatTheBlockDoesNotHaveHasNoNeighbour() {
		StateGrid<String, String> grid = new StateGrid<>(axes(), states());
		assertNull(grid.neighbour(0, "waterlogged", true));
		assertNull(grid.neighbour(0, "level", 7));
		assertNull(grid.neighbour(0, "level", "north"));
	}

	@Test
	void aMissingStateIsRefused() {
		Map<Map<String, Object>, String> states = states();
		states.remove(states.keySet()
			.iterator()
			.next());
		assertThrows(IllegalArgumentException.class, () -> new StateGrid<>(axes(), states));
	}
}
