package com.createengines;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

/**
 * The Benchtop Designer draws its build block by block, and the game's {@code renderSingleBlock} tells a model nothing of the
 * blocks beside it: Create's fluid pipes come apart into stubs and casings do not connect. Only a client draws, so what can be
 * held here is that nothing of the designer's view uses it ({@code DesignerModel} is the way in).
 */
class DesignerDrawingTest {

	private static final Path VIEW = Path.of("src", "main", "java", "com", "createengines", "client", "designer");

	@Test
	void theDesignerGivesEveryModelItsNeighboursData() throws IOException {
		try (Stream<Path> files = Files.list(VIEW)) {
			List<Path> sources = files.toList();
			assertTrue(sources.size() > 10, "the designer's view has moved from " + VIEW);
			for (Path source : sources)
				assertFalse(Files.readString(source)
					.contains(".renderSingleBlock("), source + " draws a block alone: use DesignerModel");
		}
	}
}
