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
	void itIsTurningFromTheStartAndAStallIsTurnedOverAfterThirtyTicks() {
		BenchRun run = run(null);
		assertEquals(300, run.rpm(), 1e-6);
		assertFalse(run.stalled());
		ticks(run, 100, 1, 0);
		// Barely open and held hard, it stops
		int waited = 0;
		while (!run.stalled() && waited++ < 4000)
			run.tick(1e-9, 1);
		assertTrue(run.stalled());
		for (int tick = 0; tick < 28; tick++) {
			run.tick(1e-9, 1);
			assertTrue(run.stalled(), "Still standing after " + tick);
		}
		run.tick(1e-9, 1);
		assertFalse(run.stalled(), "The thirtieth tick turns it over");
	}

	@Test
	void withTheThrottleShutItIsNeverTurnedOver() {
		BenchRun run = run(null);
		ticks(run, 2000, 0, 0.5);
		for (int tick = 0; tick < 100; tick++) {
			run.tick(0, 0);
			assertTrue(run.stalled(), "Standing at tick " + tick);
		}
		run.tick(Double.NaN, Double.NaN);
		assertTrue(Double.isFinite(run.rpm()), "A control that is no number is off");
	}

	@Test
	void theBrakeFullyOnIsTheTorqueWhereThePowerPeaks() {
		BenchRun run = run(null);
		run.tick(1, 0);
		assertEquals(0, run.fullLoad(), "Not before the whole curve is taken");
		ticks(run, 100, 1, 0);
		assertEquals(BenchRun.torqueAtMostPower(Dynamometer.torqueCurve(four(null), 256)), run.fullLoad(), 1e-9);
		assertTrue(run.fullLoad() > 0);
	}

	@Test
	void mostPowerIsFoundAtAnySpeedOfACurve() {
		double[] curve = new double[Dynamometer.SPEEDS.length];
		curve[1] = 100;
		int fast = curve.length - 2;
		curve[fast] = 90;
		curve[fast + 1] = 1;
		assertTrue(90 * Dynamometer.speed(fast) > 100 * Dynamometer.speed(1), "The later one makes more power");
		assertEquals(90, BenchRun.torqueAtMostPower(curve));
		assertEquals(0, BenchRun.torqueAtMostPower(new double[4]));
	}

	@Test
	void theForecastStartsWarmAndReadsFortyTicksWarmAndFortySettled() {
		EngineSimulation live = four(PackSize.QUARTER);
		live.thermal()
			.setTemperature(Thermal.OVERHEATING);
		SustainedRating rating = new SustainedRating(live, RPM);
		assertEquals(Thermal.NORMAL, rating.temperature());

		EngineSimulation rig = Dynamometer.rig(live, false);
		rig.thermal()
			.setTemperature(Thermal.NORMAL);
		BenchCooling.match(live, rig);
		double omega = EngineSimulation.rpmToOmega(RPM);
		double fresh = 0, settled = 0;
		for (int tick = 1; tick <= 1320; tick++) {
			if (tick == 121)
				rig.setThermalLive(true);
			rig.tickDriven(omega, live.direction());
			if (tick > 80 && tick <= 120)
				fresh += rig.netTorque() / 40;
			if (tick > 1280)
				settled += rig.netTorque() / 40;
		}

		assertFalse(rating.advance(120));
		assertEquals(Thermal.NORMAL, rating.temperature(), "Held warm until the first figure is read");
		assertEquals(fresh, rating.fresh(), 1e-9);
		assertFalse(rating.advance(SustainedRating.TICKS - 121));
		assertTrue(rating.advance(1));
		assertEquals(settled / fresh, rating.held(), 1e-9);
		assertTrue(rating.advance(100));
		assertEquals(settled / fresh, rating.held(), 1e-9, "A run that is over reads nothing more");
	}

	@Test
	void anEngineThatMakesNoTorqueLosesNone() {
		assertEquals(1, forecast(new EngineSimulation(List.of(), 2.4, 0, 0)).held());
	}

	@Test
	void aCopysCoolingIsKeptFilledAndDrawsNothingFromTheRealPan() {
		double[] quality = {1};
		double[] drawn = {0};
		EngineSimulation live = four(null);
		live.setCoolant(new CoolantSupply() {
			@Override
			public double draw(double mb) {
				drawn[0] += mb;
				return mb;
			}

			@Override
			public double quality() {
				return quality[0];
			}
		});
		EngineSimulation copy = Dynamometer.rig(live, false);
		BenchCooling.match(live, copy);
		assertEquals(1, copy.coolant()
			.quality());
		assertEquals(5, copy.coolant()
			.draw(5));
		quality[0] = 0;
		assertEquals(0, copy.coolant()
			.draw(5), "A dry pan stays dry");
		assertEquals(0, drawn[0]);
	}

	@Test
	void aRatingCopyTurnsTheSameWayAndHoldsItsTemperature() {
		EngineSimulation live = four(PackSize.EIGHTH);
		live.restore(0, 0, -1);
		EngineSimulation copy = Dynamometer.rig(live, false);
		assertEquals(-1, copy.direction());
		double before = copy.thermal()
			.temperature();
		for (int tick = 0; tick < 400; tick++)
			copy.tickDriven(EngineSimulation.rpmToOmega(RPM), -1);
		assertEquals(before, copy.thermal()
			.temperature());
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
