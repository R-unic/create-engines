package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.createengines.content.pack.PackSize;

/** The benchtop designer's two runs of a design: the heat forecast ({@link SustainedRating}) and the test run ({@link BenchRun}). */
class BenchRunTest {

	private static final double RPM = 160;

	@AfterEach
	void resetTuning() {
		Tuning.reset();
	}

	/** A precision four as a pack of {@code size} runs it, or as it stands in the world for null. */
	private static EngineSimulation four(PackSize size) {
		CylinderSpec precision = CylinderSpec.build(true, true, true, true);
		CylinderSpec spec = size == null ? precision
			: size.figures()
				.scale()
				.stats()
				.apply(precision);
		Camshaft cam = new Camshaft();
		List<CylinderModel> models = new ArrayList<>();
		for (int i = 0; i < 4; i++) {
			double fire = i * 180d;
			CylinderModel model = new CylinderModel(spec, CamProfile.BASIC, fire % 360, cam, fire / 2);
			model.fuelSupply = MixtureTest.unlimited(FuelSpec.GASOLINE);
			model.metering = 2;
			model.airMatch = 1;
			model.ignition = IgnitionSource.UNLIMITED;
			models.add(model);
		}
		EngineSimulation sim = new EngineSimulation(models, 2.4, 0.09);
		for (CylinderModel model : models)
			model.resetGas(0);
		if (size != null)
			sim.thermal()
				.setSurface(size.figures()
					.cooling());
		return sim;
	}

	private static SustainedRating forecast(EngineSimulation engine) {
		SustainedRating rating = new SustainedRating(engine, RPM);
		while (!rating.advance(100)) {
		}
		return rating;
	}

	/** A radiator that counts what is boiled off it. */
	private static final class Counted implements Radiator.Supply {
		double boiled;

		@Override
		public int count() {
			return 1;
		}

		@Override
		public double quality(int i) {
			return 1;
		}

		@Override
		public double airflow(int i) {
			return 1;
		}

		@Override
		public void ran(int i, double shed, double boiledOff) {
			boiled += boiledOff;
		}
	}

	@Test
	void aFullSizeEngineKeepsItsTorqueAndASmallPackLosesSomeToHeat() {
		SustainedRating full = forecast(four(null));
		assertTrue(full.held() > 0.98, "The full-size engine keeps " + full.held());
		assertTrue(full.temperature() < Thermal.HOT, "and runs at " + full.temperature());
		SustainedRating packed = forecast(four(PackSize.QUARTER));
		assertTrue(packed.held() < 0.92, "A quarter pack keeps " + packed.held());
		assertTrue(packed.temperature() > Thermal.OVERHEATING, "since it runs at " + packed.temperature());
		assertTrue(packed.fresh() > 0 && packed.fresh() < full.fresh());
	}

	@Test
	void theForecastIsNotSaidBeforeTheRunIsOver() {
		SustainedRating rating = new SustainedRating(four(PackSize.QUARTER), RPM);
		assertFalse(rating.advance(10));
		assertEquals(1, rating.held());
		assertEquals(0, rating.fresh());
		assertTrue(rating.advance(SustainedRating.TICKS));
	}

	@Test
	void aRadiatorHelpsAndNothingIsTakenFromTheEngineItself() {
		double bare = forecast(four(PackSize.QUARTER)).held();
		EngineSimulation engine = four(PackSize.QUARTER);
		Counted radiator = new Counted();
		engine.setRadiators(radiator);
		double temperature = engine.thermal()
			.temperature();
		double angle = engine.angle();
		SustainedRating cooled = forecast(engine);
		assertTrue(cooled.held() > bare, "Cooled it keeps " + cooled.held() + ", bare " + bare);
		assertEquals(0, radiator.boiled, "No coolant boils off the real radiator");
		assertEquals(temperature, engine.thermal()
			.temperature());
		assertEquals(angle, engine.angle());
	}

	private static BenchRun run(PackSize size) {
		return new BenchRun(four(size), 256);
	}

	private static void ticks(BenchRun run, int ticks, double throttle, double load) {
		for (int i = 0; i < ticks; i++)
			run.tick(throttle, load);
	}

	@Test
	void theThrottleRevsItAndTheBrakeHoldsItBack() {
		BenchRun run = run(null);
		ticks(run, 400, 1, 0);
		double free = run.rpm();
		assertTrue(free > 200, "Unloaded it runs to " + free);
		ticks(run, 400, 1, 1);
		assertTrue(run.rpm() < free - 20, "Under its full load it turns at " + run.rpm());
		assertFalse(run.stalled());
		assertTrue(free <= 256.5, "and never past its network's limit");
	}

	@Test
	void letGoItStallsAndOpenedAgainItStarts() {
		BenchRun run = run(null);
		ticks(run, 100, 1, 0);
		ticks(run, 2000, 0, 0.5);
		assertTrue(run.stalled(), "With the throttle shut it stops: " + run.rpm());
		ticks(run, 100, 1, 0);
		assertFalse(run.stalled(), "Opened, it is turned over and runs");
	}

	@Test
	void workedHardAPackWarms() {
		BenchRun run = run(PackSize.EIGHTH);
		ticks(run, 20, 1, 0.8);
		double early = run.temperature();
		ticks(run, 800, 1, 0.8);
		assertTrue(run.temperature() > early + 0.2, "from " + early + " to " + run.temperature());
	}
}
