package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** The exact sums of the braking a lifted throttle gives; {@link LiftOffBrakingTest} has what an engine does with it. */
class OverrunTest {

	/** Fast enough for all of the braking. */
	private static final double FAST = EngineSimulation.rpmToOmega(200);
	/** The braking at the shipped strength for a cycle that fell short by one unit of work a degree. */
	private static final double FULL = 2 * 720 / (4 * Math.PI);

	@BeforeEach
	@AfterEach
	void reset() {
		Tuning.reset();
	}

	private static void turn(Overrun overrun, double workPerDegree, double degrees, double step) {
		for (double done = 0; done < degrees - 1e-9; done += step)
			overrun.turn(workPerDegree * Math.min(step, degrees - done), Math.min(step, degrees - done));
	}

	private static Overrun lifted() {
		Overrun overrun = new Overrun();
		overrun.pedal(1);
		overrun.pedal(0.5);
		return overrun;
	}

	@Test
	void shipsAtThreeTimes() {
		assertEquals(3, Tuning.liftOffBraking);
	}

	@Test
	void nothingBrakesUntilAWholeCycleHasBeenSeen() {
		Overrun overrun = lifted();
		turn(overrun, -1, 710, 10);
		assertEquals(0, overrun.torque(FAST));
		turn(overrun, -1, 10, 10);
		assertEquals(FULL, overrun.torque(FAST), 1e-9);
	}

	@Test
	void anyStepLengthAddsUpTheSame() {
		for (double step : new double[] { 4, 7, 16, 25 }) {
			Overrun overrun = lifted();
			turn(overrun, -1, 1500, step);
			assertEquals(FULL, overrun.torque(FAST), 1e-9, "steps of " + step);
		}
	}

	@Test
	void onlyAClosedPedalBrakes() {
		Overrun overrun = new Overrun();
		turn(overrun, -1, 1440, 10);
		assertEquals(0, overrun.torque(FAST), "never closed");
		overrun.pedal(0.5);
		assertEquals(0, overrun.torque(FAST), "the first reading closes nothing");
		overrun.pedal(0.5);
		assertEquals(0, overrun.torque(FAST), "held");
		overrun.pedal(0.4);
		assertEquals(FULL, overrun.torque(FAST), 1e-9, "closed");
		overrun.pedal(0.4);
		assertEquals(FULL, overrun.torque(FAST), 1e-9, "and held there");
		overrun.pedal(0.6);
		assertEquals(0, overrun.torque(FAST), "opened again");
	}

	@Test
	void noCylindersCloseNothing() {
		Overrun overrun = new Overrun();
		turn(overrun, -1, 1440, 10);
		overrun.pedal(1);
		overrun.pedal(java.util.List.of());
		overrun.pedal(0.5);
		assertEquals(0, overrun.torque(FAST));
	}

	@Test
	void aSlowCrankIsBrakedLessAndAtLastNotAtAll() {
		Overrun overrun = lifted();
		turn(overrun, -1, 720, 10);
		assertEquals(0, overrun.torque(EngineSimulation.rpmToOmega(30)));
		assertEquals(0, overrun.torque(EngineSimulation.rpmToOmega(Overrun.FREE_RPM)), 1e-12);
		assertEquals(FULL / 2, overrun.torque(EngineSimulation.rpmToOmega(90)), 1e-9);
		assertEquals(FULL, overrun.torque(EngineSimulation.rpmToOmega(Overrun.FULL_RPM)), 1e-9);
		assertEquals(FULL, overrun.torque(EngineSimulation.rpmToOmega(5000)), 1e-9);
	}

	@Test
	void aShortfallThatIsNearlyGoneIsBrakedLess() {
		Overrun overrun = lifted();
		turn(overrun, -1, 720, 10);
		assertEquals(FULL, overrun.torque(FAST), 1e-9);
		// 270 degrees of the last cycle still short: half of three quarters of the worst
		turn(overrun, 0, 450, 10);
		assertEquals(2 * 270 / (4 * Math.PI) / 2, overrun.torque(FAST), 1e-9);
		// Closed further, the worst is counted afresh
		overrun.pedal(0.2);
		assertEquals(2 * 270 / (4 * Math.PI), overrun.torque(FAST), 1e-9);
	}

