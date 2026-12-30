package com.createengines.content.effects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ColdAirTest {

	private static ExhaustLook smoke(float grey) {
		return new ExhaustLook(2, grey, grey, grey, 0.4f, 1, 0.2f, 0.3f, 40, 0, 0);
	}

	@Test
	void coldBiomesAndHeightChillIt() {
		assertEquals(0, ColdAir.chill(0.8f, 64), "a plain");
		assertEquals(0, ColdAir.chill(2f, 64), "a desert or the Nether");
		assertEquals(0, ColdAir.chill(0.5f, 64), "the End");
		assertTrue(ColdAir.chill(0.25f, 64) > 0 && ColdAir.chill(0.25f, 64) < 0.4f, "a taiga");
		assertTrue(ColdAir.chill(0, 64) > 0.6f, "a snowy plain");
		assertEquals(1, ColdAir.chill(-0.7f, 64), "frozen peaks");
		assertTrue(ColdAir.chill(0.8f, 320) > 0.5f, "the build limit over a plain");
		assertEquals(ColdAir.chill(0.8f, 0), ColdAir.chill(0.8f, 128));
	}

	@Test
	void coldAirMakesAWhiterThickerLongerPlume() {
		ExhaustLook warm = smoke(0.44f);
		ExhaustLook cold = warm.inColdAir(1);
		assertTrue(cold.red() > 0.8f, "white: " + cold.red());
		assertTrue(cold.alpha() > warm.alpha() && cold.scale() > warm.scale() && cold.lifetime() > warm.lifetime());
		assertEquals(warm.puffs(), cold.puffs());
		assertEquals(warm.speed(), cold.speed());
		assertSame(warm, warm.inColdAir(0));
		assertSame(ExhaustLook.NOTHING, ExhaustLook.NOTHING.inColdAir(1));
	}

	@Test
	void sootStaysDark() {
		assertTrue(smoke(0.05f).inColdAir(1)
			.red() < 0.2f);
	}
}
