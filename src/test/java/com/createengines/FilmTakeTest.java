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
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

/**
 * The film set's take (tools/trailer/film/take.txt) and its rough cut (cut.txt) name each other's shots and the cast's jobs
 * (jobs.txt). A mistake there shows only after minutes of recording, so it is caught here.
 */
class FilmTakeTest {

	private static final Path FILM = Path.of("tools/trailer/film");
	/** A beat at the 96 a minute of the film's music, as tools/trailer/score.py has it. */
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
		String[] before = null;
		for (String[] word : lines("cut.txt")) {
			// A chapter's heading is no piece of its own
			if (word[0].equals("chapter"))
				continue;
			double seconds = Double.parseDouble(word[1]);
			if (word[0].equals("title")) {
				// The title card lies over the footage running on from the piece before it
				assertTrue(before != null, "cut.txt has a title with no piece before it");
				assertTrue(end(before, shots.get(before[0])) + seconds <= shots.get(before[0]) + 1e-6,
					"take.txt films too little of " + before[0] + " for the title to run on over it");
				before = null;
			} else if (word[0].equals("black")) {
				before = null;
			} else {
				assertTrue(shots.containsKey(word[0]), "cut.txt uses " + word[0] + ", which take.txt does not film");
				assertTrue(seconds <= shots.get(word[0]) + 1e-6, "cut.txt takes more of " + word[0] + " than take.txt films");
				before = word;
			}
			assertEquals(Math.round(seconds / BEAT), seconds / BEAT, 1e-6, word[0] + " is not a whole number of beats long");
			length += seconds;
		}
		assertTrue(length <= 150, "the rough cut runs " + length + " s, over the 150 of docs/TRAILER.md");
	}

	/** Where in its shot a piece of the cut ends: from `at=`, or else from the shot's middle, as film_cut.py takes it. */
	private static double end(String[] piece, double shot) {
		double seconds = Double.parseDouble(piece[1]);
		for (String option : piece)
			if (option.startsWith("at="))
				return Math.min(Double.parseDouble(option.substring(3)), shot - seconds) + seconds;
		return (shot - seconds) / 2 + seconds;
	}

	/** What the tools can do, as they write it themselves: the names in film_moves.py's MOVES or film_chapter.py's ORDERS. */
	private static Set<String> named(String script, String table, String name) throws IOException {
		String source = Files.readString(Path.of("tools/trailer").resolve(script), StandardCharsets.UTF_8);
		Matcher written = Pattern.compile("^" + table + " = (?:dict\\(|\\{)(.*?)(?:\\)\\)|\\)\\})$", Pattern.DOTALL | Pattern.MULTILINE).matcher(source);
		assertTrue(written.find(), script + " has no " + table + " table");
		return Pattern.compile(name).matcher(written.group(1)).results().map(found -> found.group(1)).collect(Collectors.toSet());
	}

	@Test
	void theRoughCutAsksOnlyForMovesAndChaptersTheToolsHave() throws IOException {
		Set<String> moves = named("film_moves.py", "MOVES", "(\\w+)=Move\\(");
		assertTrue(moves.contains("wheel"), "film_moves.py's moves were not read: " + moves);
		int chapters = 0;
		String before = null;
		for (String[] word : lines("cut.txt")) {
			if (word[0].equals("chapter")) {
				chapters++;
				continue;
			}
			for (String option : word)
				if (option.startsWith("in=")) {
					String move = option.substring(3);
					assertTrue(moves.contains(move), "cut.txt gets to " + word[0] + " by " + move + ", which film_moves.py does not have");
					assertTrue(move.equals("punch") || before != null && !Set.of("title", "black").contains(before),
						"cut.txt moves into " + word[0] + " from a piece that is not footage");
				}
			before = word[0];
		}
		// The engine over the headings gains a cylinder a chapter, and a firing order is needed for each
		int most = named("film_chapter.py", "ORDERS", "(\\d+): \\(").size();
		assertTrue(chapters <= most, "cut.txt has " + chapters + " chapters; film_chapter.py's engine goes up to " + most + " cylinders");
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
