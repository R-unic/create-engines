package com.createengines;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

/**
 * The tables the picture tools read agree with each other and with docs/images: every picture the Modrinth gallery
 * (docs/images/gallery.txt) lists exists, and every picture tools/gallery_shots.txt retakes is one the gallery shows, so a
 * retake run (tools/release_art.py) cannot write a file nothing uses or leave a listed one missing.
 */
class GalleryTablesTest {

	private static final Path ROOT = Path.of("").toAbsolutePath();

	private static List<String[]> rows(String file) throws IOException {
		List<String[]> rows = new ArrayList<>();
		for (String line : Files.readAllLines(ROOT.resolve(file)))
			if (!line.isBlank() && !line.startsWith("#"))
				rows.add(line.strip().split("\t", 2));
		return rows;
	}

	@Test
	void everyListedGalleryPictureExists() throws IOException {
		List<String> missing = new ArrayList<>();
		for (String[] row : rows("docs/images/gallery.txt"))
			if (!Files.exists(ROOT.resolve("docs/images").resolve(row[0])))
				missing.add(row[0]);
		assertTrue(missing.isEmpty(), "docs/images/gallery.txt lists pictures that are not in docs/images: " + missing);
	}

	@Test
	void everyRetakenPictureIsInTheGallery() throws IOException {
		List<String> gallery = new ArrayList<>();
		for (String[] row : rows("docs/images/gallery.txt"))
			gallery.add(row[0]);
		List<String> stray = new ArrayList<>();
		for (String[] row : rows("tools/gallery_shots.txt")) {
			if (row.length != 2 || row[1].isBlank() || row[1].contains(" "))
				stray.add("malformed line for " + row[0]);
			else if (!gallery.contains(row[0]))
				stray.add(row[0]);
		}
		assertTrue(stray.isEmpty(), "tools/gallery_shots.txt retakes pictures docs/images/gallery.txt does not show: " + stray);
	}

	/** A place or view renamed in the run would leave its picture without a still, which shows only after a run of twenty minutes. */
	@Test
	void everyRetakenPictureHasAViewThatTakesIt() throws IOException {
		String source = Files.readString(ROOT.resolve("src/main/java/com/createengines/client/ShowcaseRunGallerySites.java"));
		Set<String> stills = new HashSet<>();
		String place = null;
		Matcher names = Pattern.compile("new (Site|View)\\(\"(\\w+)\"|View\\.(goggles)\\(\"(\\w+)\"")
			.matcher(source);
		while (names.find())
			if ("Site".equals(names.group(1)))
				place = names.group(2);
			else
				stills.add(place + "_" + (names.group(2) != null ? names.group(2) : names.group(4)));
		assertTrue(stills.size() > 20, "Only these views were found in ShowcaseRunGallerySites: " + stills);
		List<String> missing = new ArrayList<>();
		for (String[] row : rows("tools/gallery_shots.txt"))
			if (!row[1].startsWith("ponder_") && !stills.contains(row[1]))
				missing.add(row[0] + " <- " + row[1]);
		assertTrue(missing.isEmpty(), "tools/gallery_shots.txt names views ShowcaseRunGallerySites does not have: " + missing);
	}
}