	@Test
	void settlingEndsTheBraking() {
		Overrun overrun = lifted();
		turn(overrun, 0, 720, 10);
		turn(overrun, -1, 720, 10);
		assertEquals(0, overrun.torque(FAST), "a cycle that lost nothing had already ended it");
	}

	@Test
	void theWorkFromBeforeTheClosingDoesNotEndIt() {
		Overrun overrun = new Overrun();
		turn(overrun, 1, 720, 10);
		overrun.turnedDown(0);
		turn(overrun, -3, 360, 10);
		assertEquals(FULL, overrun.torque(FAST), 1e-9, "360 degrees of +1 and 360 of -3");
	}

	@Test
	void theStrengthScalesItAndOneLeavesItOut() {
		Overrun overrun = lifted();
		turn(overrun, -1, 720, 10);
		Tuning.liftOffBraking = 1;
		assertEquals(0, overrun.torque(FAST));
		Tuning.liftOffBraking = 5;
		assertEquals(2 * FULL, overrun.torque(FAST), 1e-9);
	}

	@Test
	void aGovernorTurnedDownIsBrakedLessAsItNearsTheNewSpeed() {
		Overrun overrun = new Overrun();
		turn(overrun, -1, 720, 10);
		overrun.turnedDown(200);
		assertEquals(0, overrun.torque(EngineSimulation.rpmToOmega(150)));
		assertEquals(0, overrun.torque(EngineSimulation.rpmToOmega(200)), 1e-12);
		assertEquals(FULL / 2, overrun.torque(EngineSimulation.rpmToOmega(240)), 1e-9);
		assertEquals(FULL, overrun.torque(EngineSimulation.rpmToOmega(280)), 1e-9);
	}

	@Test
	void aSlowGovernedSpeedKeepsTheOrdinaryFade() {
		Overrun overrun = new Overrun();
		turn(overrun, -1, 720, 10);
		overrun.turnedDown(40);
		assertEquals(FULL / 2, overrun.torque(EngineSimulation.rpmToOmega(90)), 1e-9);
		// Under FULL_RPM / 1.4 the whole brake is still there from FULL_RPM
		overrun.turnedDown(70);
		turn(overrun, -1, 720, 10);
		assertEquals(FULL / 2, overrun.torque(EngineSimulation.rpmToOmega(95)), 1e-9);
		assertEquals(FULL, overrun.torque(EngineSimulation.rpmToOmega(120)), 1e-9);
	}

	@Test
	void aThrottleClosedAfterAGovernorBrakesDownToTheOrdinarySpeed() {
		Overrun overrun = lifted();
		turn(overrun, -1, 720, 10);
		overrun.turnedDown(200);
		overrun.pedal(0.4);
		assertEquals(FULL, overrun.torque(EngineSimulation.rpmToOmega(150)), 1e-9);
		overrun.turnedDown(200);
		overrun.forget();
		turn(overrun, -1, 720, 10);
		overrun.pedal(0.3);
		assertEquals(FULL, overrun.torque(EngineSimulation.rpmToOmega(150)), 1e-9);
	}

	@Test
	void aGovernorTurnedBackUpBrakesNoLowerThanTheNewSpeed() {
		Overrun overrun = new Overrun();
		turn(overrun, -1, 720, 10);
		overrun.turnedDown(100);
		overrun.turnedUp(300);
		assertEquals(0, overrun.torque(EngineSimulation.rpmToOmega(250)), "under the speed now asked for");
		assertEquals(FULL, overrun.torque(EngineSimulation.rpmToOmega(420)), 1e-9, "still braked down to it");
	}

	@Test
	void turningAGovernorUpLeavesAClosedThrottlesBrakingAlone() {
		Overrun overrun = new Overrun();
		turn(overrun, -1, 720, 10);
		overrun.turnedDown(100);
		overrun.pedal(1);
		overrun.pedal(0.5);
		overrun.turnedUp(300);
		assertEquals(FULL, overrun.torque(EngineSimulation.rpmToOmega(150)), 1e-9);
	}

