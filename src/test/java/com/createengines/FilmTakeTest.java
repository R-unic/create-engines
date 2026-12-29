package com.createengines;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

/**
 * The film set's take (tools/trailer/film/take.txt) and its rough cut (cut.txt) name each other's shots and the cast's jobs
 * (jobs.txt). A mistake there shows only after minutes of recording, so it is caught here.
 */
class FilmTakeTest {

	private static final Path FILM = Path.of("tools/trailer/film");
	/** A beat at the 96 a minute of the film's music, as tools/trailer/film_cut.py has it. */
	private static final double BEAT = 60.0 / 96;

	private static List<String[]> lines(String file) throws IOException {
		List<String[]> lines = new ArrayList<>();
		for (String line : Files.readAllLines(FILM.resolve(file), StandardCharsets.UTF_8)) {
			String text = line.split("#", 2)[0].split("\\|", 2)[0].trim();
			if (!text.isEmpty())
				lines.add(text.split("\\s+"));
		}
		return lines;
	}

	private static Map<String, Double> taken() throws IOException {
		Map<String, Double> shots = new LinkedHashMap<>();
		for (String[] word : lines("take.txt"))
			if (word[0].equals("shot"))
				assertTrue(shots.put(word[1], Double.parseDouble(word[2])) == null, "take.txt films " + word[1] + " twice");
		return shots;
	}

	@Test
	void everyPieceOfTheRoughCutFitsAShotOfTheTakeAndKeepsTheBeat() throws IOException {
		Map<String, Double> shots = taken();
		double length = 0;
		for (String[] word : lines("cut.txt")) {
			double seconds = Double.parseDouble(word[1]);
			assertTrue(shots.containsKey(word[0]), "cut.txt uses " + word[0] + ", which take.txt does not film");
			assertTrue(seconds <= shots.get(word[0]) + 1e-6, "cut.txt takes more of " + word[0] + " than take.txt films");
			assertEquals(Math.round(seconds / BEAT), seconds / BEAT, 1e-6, word[0] + " is not a whole number of beats long");
			length += seconds;
		}
		assertTrue(length <= 150, "the rough cut runs " + length + " s, over the 150 of docs/TRAILER.md");
	}

	@Test
	void everyJobTheTakeGivesIsOneTheCastKnows() throws IOException {
		Set<String> jobs = lines("jobs.txt").stream()
			.filter(word -> word[0].equals("job"))
			.map(word -> word[1])
			.collect(Collectors.toSet());
		for (String[] word : lines("take.txt"))
			if (word[0].equals("work"))
				assertTrue(jobs.contains(word[2]), "take.txt puts somebody to " + word[2] + ", which jobs.txt does not have");
	}
}
