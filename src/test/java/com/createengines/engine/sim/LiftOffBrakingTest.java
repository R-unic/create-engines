package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** {@code crankshaft.liftOffBraking}: a closed throttle or rack loses speed sooner, to the speed it would have settled at anyway. */
class LiftOffBrakingTest {

	private static final double MAX_OMEGA = EngineSimulation.rpmToOmega(256);
	/** The Throttle Body's shipped idle stop. */
	private static final double IDLE = 0.2;

	private static final Consumer<CylinderModel> THROTTLE_SHUT = model -> {
		model.intakeFactor = IDLE;
		model.fuelTrim = Throttle.fuelTrim(IDLE);
	};
	private static final Consumer<CylinderModel> RACK_HALF = model -> model.rack = 0.5;

	private List<CylinderModel> models;

	@BeforeEach
	@AfterEach
	void reset() {
		Tuning.reset();
	}

	/** An even six, settled at full throttle. */
	private EngineSimulation running(FuelSpec fuel) {
		Camshaft cam = new Camshaft();
		models = new ArrayList<>();
		for (int i = 0; i < 6; i++) {
			double fire = i * 120d;
			CylinderModel model = new CylinderModel(CylinderSpec.CRUDE, CamProfile.BASIC, fire % 360, cam, fire / 2);
			model.fuelSupply = MixtureTest.unlimited(fuel);
			model.ignition = fuel.needsSpark() ? IgnitionSource.UNLIMITED : IgnitionSource.NONE;
			models.add(model);
		}
		EngineSimulation engine = new EngineSimulation(models, 2.4, 0.09);
		for (CylinderModel model : models)
			model.resetGas(0);
		engine.restore(0, EngineSimulation.rpmToOmega(80), 1);
		run(engine, 1500);
		return engine;
	}

	private static void run(EngineSimulation engine, int ticks) {
		for (int i = 0; i < ticks; i++)
			engine.tickFree(0, MAX_OMEGA);
	}

	/** What a lifted engine did: the ticks to get four fifths of the way down, where it settled and the lowest it got. */
	private record Fall(int ticks, double settled, double lowest) {
	}

	private Fall fall(FuelSpec fuel, double strength, Consumer<CylinderModel> lift) {
		Tuning.liftOffBraking = strength;
		EngineSimulation engine = running(fuel);
		double top = engine.rpm();
		models.forEach(lift);
		double[] rpm = new double[3000];
		double lowest = top;
		for (int i = 0; i < rpm.length; i++) {
			engine.tickFree(0, MAX_OMEGA);
			rpm[i] = engine.rpm();
			lowest = Math.min(lowest, rpm[i]);
		}
		double settled = 0;
		for (int i = rpm.length - 400; i < rpm.length; i++)
			settled += rpm[i] / 400;
		int ticks = 0;
		while (rpm[ticks] > settled + (top - settled) * 0.2)
			ticks++;
		return new Fall(ticks, settled, lowest);
	}

	@Test
	void aClosedThrottleLosesSpeedFarSoonerAndSettlesWhereItDid() {
		for (FuelSpec fuel : new FuelSpec[] { FuelSpec.DIESEL, FuelSpec.GASOLINE }) {
			Fall coasting = fall(fuel, 1, THROTTLE_SHUT);
			Fall braked = fall(fuel, 3, THROTTLE_SHUT);
			assertTrue(braked.ticks() * 2 < coasting.ticks(), braked + " against " + coasting);
			assertEquals(coasting.settled(), braked.settled(), coasting.settled() * 0.02, fuel.toString());
			assertTrue(braked.lowest() > coasting.lowest() * 0.93, "no deep dip: " + braked + " against " + coasting);
		}
	}

	@Test
	void aClosedRackIsBrakedToo() {
		Fall coasting = fall(FuelSpec.DIESEL, 1, RACK_HALF);
		Fall braked = fall(FuelSpec.DIESEL, 3, RACK_HALF);
		assertTrue(braked.ticks() * 3 < coasting.ticks() * 2, braked + " against " + coasting);
	}

	@Test
	void anEngineNobodyLiftsRunsExactlyAsItDid() {
		double[] omega = new double[2];
		for (int i = 0; i < 2; i++) {
			Tuning.liftOffBraking = i == 0 ? 1 : 5;
			EngineSimulation engine = running(FuelSpec.DIESEL);
			// A load that drags it down, then a throttle set part open before the run and opened further
			for (int tick = 0; tick < 100; tick++)
				engine.tickFree(1, MAX_OMEGA);
			run(engine, 300);
			omega[i] = engine.omega();
		}
		assertEquals(omega[0], omega[1]);
	}

	/** Speed after a second of a governor's rack held shut, braked or not as a governor turned down is. */
	private double afterGovernorShuts(boolean told) {
		EngineSimulation engine = running(FuelSpec.DIESEL);
		models.forEach(model -> model.governor = 0.3);
		if (told)
			engine.liftOff(60);
		run(engine, 20);
		return engine.rpm();
	}

	@Test
	void aGovernorTurnedDownBrakesAsAThrottleDoes() {
		double coasted = afterGovernorShuts(false), braked = afterGovernorShuts(true);
		assertTrue(braked < coasted - 3, braked + " against " + coasted);
	}

	@Test
	void aGovernorTurnedStraightBackUpStopsBraking() {
		EngineSimulation engine = running(FuelSpec.DIESEL);
		double pressedOn = engine.rpm();
		models.forEach(model -> model.governor = 0.3);
		engine.liftOff(60);
		engine.pressOn(pressedOn);
		run(engine, 20);
		assertEquals(afterGovernorShuts(false), engine.rpm(), 1, "as if it had never been turned down");
	}