	/** A warm cylinder at half of everything, so each share can be lowered alone. */
	private static CylinderModel half() {
		CylinderModel model = new CylinderModel(CylinderSpec.CRUDE, CamProfile.BASIC, 0, new Camshaft(), 0);
		model.intakeFactor = 0.5;
		model.fuelTrim = 0.5;
		model.rack = 0.5;
		return model;
	}

	@Test
	void theThrottleTheFuelAndTheRackEachCloseThePedal() {
		java.util.List<java.util.function.Consumer<CylinderModel>> lower = java.util.List.of(model -> model.intakeFactor = 0.4,
			model -> model.fuelTrim = 0.4, model -> model.rack = 0.4);
		for (var one : lower) {
			Overrun overrun = new Overrun();
			turn(overrun, -1, 720, 10);
			CylinderModel model = half();
			overrun.pedal(java.util.List.of(model));
			assertEquals(0, overrun.torque(FAST));
			one.accept(model);
			overrun.pedal(java.util.List.of(model));
			assertEquals(FULL, overrun.torque(FAST), 1e-9);
		}
	}

	@Test
	void fewerCylindersAsFarOpenCloseNothing() {
		Overrun overrun = new Overrun();
		turn(overrun, -1, 720, 10);
		overrun.pedal(java.util.List.of(half(), half()));
		overrun.pedal(java.util.List.of(half()));
		assertEquals(0, overrun.torque(FAST));
	}

	@Test
	void aPedalThatOnlyWaversHasNotMoved() {
		Overrun overrun = new Overrun();
		turn(overrun, -1, 720, 10);
		overrun.pedal(1);
		overrun.pedal(1 - Overrun.PEDAL_STEP);
		assertEquals(0, overrun.torque(FAST), "not closed");
		overrun.pedal(0.5);
		overrun.pedal(0.5 + Overrun.PEDAL_STEP);
		assertEquals(FULL, overrun.torque(FAST), 1e-9, "not opened again");
	}

	@Test
	void aCycleThatLostNothingYetBrakesNothing() {
		Overrun overrun = new Overrun();
		turn(overrun, 0, 720, 10);
		overrun.lift();
		assertEquals(0, overrun.torque(FAST));
	}

	@Test
	void forgettingStartsOver() {
		Overrun overrun = lifted();
		turn(overrun, -1, 725, 5);
		overrun.forget();
		assertEquals(0, overrun.torque(FAST));
		overrun.turnedDown(0);
		turn(overrun, -1, 710, 10);
		assertEquals(0, overrun.torque(FAST), "a whole cycle again first");
		turn(overrun, -1, 10, 10);
		assertEquals(FULL, overrun.torque(FAST), 1e-9);
	}

	@Test
	void aCopyCarriesOnWhereItWas() {
		Overrun overrun = lifted();
		turn(overrun, -1, 725, 5);
		overrun.torque(FAST);
		turn(overrun, 0, 450, 10);
		Overrun copy = new Overrun();
		copy.copyFrom(overrun);
		assertEquals(overrun.torque(FAST), copy.torque(FAST));
		assertTrue(copy.torque(FAST) > 0);
		for (Overrun each : new Overrun[] { overrun, copy })
			turn(each, -2, 137, 9);
		assertEquals(overrun.torque(FAST), copy.torque(FAST), "the same slices go out");
		copy.pedal(0.6);
		assertEquals(0, copy.torque(FAST), "the pedal it was at came across");
		overrun.turnedDown(150);
		turn(overrun, -1, 720, 10);
		copy.copyFrom(overrun);
		double half = EngineSimulation.rpmToOmega(180);
		assertEquals(overrun.torque(half), copy.torque(half), "and the speed it is braked down to");
		assertEquals(overrun.torque(FAST), copy.torque(FAST));
		overrun.turnedUp(170);
		copy.turnedUp(170);
		assertEquals(overrun.torque(half), copy.torque(half), "and that it is a governor's braking");
	}
}
