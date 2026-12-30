package com.createengines.content;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.createengines.engine.sim.CylinderModel;

/** A drawn cam lobe's nose is against its follower exactly when the simulation lifts it. */
class CamPhaseTest {

	@Test
	void theNoseIsAgainstItsFollowerWhenTheLiftPeaks() {
		for (double peak : new double[] {100, 315, 470, 630}) {
			for (double lobe = 0; lobe < 360; lobe += 45) {
				double travelled = (lobe + (peak - 360) / 2 + 360) % 360;
				assertEquals(peak % 720, CylinderModel.camCycleAngle(travelled, lobe), 1e-9, "the lift peaks here");
				for (double sense : new double[] {1, -1}) {
					float nose = CamPhase.noseAngle(90, sense, travelled - lobe, peak);
					assertEquals(0, Math.IEEEremainder(nose - 90, 360), 1e-4, "nose at the follower, peak " + peak);
				}
			}
		}
	}
}
