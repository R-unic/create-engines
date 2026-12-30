package com.createengines.content.effects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class GroundWashTest {

	@Test
	void anIdleStirsNothingAndAHardPullDoes() {
		assertEquals(0, GroundWash.strength(0, 1, 1));
		assertEquals(0, GroundWash.strength(0.1f, 0.2f, 0), "idle");
		assertTrue(GroundWash.strength(0.5f, 0.8f, 0) > 0.3f);
		assertEquals(GroundWash.strength(0.5f, 0.8f, 0), GroundWash.strength(-0.5f, 0.8f, 0));
		assertTrue(GroundWash.strength(0.5f, 0.8f, 1) > GroundWash.strength(0.5f, 0.8f, 0), "boost blows harder");
		assertEquals(1, GroundWash.strength(2, 2, 3), 1e-6);
	}

	@Test
	void itReachesFurtherAndFadesWithDistance() {
		assertEquals(0, GroundWash.reach(0));
		assertTrue(GroundWash.reach(1) > GroundWash.reach(0.3f));
		assertEquals(3.5f, GroundWash.reach(1), 1e-4);
		assertEquals(1, GroundWash.at(1, 0), 1e-6);
		assertTrue(GroundWash.at(1, 3) > 0 && GroundWash.at(1, 3) < 0.6f);
		assertEquals(0, GroundWash.at(1, 4));
		assertEquals(0, GroundWash.at(0, 0));
	}
}
