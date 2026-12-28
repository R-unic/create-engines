package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** What a cycle's end records as late fuel, and when a MAF sensor gives no shot at all. */
class CombustionSettleTest {

	private static final double EPS = 1e-12;
	private static final FuelSpec FUEL = FuelSpec.GASOLINE;

	/** One spark cylinder at its injection with {@code air} of fresh charge. */
	private static final class Shot {
		final CylinderModel model = new CylinderModel(CylinderSpec.CRUDE, CamProfile.BASIC, 0, new Camshaft(), 0);
		final Charge charge = new Charge();
		final CycleStats stats = new CycleStats();
		final Combustion combustion;

		Shot(double air) {
			model.fuelSupply = MixtureTest.unlimited(FUEL);
			model.ignition = IgnitionSource.UNLIMITED;
			charge.moles = 1;
			charge.temperature = 3;
			charge.fresh = air;
			combustion = new Combustion(new CylinderInputs(model), charge, stats, new Soiling());
		}

		/** Injects, lights and ends the cycle without burning any of it. */
		Shot lit() {
			combustion.inject();
			combustion.spark();
			combustion.settle();
			return this;
		}
	}

	@Test
	void aBalancedChargeStillBurningIsAllLate() {
		Shot shot = new Shot(0.4);
		shot.model.metering = 0.5;
		shot.lit();
		assertEquals(shot.stats.fuelInjected, shot.stats.fuelLate, EPS);
		assertEquals(0, shot.stats.fuelBurned, 0);
	}

	@Test
	void aRichChargesSurplusIsNotLate() {
		Shot shot = new Shot(0.5);
		shot.lit();
		double surplus = shot.stats.fuelInjected - 0.5 / FUEL.airPerMb();
		assertEquals(true, surplus > 0.1, "a rich charge: " + surplus);
		assertEquals(shot.stats.fuelInjected - surplus, shot.stats.fuelLate, EPS);
	}

	@Test
	void sealOilCountsTowardTheSurplus() {
		Shot shot = new Shot(0.25);
		shot.model.metering = 0.2;
		shot.combustion.inject();
		shot.combustion.spark();
		// Oil bled past a turbo's seal is only drawn in a compression engine, which this spark cylinder is not: set its worth
		shot.stats.oilBled = 0.15;
		shot.combustion.settle();
		double surplus = shot.stats.fuelInjected + 0.15 - 0.25 / FUEL.airPerMb();
		assertEquals(true, surplus > 0.05, "a rich charge with seal oil: " + surplus);
		assertEquals(shot.stats.fuelInjected - surplus, shot.stats.fuelLate, EPS);
		assertEquals(true, shot.stats.fuelLate > 0);
	}

	@Test
	void nothingIsLateWithoutALitFlameOrWithNothingLeft() {
		Shot unlit = new Shot(1);
		unlit.model.ignition = IgnitionSource.NONE;
		unlit.combustion.inject();
		unlit.combustion.settle();
		assertEquals(0, unlit.stats.fuelLate, 0);
		Shot none = new Shot(1);
		none.model.rack = 0;
		none.lit();
		assertEquals(0, none.stats.fuelLate, 0);
	}

	@Test
	void aMafSensorGivesNoShotIntoAirTooThinToLightButTheLeastThatCountsGetsOne() {
		Shot thin = new Shot(CylinderModel.MIN_FRESH_AIR / 2);
		thin.model.airMatch = 1;
		thin.combustion.inject();
		assertEquals(0, thin.stats.fuelInjected, 0);
		assertEquals(1, thin.stats.mafCut, 0);
		Shot least = new Shot(CylinderModel.MIN_FRESH_AIR);
		least.model.airMatch = 1;
		least.combustion.inject();
		assertEquals(true, least.stats.fuelInjected > 0);
	}

