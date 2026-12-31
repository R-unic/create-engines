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
			assertTrue(sizes[i].divisor() > sizes[i - 1].divisor(), "sizes run from a third down to a ninth");
			PackSize.Figures figures = sizes[i].figures();
			PackSize.Figures larger = sizes[i - 1].figures();
			assertTrue(figures.output() < larger.output(), "output falls with size");
			assertTrue(figures.cooling() < larger.cooling(), "cooling falls with size");
			assertTrue(figures.fuel() > larger.fuel(), "fuel per SU rises as size falls");
			assertTrue(figures.weight() / figures.output() < larger.weight() / larger.output(), "weight falls faster than output");
		}
	}

	@Test
	void aPackMakesMoreThanItsVolumeAlone() {
		// Output above what volume gives: at 1/3 a share by volume would be 4%, and it makes more than 35%
		for (PackSize size : PackSize.values()) {
			double volume = 1.0 / (size.divisor() * size.divisor() * size.divisor());
			PackSize.Figures figures = size.figures();
			assertTrue(figures.output() > volume, size + " makes more than its volume");
			assertTrue(figures.output() > 0 && figures.output() < 1, size + " output is a share");
			assertTrue(figures.swept() > figures.output() && figures.swept() < 1, size + " sweeps a little over its share");
			assertTrue(figures.cooling() > 0 && figures.cooling() < 1, size + " cooling is a share");
			assertTrue(figures.fuel() > 1, size + " burns more per SU");
		}
		assertTrue(PackSize.THIRD.figures()
			.output() > 0.35, "more than 35% at 1/3");
	}

	/** What a datapack's entry written before {@code weight} existed gets. */
	@Test
	void figuresThatNameNoWeightHaveOneFromTheirOutput() {
		for (PackSize size : PackSize.values()) {
			PackSize.Figures own = size.figures();
			assertEquals(own.weight(), new PackSize.Figures(own.output(), own.fuel(), own.cooling(), 0).weight(), 0.01, size + "");
		}
		assertEquals(1, new PackSize.Figures(1, 1, 1, 0).weight(), 0);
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
						.getAsDouble(), entry.get("weight")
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
		assertEquals(0, PackSize.FIFTH.cell(4));
		assertEquals(1, PackSize.FIFTH.cell(5));
		assertEquals(-1, PackSize.THIRD.cell(-1));
	}

	@Test
	void aFootprintRoundsEachEdgeUpAndNeverBelowOneBlock() {
		assertArrayEquals(new int[] {1, 1, 1}, PackSize.THIRD.footprint(1, 1, 1));
		assertArrayEquals(new int[] {2, 1, 2}, PackSize.THIRD.footprint(6, 3, 4));
		assertArrayEquals(new int[] {2, 1, 1}, PackSize.FIFTH.footprint(6, 5, 1));
		assertArrayEquals(new int[] {1, 1, 1}, PackSize.NINTH.footprint(9, 3, 1));
		assertArrayEquals(new int[] {2, 1, 1}, PackSize.NINTH.footprint(10, 9, 9));
	}

	@Test
	void theThreadsExamplesStandInTheCellsItAsksFor() {
		// "1x1x1, 2x1x1": a 72-block four at 1/9, 1/5 and 1/3
		assertEquals(1, PackSize.NINTH.footprintCells(8, 3, 3));
		assertEquals(2, PackSize.FIFTH.footprintCells(8, 3, 3));
		assertEquals(3, PackSize.THIRD.footprintCells(8, 3, 3));
	}

	/** An even size has a seam where a block of the world has its middle, so no engine could stand in line with it. */
	@Test
	void everySizeIsAnOddFraction() {
		for (PackSize size : PackSize.values())
			assertEquals(1, size.divisor() % 2, size + " has a block of the design in the middle of a cell");
	}

	@Test
	void aShaftStandsInTheMiddleOfItsCellWhereTheDesignHasTheRoom() {
		for (PackSize size : PackSize.values()) {
			int middle = size.divisor() / 2;
			assertEquals(0, size.inset(size.divisor(), middle), size + ": as wide as the cell, it already does");
			assertEquals(middle, size.inset(1, 0), size + ": a crank alone goes to the middle");
			assertEquals(middle - 1, size.inset(3, 1), size + ": three wide with the crank in the middle");
		}
		// Seven wide in three cells: one block to each side
		assertEquals(1, PackSize.THIRD.inset(7, 3));
		// A crank at the design's edge comes as far over as there is room for
		assertEquals(1, PackSize.FIFTH.inset(4, 0));
		// Five wide in two cells cannot have it, and neither place is nearer
		assertEquals(0, PackSize.THIRD.inset(5, 2));
	}

	@Test
	void liningTheShaftUpNeverTakesAnotherCellAndNoPlaceIsNearer() {
		for (PackSize size : PackSize.values())
			for (int edge = 1; edge <= 40; edge++)
				for (int shaft = 0; shaft < edge; shaft++) {
					int inset = size.inset(edge, shaft);
					String at = size + ", " + edge + " wide, shaft at " + shaft;
					assertTrue(inset >= 0 && inset + edge <= size.footprint(edge, 1, 1)[0] * size.divisor(), at + " stays in its cells");
					for (int other = 0; other <= size.spare(edge); other++)
						assertTrue(offMiddle(size, shaft + inset) <= offMiddle(size, shaft + other), at + " is nearer at " + other);
				}
	}

	private static int offMiddle(PackSize size, int offset) {
		return Math.abs(offset % size.divisor() - size.divisor() / 2);
	}

	@Test
	void aDesignWithNothingToLineUpStandsInTheMiddle() {
		assertEquals(0, PackSize.THIRD.inset(3));
		assertEquals(1, PackSize.THIRD.inset(7));
		assertEquals(0, PackSize.THIRD.inset(5));
		assertEquals(4, PackSize.NINTH.inset(1));
		assertEquals(2, PackSize.NINTH.inset(4));
	}

	@Test
	void anEdgeBelowOneBlockIsRefused() {
		assertThrows(IllegalArgumentException.class, () -> PackSize.THIRD.footprint(0, 1, 1));
		assertThrows(IllegalArgumentException.class, () -> PackSize.THIRD.footprint(1, -2, 1));
	}

	@Test
	void aSizeIsFoundByNameInAnyCase() {
		assertEquals(PackSize.FIFTH, PackSize.byName("Fifth"));
		assertEquals(PackSize.NINTH, PackSize.byName("NINTH"));
		assertNull(PackSize.byName("half"));
		assertNull(PackSize.byName(""));
	}
}
