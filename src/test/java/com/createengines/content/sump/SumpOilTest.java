package com.createengines.content.sump;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SumpOilTest {

	@Test
	void theSurfaceStandsAsDeepAsThePanIsFull() {
		assertEquals(SumpOil.FLOOR, SumpOil.surface(0));
		assertEquals((SumpOil.FLOOR + SumpOil.BRIM) / 2, SumpOil.surface(0.5f), 1e-4);
		assertEquals(SumpOil.BRIM, SumpOil.surface(1), 1e-4);
		assertEquals(SumpOil.BRIM, SumpOil.surface(2), 1e-4);
		assertTrue(SumpOil.surface(0.001f) > SumpOil.FLOOR + 0.2f, "a drop of oil still shows");
	}

	private static float slop(float share, boolean turning, float roughness) {
		float most = 0;
		for (int time = 0; time < 200; time++)
			for (int x = -1; x <= 1; x += 2)
				for (int z = -1; z <= 1; z += 2) {
					float corner = SumpOil.corner(share, x, z, time, turning, roughness);
					assertTrue(corner >= SumpOil.FLOOR && corner <= SumpOil.BRIM, "kept in the pan: " + corner);
					most = Math.max(most, Math.abs(corner - SumpOil.surface(share)));
				}
		return most;
	}

	@Test
	void oilLiesLevelInAStillEngineAndSlopsInARoughOne() {
		assertEquals(0, slop(0.5f, false, 0.4f));
		float smooth = slop(0.5f, true, 0);
		float rough = slop(0.5f, true, 0.3f);
		assertTrue(smooth > 0 && smooth < 0.2f, "a ripple: " + smooth);
		assertTrue(rough > 1, "a slop: " + rough);
		slop(1, true, 1);
		slop(0.01f, true, 1);
		assertEquals(0, slop(0, true, 0.3f));
	}

	/** A line of pans slops as one surface: the points where two pans meet lie at one place on it. */
	@Test
	void aLineOfPansSlopsAsOneSurface() {
		float sides = 2.25f;
		assertEquals(-1, SumpOil.along(sides, sides, 0, 1), 1e-6);
		assertEquals(1, SumpOil.along(16 - sides, sides, 0, 1), 1e-6);
		assertEquals(-1, SumpOil.along(sides, sides, 0, 3), 1e-6);
		assertEquals(1, SumpOil.along(16 - sides, sides, 2, 3), 1e-6);
		assertEquals(SumpOil.along(16, sides, 0, 3), SumpOil.along(0, sides, 1, 3), 1e-6);
		assertEquals(0, SumpOil.along(8, sides, 1, 3), 1e-6);
	}

	@Test
	void spentOilIsDarker() {
		for (int channel = 0; channel < 3; channel++) {
			assertEquals(1, SumpOil.darkening(1, channel));
			assertTrue(SumpOil.darkening(0.5f, channel) < 0.7f);
			assertTrue(SumpOil.darkening(0, channel) < SumpOil.darkening(0.5f, channel));
			assertTrue(SumpOil.darkening(-1, channel) > 0);
		}
	}
}
