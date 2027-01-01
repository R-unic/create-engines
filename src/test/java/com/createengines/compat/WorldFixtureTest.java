package com.createengines.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

/**
 * A saved world in {@code compat/world} proves nothing unless a test loads it. The fixtures of 2.7.0 to 2.10.0 were recorded
 * at their gates and sat unread, so every recorded file must be named by {@code LegacyWorldGameTests}.
 */
class WorldFixtureTest {

	@Test
	void everyRecordedWorldIsLoadedByAGameTest() throws IOException {
		String tests = Files.readString(Path.of("src/main/java/com/createengines/gametest/LegacyWorldGameTests.java"),
			StandardCharsets.UTF_8);
		try (Stream<Path> fixtures = Files.list(Path.of("src/test/resources/compat/world"))) {
			List<String> unread = fixtures.map(file -> file.getFileName()
				.toString())
				.filter(name -> name.endsWith(".snbt") && !tests.contains('"' + name + '"'))
				.sorted()
				.toList();
			assertEquals(List.of(), unread, "saved worlds no GameTest loads: add a test for each to LegacyWorldGameTests");
		}
	}
}
