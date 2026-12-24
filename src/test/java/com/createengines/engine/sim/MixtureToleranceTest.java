package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.junit.jupiter.api.Test;

/** Plant oil forgives a poor mixture (3.0): it gets back part of what a lean or rich charge costs, and nothing else moves. */
class MixtureToleranceTest {

	@Test
	void insideTheBandNothingChanges() {
		for (double equivalence = Mixture.LEAN_BAND; equivalence <= Mixture.RICH_BAND; equivalence += 0.05) {
			assertEquals(Mixture.efficiency(equivalence), Mixture.efficiency(equivalence, 0.75));
			assertEquals(Mixture.flameSpeed(equivalence), Mixture.flameSpeed(equivalence, 0.75));
		}
	}

	@Test
	void outsideTheBandTheShareForgivenComesBack() {
		for (double equivalence : new double[] { 0.5, 0.7, 1.5, 2.5 }) {
			double lost = 1 - Mixture.efficiency(equivalence);
			assertEquals(1 - lost * 0.25, Mixture.efficiency(equivalence, 0.75), 1e-12);
			double slower = 1 - Mixture.flameSpeed(equivalence);
			assertEquals(1 - slower * 0.25, Mixture.flameSpeed(equivalence, 0.75), 1e-12);
			assertEquals(Mixture.efficiency(equivalence), Mixture.efficiency(equivalence, 0));
			assertEquals(1, Mixture.efficiency(equivalence, 7), 1e-12, "no more than all of it comes back");
		}
	}

	@Test
	void onlyPlantOilForgives() {
		assertEquals(0.75, FuelSpec.PLANT_OIL.mixtureTolerance());
		for (FuelSpec fuel : new FuelSpec[] { FuelSpec.DIESEL, FuelSpec.BIODIESEL, FuelSpec.GASOLINE, FuelSpec.ETHANOL,
			FuelSpec.KEROSENE, FuelSpec.METHANOL, FuelSpec.NAPHTHA })
			assertEquals(0, fuel.mixtureTolerance(), fuel.toString());
	}

	@Test
	void bothEndsOfTheRangeAreSoundFigures() {
		for (double good : new double[] { 0, 1 })
			assertTrue(FuelCheck.problems(FuelSpec.DIESEL.withMixtureTolerance(good))
				.isEmpty(), "" + good);
	}

	@Test
	void aBadFigureIsReportedAndHeld() {
		for (double bad : new double[] { -1, 2, Double.NaN, Double.POSITIVE_INFINITY }) {
			FuelSpec fuel = FuelSpec.DIESEL.withMixtureTolerance(bad);
			assertTrue(FuelCheck.problems(fuel)
				.toString()
				.contains("mixture_tolerance"), "" + bad);
			double held = fuel.usable()
				.mixtureTolerance();
			assertTrue(held >= 0 && held <= 1, bad + " was held as " + held);
		}
	}

	private static double peak(FuelSpec fuel, double metering) {
		Camshaft cam = new Camshaft();
		List<CylinderModel> models = new ArrayList<>();
		for (int i = 0; i < 4; i++) {
			double fire = i * 180d;
			CylinderModel model = new CylinderModel(CylinderSpec.build(false, false, false, false), CamProfile.BASIC, fire % 360, cam,
				fire / 2);
			model.fuelSupply = MixtureTest.unlimited(fuel);
			model.airMatch = 0;
			model.metering = metering;
			models.add(model);
		}
		EngineSimulation sim = new EngineSimulation(models, 2.4, 0.09);
		for (CylinderModel model : models)
			model.resetGas(0);
		double best = 0;
		for (double torque : Dynamometer.torqueCurve(sim))
			best = Math.max(best, torque);
		return best;
	}

	/** The table the author is shown: a crude four on plant oil by injector setting, with and without the tolerance. */
	@Test
	void printsWhatTheToleranceIsWorth() {
		FuelSpec before = FuelSpec.PLANT_OIL.withMixtureTolerance(0);
		StringBuilder table = new StringBuilder("PLANT OIL TOLERANCE TABLE (peak torque, injector setting, before, now, change)\n");
		for (double metering : new double[] { 0.4, 0.5, 0.6, 0.8, 1, 1.2, 1.5, 2 }) {
			double was = peak(before, metering);
			double now = peak(FuelSpec.PLANT_OIL, metering);
			table.append(String.format(Locale.ROOT, "%.1f\t%.3f\t%.3f\t%+.1f%%%n", metering, was, now, (now / was - 1) * 100));
			assertTrue(now >= was * 0.999, "never worse, at " + metering);
		}
		System.out.println(table);
	}
}
