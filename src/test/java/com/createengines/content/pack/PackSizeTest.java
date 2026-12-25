package com.createengines.content.pack;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** The pack sizes' figures and the footprint arithmetic (docs/ROADMAP-3.0.md, benchtop designer, stage 1). */
class PackSizeTest {

	@Test
	void theFiguresGetWorseTheSmallerThePack() {
		PackSize[] sizes = PackSize.values();
		for (int i = 1; i < sizes.length; i++) {
			assertTrue(sizes[i].divisor() > sizes[i - 1].divisor(), "sizes run from half down to an eighth");
			PackSize.Figures figures = sizes[i].figures();
			PackSize.Figures larger = sizes[i - 1].figures();
			assertTrue(figures.output() < larger.output(), "output falls with size");
			assertTrue(figures.cooling() < larger.cooling(), "cooling falls with size");
			assertTrue(figures.fuel() > larger.fuel(), "fuel per SU rises as size falls");
		}
	}

	@Test
	void aPackMakesMoreThanItsVolumeAlone() {
		// Output above what volume gives: more than 35% at 1/2 (a share of 1/8 by volume would be 12.5%)
		for (PackSize size : PackSize.values()) {
			double volume = 1.0 / (size.divisor() * size.divisor() * size.divisor());
			PackSize.Figures figures = size.figures();
			assertTrue(figures.output() > volume, size + " makes more than its volume");
			assertTrue(figures.output() > 0 && figures.output() < 1, size + " output is a share");
			assertTrue(figures.swept() > figures.output() && figures.swept() < 1, size + " sweeps a little over its share");
			assertTrue(figures.cooling() > 0 && figures.cooling() < 1, size + " cooling is a share");
			assertTrue(figures.fuel() > 1, size + " burns more per SU");
		}
		assertTrue(PackSize.HALF.figures()
			.output() > 0.35, "more than 35% at 1/2");
	}

	/** The data map the mod ships says what the code falls back on, so tuning one without the other fails here. */
	@Test
	void theShippedDataMapHoldsTheFigures() throws IOException {
		JsonObject values = JsonParser
			.parseString(Files.readString(Path.of("src/main/resources/data/create_engines/data_maps/item/pack_figures.json")))
			.getAsJsonObject()
			.getAsJsonObject("values");
		assertEquals(PackSize.values().length, values.size());
		for (PackSize size : PackSize.values()) {
			JsonObject entry = values.getAsJsonObject("create_engines:" + size.name()
				.toLowerCase(Locale.ROOT) + "_pack_casing");
			assertEquals(size.figures(), new PackSize.Figures(entry.get("output")
				.getAsDouble(), entry.get("fuel")
					.getAsDouble(), entry.get("cooling")
						.getAsDouble()), size + " in the data map");
		}
	}

	@Test
	void aSmallerPackSoundsHigherAndQuieter() {
		float pitch = 1;
		float loudness = 1;
		for (PackSize size : PackSize.values()) {
			assertTrue(size.pitch() > pitch, size + " is heard higher");
			assertTrue(size.loudness() < loudness && size.loudness() > 0, size + " is quieter");
			pitch = size.pitch();
			loudness = size.loudness();
		}
	}

	@Test
	void aCellOfTheCasingHoldsAsManyBlocksAlongEachEdgeAsTheSizeDivides() {
		assertEquals(0, PackSize.QUARTER.cell(3));
		assertEquals(1, PackSize.QUARTER.cell(4));
		assertEquals(-1, PackSize.HALF.cell(-1));
	}

	@Test
	void aFootprintRoundsEachEdgeUpAndNeverBelowOneBlock() {
		assertArrayEquals(new int[] {1, 1, 1}, PackSize.HALF.footprint(1, 1, 1));
		assertArrayEquals(new int[] {2, 1, 2}, PackSize.HALF.footprint(4, 2, 3));
		assertArrayEquals(new int[] {2, 1, 1}, PackSize.QUARTER.footprint(5, 4, 1));
		assertArrayEquals(new int[] {1, 1, 1}, PackSize.EIGHTH.footprint(8, 3, 1));
		assertArrayEquals(new int[] {2, 1, 1}, PackSize.EIGHTH.footprint(9, 8, 8));
	}

	@Test
	void theThreadsExamplesStandInTheCellsItAsksFor() {
		// "1x1x1, 2x1x1, 2x1x2": a 72-block four at 1/2, 1/4 and 1/8
		assertEquals(1, PackSize.EIGHTH.footprintCells(8, 3, 3));
		assertEquals(2, PackSize.QUARTER.footprintCells(8, 3, 3));
		assertEquals(4 * 2 * 2, PackSize.HALF.footprintCells(8, 3, 3));
	}

	@Test
	void anEdgeBelowOneBlockIsRefused() {
		assertThrows(IllegalArgumentException.class, () -> PackSize.HALF.footprint(0, 1, 1));
		assertThrows(IllegalArgumentException.class, () -> PackSize.HALF.footprint(1, -2, 1));
	}

	@Test
	void aSizeIsFoundByNameInAnyCase() {
		assertEquals(PackSize.QUARTER, PackSize.byName("Quarter"));
		assertEquals(PackSize.EIGHTH, PackSize.byName("EIGHTH"));
		assertNull(PackSize.byName("third"));
		assertNull(PackSize.byName(""));
	}
}
