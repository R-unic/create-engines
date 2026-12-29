package com.createengines.content.cylinder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.createengines.engine.sim.CamProfile;

/** The marks a two-stroke's effects read: the flash at top dead centre, the smoke as its exhaust opens. */
class TwoStrokeLookTest {

	@Test
	void theCrankcaseCycleStartsAtBottomDeadCentreAndTurnsTwiceTheCrank() {
		assertEquals(360, TwoStrokeLook.crankcaseCycle(0), 1e-9);
		assertEquals(0, TwoStrokeLook.crankcaseCycle(180), 1e-9);
		assertEquals(540, TwoStrokeLook.crankcaseCycle(90), 1e-9);
		assertEquals(180, TwoStrokeLook.crankcaseCycle(270), 1e-9);
	}

	@Test
	void topDeadCentreFiresAndTheOpeningExhaustPuffs() {
		for (CamProfile ports : new CamProfile[] {CamProfile.CRANKCASE, CamProfile.UNIFLOW}) {
			assertEquals(360, TwoStrokeLook.of(360, ports), 1e-9);
			assertEquals(CamProfile.BASIC.exhaustOpen(), TwoStrokeLook.of(ports.exhaustOpen(), ports), 1e-9);
			// The charge is drawn from the bottom until the exhaust shuts, and squeezed after it
			assertEquals(0, TwoStrokeLook.of(0, ports), 1e-9);
			assertEquals(180, TwoStrokeLook.of(ports.exhaustClose(), ports), 1e-9);
		}
	}

	@Test
	void theMarksNeverRunBackwards() {
		for (CamProfile ports : new CamProfile[] {CamProfile.CRANKCASE, CamProfile.UNIFLOW}) {
			double last = 0;
			for (int cycle = 0; cycle < 720; cycle++) {
				double look = TwoStrokeLook.of(cycle, ports);
				assertTrue(look >= last - 1e-9 && look < 720, "at " + cycle + ": " + look + " after " + last);
				last = look;
			}
		}
	}
}
