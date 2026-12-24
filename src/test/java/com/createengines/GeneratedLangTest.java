package com.createengines;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonParser;

/**
 * A line of text added in a {@code CE*Lang} class reaches players only through the generated {@code en_us.json}. Without a
 * datagen run the game shows the raw key.
 */
class GeneratedLangTest {

	private static final Path REGISTRY = Path.of("src/main/java/com/createengines/registry");
	private static final Path ENGLISH = Path.of("src/generated/resources/assets/create_engines/lang/en_us.json");
	/** A key written out whole; one put together from parts is not read here. */
	private static final Pattern RAW = Pattern.compile("\\braw\\(\\s*\"([^\"]+)\"\\s*,");

	@Test
	void everyLineOfTextIsGenerated() throws IOException {
		var english = JsonParser.parseString(Files.readString(ENGLISH, StandardCharsets.UTF_8))
			.getAsJsonObject();
		List<String> missing = new ArrayList<>();
		int read = 0;
		try (Stream<Path> files = Files.list(REGISTRY)) {
			for (Path file : files.filter(p -> p.getFileName()
				.toString()
				.matches("CE\\w*Lang\\.java"))
				.sorted()
				.toList()) {
				// Each class's raw() adds its own prefix; only the sound subtitles differ
				String prefix = file.endsWith("CESoundLang.java") ? "subtitles.create_engines." : "create_engines.";
				Matcher m = RAW.matcher(Files.readString(file, StandardCharsets.UTF_8));
				while (m.find()) {
					read++;
					if (!english.has(prefix + m.group(1)))
						missing.add(prefix + m.group(1));
				}
			}
		}
		assertTrue(read > 0, "No text was found to check in " + REGISTRY);
		assertTrue(missing.isEmpty(), "Text missing from en_us.json (run python tools/ce_run.py data): " + missing);
	}
}
