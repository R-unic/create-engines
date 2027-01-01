package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.createengines.api.sim.Chamber;
import com.createengines.api.sim.FuelFeed;

/**
 * How little fresh charge still counts as air. A packed two-stroke V-twin cut out cylinder after cylinder while it revved down
 * from a throttle pull: its small, throttled charges fell under the floor set for a full-size four-stroke.
 */
class LeastAirTest {

	/** The share of its displacement and fuel shot a cylinder keeps at a third of the size. */
	private static final double THIRD = 0.4624;

	@Test
	void aTwoStrokeFiresEveryTurnWhileItRevsDown() {
		for (double size : new double[] { 1, THIRD })
			assertEquals(0, missesRevvingDown(size, 0.1), "missed firings at size " + size);
	}

	@Test
	void aShutThrottleStillLeavesNoAir() {
		assertTrue(missesRevvingDown(THIRD, 0) > 0);
	}

	@Test
	void theFloorFollowsTheKindAndSizeOfCylinder() {
		double usual = CylinderModel.MIN_FRESH_AIR;
		Camshaft cam = new Camshaft();
		assertEquals(usual, new CylinderModel(CylinderSpec.CRUDE, CamProfile.BASIC, 0, cam, 0).leastAir(), 1e-12);
		assertEquals(usual * THIRD, new CylinderModel(sized(THIRD), CamProfile.BASIC, 0, cam, 0).leastAir(), 1e-12);
		// A bigger cylinder keeps the floor it always had
		assertEquals(usual, new CylinderModel(sized(1.5), CamProfile.BASIC, 0, cam, 0).leastAir(), 1e-12);
		// A rotor chamber sweeps less than a piston at full size, which is its full size all the same
		assertEquals(usual, CylinderModel.rotary(CylinderSpec.ROTARY, CamProfile.BASIC, 0, 0).leastAir(), 1e-12);
		CylinderSpec rotor = CylinderSpec.ROTARY;
		CylinderSpec half = new CylinderSpec(rotor.compressionRatio(), rotor.rodRatio(), rotor.intakeFlow(), rotor.exhaustFlow(),
			rotor.maxFuelPerShot(), rotor.ignitionDelay(), rotor.burnDuration(), rotor.frictionStatic(), rotor.frictionViscous(),
			rotor.inertia(), rotor.displacement() / 2);
		assertEquals(usual / 2, CylinderModel.rotary(half, CamProfile.BASIC, 0, 0).leastAir(), 1e-12);
		assertEquals(0.01, CylinderModel.crankcase(CylinderSpec.CRUDE, 0).leastAir(), 1e-12);
		assertEquals(CylinderModel.crankcase(CylinderSpec.CRUDE, 0).leastAir() * THIRD,
			CylinderModel.crankcase(sized(THIRD), 0).leastAir(), 1e-12);
	}

	@Test
	void anAddonChamberThatNeverBreathesHasNoAir() {
		ChamberCore chamber = new ChamberCore(new Chamber.Geometry() {
			@Override
			public double volume(double angle) {
				return 1 / 14d + (1 + Math.cos(Math.toRadians(angle))) / 2;
			}

			@Override
			public double intakeOpening(double angle) {
				return 0;
			}

			@Override
			public double exhaustOpening(double angle) {
				return 0;
			}
		}, 360, 172, Double.NaN, 25, 25, 0.5, 0.016, 0.047);
		chamber.setFuelFeed(new Tank());
		for (int i = 0; i < 360; i++)
			chamber.step(i % 360, 1, 1d / 1440);
		assertEquals(CycleResult.NO_AIR, chamber.lastCycle().result);
		// It was given its shot all the same, and with no air there is no mixture to report
		assertTrue(chamber.lastCycle().fuelInjected > 0);
		assertEquals(0, chamber.lastCycle().equivalence, 0);
	}

	@Test
	void aShutLinkageGivesASensorNoFuelHoweverMuchAirThereIs() {
		CylinderModel model = new CylinderModel(CylinderSpec.CRUDE, CamProfile.BASIC, 0, new Camshaft(), 0);
		model.fuelSupply = MixtureTest.unlimited(FuelSpec.GASOLINE);
		model.ignition = IgnitionSource.UNLIMITED;
		model.airMatch = 1;
		model.fuelTrim = 0;
		Charge charge = new Charge();
		charge.moles = 1;
		charge.temperature = 1;
		charge.fresh = 0.4;
		CycleStats stats = new CycleStats();
		new Combustion(new CylinderInputs(model), charge, stats, new Soiling()).inject();
		assertEquals(0, stats.fuelInjected, 0);
	}

	private static final class Tank implements FuelFeed, FuelSupply {
		@Override
		public String fuelId() {
			return "test:diesel";
		}

		@Override
		public double energyPerMb() {
			return FuelSpec.DIESEL.energyPerMb();
		}

		@Override
		public double draw(double mb) {
			return mb;
		}

		@Override
		public FuelSpec fuel() {
			return FuelSpec.DIESEL;
		}
	}

	private static CylinderSpec sized(double size) {
		CylinderSpec c = CylinderSpec.CRUDE;
		return new CylinderSpec(c.compressionRatio(), c.rodRatio(), c.intakeFlow(), c.exhaustFlow(), c.maxFuelPerShot() * size,
			c.ignitionDelay(), c.burnDuration(), c.frictionStatic() * size, c.frictionViscous() * size, c.inertia() * size, size);
	}

	/** Cycles that did not fire in the thirty seconds after a two-cylinder engine's throttle goes from wide open to {@code idle}. */
	private static int missesRevvingDown(double size, double idle) {
		TwoStrokeTest.Engine engine = TwoStrokeTest.build(TwoStrokeTest.Kind.CRANKCASE, sized(size), FuelSpec.GASOLINE, 2, 0);
		throttle(engine, 1.5);
		for (int t = 0; t < 100; t++)
			engine.sim.tickCranked(0, EngineSimulation.rpmToOmega(256), EngineSimulation.rpmToOmega(48), 1);
		for (int t = 0; t < 400; t++)
			engine.sim.tickFree(0, EngineSimulation.rpmToOmega(4000));
		assertTrue(engine.cylinder().lastCycle().result.fired(), "running before the throttle shuts");
		throttle(engine, idle);
		int missed = 0;
		for (int t = 0; t < 600; t++) {
			engine.sim.tickFree(0, EngineSimulation.rpmToOmega(4000));
			for (CylinderModel model : engine.sim.cylinders())
				if (!model.lastCycle().result.fired())
					missed++;
		}
		return missed;
	}

	private static void throttle(TwoStrokeTest.Engine engine, double opening) {
		for (CylinderModel model : engine.sim.cylinders()) {
			model.intakeFactor = opening;
			model.fuelTrim = Throttle.fuelTrim(opening);
		}
	}
}
