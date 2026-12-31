package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.createengines.content.pack.PackSize;

/**
 * Benchtop designer (docs/ROADMAP-3.0.md): a packed engine's size is applied to each cylinder from outside the simulation,
 * as {@link PartStats} scales, and to the block's heat as a share of its surface. This holds that the scales of each size
 * (1/3, 1/5 and 1/9) are accepted by {@link CylinderSpec} and give an engine that runs at the output share the size
 * promises.
 */
class PackScaleTest {

	@AfterEach
	void resetTuning() {
		Tuning.reset();
	}

	/** A cylinder scaled to a share of itself: swept volume and the fuel a shot holds, with friction following. */
	private static PartStats at(double output) {
		return new PartStats(1, 1, 1, output, 1, 1, output, output, 1, output, 1);
	}

	/** The best torque on the dyno and the best power, which is what the stress capacity follows. */
	private static double[] peak(PartStats stats) {
		Camshaft cam = new Camshaft();
		List<CylinderModel> models = new ArrayList<>();
		for (int i = 0; i < 4; i++) {
			double fire = i * 180d;
			CylinderModel model = new CylinderModel(stats.apply(CylinderSpec.CRUDE), CamProfile.BASIC, fire % 360, cam,
				fire / 2);
			model.fuelSupply = MixtureTest.unlimited(FuelSpec.GASOLINE);
			model.metering = 2;
			model.airMatch = 1;
			model.ignition = IgnitionSource.UNLIMITED;
			models.add(model);
		}
		EngineSimulation sim = new EngineSimulation(models, 2.4, 0.09);
		for (CylinderModel model : models)
			model.resetGas(0);
		double[] curve = Dynamometer.torqueCurve(sim);
		double[] best = new double[2];
		for (int i = 0; i < curve.length; i++) {
			best[0] = Math.max(best[0], curve[i]);
			best[1] = Math.max(best[1], curve[i] * Dynamometer.SPEEDS[i]);
		}
		return best;
	}

	@Test
	void everyPackSizeGivesAnEngineThatRunsAtTheOutputItWasGiven() {
		double[] full = peak(PartStats.NONE);
		double[] previous = full;
		for (PackSize size : PackSize.values()) {
			double output = size.figures()
				.output();
			double[] packed = peak(size.figures()
				.scale()
				.stats());
			assertTrue(packed[0] > 0 && packed[0] < previous[0], "output should fall with size at " + output);
			assertEquals(output, packed[0] / full[0], 0.10 * output, "torque should follow the output share " + output);
			assertEquals(output, packed[1] / full[1], 0.10 * output, "power should follow the output share " + output);
			previous = packed;
		}
	}

	@Test
	void theScalesAPackNeedsPassTheSpecAndAreNeverClampedAwayFromWhatWasAsked() {
		for (double size : new double[] {1 / 3.0, 0.2, 1 / 9.0}) {
			CylinderSpec spec = at(size).apply(CylinderSpec.CRUDE);
			assertEquals(CylinderSpec.CRUDE.displacement() * size, spec.displacement(), 1e-12);
			assertEquals(CylinderSpec.CRUDE.maxFuelPerShot() * size, spec.maxFuelPerShot(), 1e-12);
			assertEquals(CylinderSpec.CRUDE.compressionRatio(), spec.compressionRatio(), 1e-12);
		}
	}
}