	/** A real governor turned from 150 to 100 RPM on a quick crank: ticks to get near, and the lowest it got. */
	private double[] turnedDown(double strength) {
		Tuning.liftOffBraking = strength;
		Tuning.revResponse = 4;
		EngineSimulation engine = running(FuelSpec.DIESEL);
		Governor governor = new Governor();
		double near = -1, lowest = 1000;
		for (int tick = 0; tick < 1200; tick++) {
			if (tick == 600)
				engine.liftOff(100);
			double position = governor.update(engine.rpm(), tick < 600 ? 150 : 100, EngineSimulation.TICK);
			for (CylinderModel model : models)
				model.governor = position;
			engine.tickFree(1, MAX_OMEGA);
			if (tick >= 600) {
				lowest = Math.min(lowest, engine.rpm());
				if (near < 0 && engine.rpm() < 110)
					near = tick - 600;
			}
		}
		assertEquals(100, engine.rpm(), 3, "held at the new speed");
		return new double[] { near, lowest };
	}

	@Test
	void aGovernorTurnedDownGetsThereSoonerWithoutDivingUnderIt() {
		double[] coasted = turnedDown(1), braked = turnedDown(3);
		assertTrue(braked[0] < coasted[0] * 0.75, braked[0] + " ticks against " + coasted[0]);
		assertTrue(braked[1] > coasted[1] * 0.96, "lowest " + braked[1] + ", unbraked " + coasted[1]);
	}

	/** Cranking torque and speed while something outside turns a lifted engine at 200 RPM. */
	@Test
	void aCrankSomethingElseTurnsIsNotBraked() {
		double[] torque = new double[2];
		for (int i = 0; i < 2; i++) {
			Tuning.liftOffBraking = i == 0 ? 1 : 5;
			EngineSimulation engine = running(FuelSpec.DIESEL);
			models.forEach(model -> model.rack = 0);
			for (int tick = 0; tick < 100; tick++) {
				engine.tickCranked(0, MAX_OMEGA, EngineSimulation.rpmToOmega(200), 1);
				torque[i] += engine.crankingTorque();
			}
			assertTrue(torque[i] > 0, "held up by the clutch");
		}
		assertEquals(torque[0], torque[1]);
	}

	/** A clutch turning no faster than a stopped crank is not turning it, so the brake is still there. */
	@Test
	void aClutchAtAStandstillSpeedDoesNotStopTheBraking() {
		double[] omega = new double[2];
		for (int i = 0; i < 2; i++) {
			EngineSimulation engine = running(FuelSpec.DIESEL);
			models.forEach(THROTTLE_SHUT);
			for (int tick = 0; tick < 40; tick++)
				engine.tickCranked(0, MAX_OMEGA, i == 0 ? 0 : EngineSimulation.rpmToOmega(2), 1);
			omega[i] = engine.omega();
		}
		assertEquals(omega[0], omega[1]);
	}

	@Test
	void anEngineThatIsMissingIsNotBraked() {
		double[] omega = new double[2];
		for (int i = 0; i < 2; i++) {
			Tuning.liftOffBraking = i == 0 ? 1 : 5;
			EngineSimulation engine = running(FuelSpec.GASOLINE);
			// Metered too lean to light, then the throttle shut on it
			models.forEach(model -> model.metering = 0.1);
			run(engine, 40);
			models.forEach(THROTTLE_SHUT);
			run(engine, 40);
			assertFalse(models.get(0)
				.lastCycle().result.fired(), "missing");
			omega[i] = engine.omega();
		}
		assertEquals(omega[0], omega[1]);
	}

	@Test
	void aRebuiltEngineGoesOnBraking() {
		EngineSimulation old = running(FuelSpec.DIESEL);
		models.forEach(THROTTLE_SHUT);
		run(old, 10);
		List<CylinderModel> before = models;
		double[] rpm = new double[2];
		for (int i = 0; i < 2; i++) {
			EngineSimulation rebuilt = running(FuelSpec.DIESEL);
			models.forEach(THROTTLE_SHUT);
			for (int c = 0; c < models.size(); c++)
				models.get(c)
					.copyStateFrom(before.get(c));
			rebuilt.restore(old.angle(), old.omega(), 1);
			if (i == 1)
				rebuilt.carryMeanSpeed(old);
			run(rebuilt, 10);
			rpm[i] = rebuilt.rpm();
		}
		assertTrue(rpm[1] < rpm[0] - 0.5, rpm[1] + " carried, " + rpm[0] + " not");
	}

	/** The speed one tick takes off an engine cranked again on the closed pedal it stalled on. */
	private double lostAfterRestart(double strength) {
		Tuning.liftOffBraking = 5;
		EngineSimulation engine = running(FuelSpec.DIESEL);
		models.forEach(THROTTLE_SHUT);
		for (int tick = 0; tick < 1500; tick++) {
			engine.tickFree(0, MAX_OMEGA);
			assertFalse(engine.isStopped(), "stalled after " + tick);
		}
		// Braked all the way down to where the fuel is shut off too
		models.forEach(model -> model.rack = 0);
		run(engine, 3000);
		assertTrue(engine.isStopped());
		Tuning.liftOffBraking = strength;
		engine.restore(0, EngineSimulation.rpmToOmega(200), 1);
		double before = engine.omega();
		engine.tickFree(0, MAX_OMEGA);
		return before - engine.omega();
	}

	@Test
	void theStrongestBrakingStallsNothingAndAStoppedEngineForgetsIt() {
		assertEquals(lostAfterRestart(1), lostAfterRestart(5));
	}
}
