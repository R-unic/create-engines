package com.createengines;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.junit.jupiter.api.Test;

/**
 * The film's vertical teaser (tools/trailer/film/teaser.txt, cut by film_teaser.py) names shots the take films and asks no
 * more of one than it holds, and keeps the rules of a cut for a feed: on the beat, nothing under 3 s, words on every piece,
 * the end piece last and long enough for its title card, and short.
 */
class TrailerTeaserTest {

	private static final Path FILM = Path.of("").toAbsolutePath().resolve("tools/trailer/film");
	/** A beat of the film's music, 96 a minute (score.py). */
	private static final double BEAT = 0.625;
	private static final double LONGEST = 45;
	/** The tall title card runs this long before the cat has looked round (film_title_tall.py). */
	private static final double END_CARD = 7.5;

	@Test
	void theTeaserFitsTheTakeAndKeepsItsRules() throws IOException {
		Map<String, Double> shots = new TreeMap<>();
		for (String line : lines("take.txt")) {
			String[] fields = line.split("\\s+");
			if (fields[0].equals("shot"))
				shots.put(fields[1], Double.parseDouble(fields[2]));
		}
		List<String> pieces = new ArrayList<>();
		for (String line : lines("teaser.txt"))
			if (!line.matches("[a-z_]+: .*"))
				pieces.add(line);
		assertTrue(pieces.size() >= 2, "teaser.txt has no pieces");

		double total = 0;
		for (int i = 0; i < pieces.size(); i++) {
			String piece = pieces.get(i);
			String[] halves = piece.split("\\|", 2);
			String[] fields = halves[0].trim().split("\\s+");
			assertTrue(shots.containsKey(fields[0]), "teaser.txt names a shot the take does not film: " + piece);
			double seconds = Double.parseDouble(fields[1]);
			double at = 0;
			for (String field : fields)
				if (field.startsWith("at="))
					at = Double.parseDouble(field.substring(3));
			assertTrue(at + seconds <= shots.get(fields[0]), "A piece of teaser.txt runs past its shot: " + piece);
			assertTrue(Math.abs(seconds / BEAT - Math.rint(seconds / BEAT)) < 1e-9, "Not a whole number of beats: " + piece);
			assertTrue(seconds >= 3, "A piece of teaser.txt is too short to read and see (under 3 s): " + piece);
			assertTrue(halves.length == 2 && !halves[1].isBlank(), "A piece of teaser.txt has no words: " + piece);
			assertEquals(i == pieces.size() - 1, List.of(fields).contains("end"),
					"The end piece of teaser.txt must be the last, and only the last: " + piece);
			if (i == pieces.size() - 1)
				assertTrue(seconds >= END_CARD, "The end piece of teaser.txt is too short for its title card: " + piece);
			total += seconds;
		}
		assertTrue(total <= LONGEST, "The teaser runs " + total + " s, past " + LONGEST);
	}

	@Test
	void bothThumbnailsAreOfShotsTheTakeFilms() throws IOException {
		List<String> shots = lines("take.txt").stream().map(line -> line.split("\\s+"))
				.filter(fields -> fields[0].equals("shot")).map(fields -> fields[1]).toList();
		for (String key : List.of("thumbnail: ", "vertical_thumbnail: ")) {
			List<String> named = lines("teaser.txt").stream().filter(line -> line.startsWith(key))
					.map(line -> line.substring(key.length())).toList();
			assertEquals(1, named.size(), "teaser.txt needs one " + key);
			assertTrue(shots.contains(named.get(0)), "teaser.txt's " + key + "is not a shot of the take: " + named.get(0));
		}
	}

	/** A file of the film's folder without its blank lines and comments. */
	private static List<String> lines(String file) throws IOException {
		return Files.readAllLines(FILM.resolve(file), StandardCharsets.UTF_8).stream()
				.map(String::trim).filter(line -> !line.isEmpty() && !line.startsWith("#")).toList();
	}
}