	@Test
	void aMafSensorsShotIsReadAgainstWhatTheLinkageAndGovernorLetASparkEngineHave() {
		Shot shot = new Shot(0.8);
		shot.model.airMatch = 1;
		shot.model.fuelTrim = 0.8;
		shot.model.governor = 0.5;
		double governed = shot.model.governedFuel();
		assertEquals(true, governed < 0.99, "the governor is holding fuel back: " + governed);
		shot.combustion.inject();
		double matched = 0.8 / FUEL.airPerMb();
		double metered = shot.model.usualShot(FUEL) * 0.8 * governed;
		assertEquals(true, matched > metered, "more air than the linkage lets fuel for: " + matched + " " + metered);
		assertEquals(1 - metered / matched, shot.stats.mafAdded, EPS);
	}

	@Test
	void aMafSensorsShotIsReadAgainstWhatTheGovernorLetsACompressionEngineHave() {
		Shot shot = new Shot(0.5);
		shot.model.ignition = IgnitionSource.NONE;
		shot.model.airMatch = 1;
		shot.model.governor = 0.5;
		shot.combustion.inject();
		double matched = 0.5 * 0.5 / FUEL.airPerMb();
		double metered = shot.model.usualShot(FUEL) * 0.5;
		assertEquals(1 - matched / metered, shot.stats.mafCut, EPS);
	}

	@Test
	void theThinAirRuleNeedsAMafSensorAShotAndAPlug() {
		Shot noSensor = new Shot(CylinderModel.MIN_FRESH_AIR / 2);
		noSensor.combustion.inject();
		assertEquals(true, noSensor.stats.fuelInjected > 0, "a fixed shot is still the player's");
		Shot compression = new Shot(CylinderModel.MIN_FRESH_AIR / 2);
		compression.model.airMatch = 1;
		compression.model.ignition = IgnitionSource.NONE;
		compression.combustion.inject();
		assertEquals(true, compression.stats.fuelInjected > 0, "a compression engine lights a thin charge");
		Shot closed = new Shot(CylinderModel.MIN_FRESH_AIR / 2);
		closed.model.airMatch = 1;
		closed.model.rack = 0;
		closed.combustion.inject();
		assertEquals(0, closed.stats.mafCut, 0, "a shut rack was no shot to cut");
	}

	@Test
	void aSensorsCutToNothingIsNoFuelWithJustEnoughAirToBurn() {
		CycleStats stats = new CycleStats();
		stats.mafCut = 0.5;
		stats.freshAirAtInjection = CylinderModel.MIN_FRESH_AIR;
		CycleOutcome.settle(stats);
		assertEquals(CycleResult.NO_FUEL, stats.result);
		stats.freshAirAtInjection = Math.nextDown(CylinderModel.MIN_FRESH_AIR);
		CycleOutcome.settle(stats);
		assertEquals(CycleResult.NO_AIR, stats.result);
	}

	@Test
	void aMafSensorWithNothingToCompareRecordsNoChange() {
		Shot shot = new Shot(0);
		shot.model.ignition = IgnitionSource.NONE;
		shot.model.airMatch = 1;
		// The linkage is shut while the air comes in and open again by the injection: nothing was asked for, and with no
		// fresh air left in the cylinder nothing is matched either
		shot.model.fuelTrim = 0;
		shot.combustion.breathed(0.5);
		shot.model.fuelTrim = 1;
		shot.combustion.inject();
		assertEquals(0, shot.stats.mafCut, 0);
		assertEquals(0, shot.stats.mafAdded, 0);
	}

	@Test
	void airDrawnBeforeASensorIsFittedIsNotReadByIt() {
		Shot shot = new Shot(0.8);
		shot.model.fuelTrim = 0.5;
		shot.combustion.breathed(0.5);
		shot.model.airMatch = 1;
		shot.model.fuelTrim = 1;
		shot.combustion.inject();
		double matched = 0.8 / FUEL.airPerMb();
		double metered = shot.model.usualShot(FUEL);
		assertEquals(true, matched > metered, "more air than the linkage lets fuel for: " + matched + " " + metered);
		assertEquals(1 - metered / matched, shot.stats.mafAdded, EPS);
	}
}
