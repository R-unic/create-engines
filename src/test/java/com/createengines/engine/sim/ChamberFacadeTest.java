package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.createengines.api.sim.Chamber;

/** The chamber an addon is given hands every call to the core unchanged: the two, fed alike, report the same figures. */
class ChamberFacadeTest {

	private static final Chamber.Geometry PISTON = new Chamber.Geometry() {
		@Override
		public double volume(double angle) {
			return 0.08 + 0.5 * (1 - Math.cos(Math.toRadians(angle)));
		}

		@Override
		public double intakeOpening(double angle) {
			return angle > 370 && angle < 520 ? 1 : 0;
		}

		@Override
		public double exhaustOpening(double angle) {
			return angle > 200 && angle < 350 ? 1 : 0;
		}
	};

	private static void assertAlike(Chamber facade, ChamberCore core, String at) {
		assertEquals(core.fuelUsedLastStep(), facade.fuelUsedLastStep(), at);
		assertEquals(core.exhaustHeatLastTick(), facade.exhaustHeatLastTick(), at);
		assertEquals(core.fired(), facade.fired(), at);
		assertEquals(core.unburnedFraction(), facade.unburnedFraction(), at);
		assertEquals(core.availableWork(), facade.availableWork(), at);
		assertEquals(core.intakePressure(), facade.intakePressure(), at);
		assertEquals(core.intakeTemperature(), facade.intakeTemperature(), at);
		assertEquals(core.exhaustPressure(), facade.exhaustPressure(), at);
	}

	@Test
	void theFacadeAndTheCoreRunAlike() {
		for (boolean spark : new boolean[] { false, true }) {
			Chamber facade = new Chamber(PISTON, 720, 340, spark ? 345 : Double.NaN, 25, 25, 0.5, 0.016, 0.047);
			ChamberCore core = new ChamberCore(PISTON, 720, 340, spark ? 345 : Double.NaN, 25, 25, 0.5, 0.016, 0.047);
			FuelSpec fuel = spark ? FuelSpec.GASOLINE : FuelSpec.DIESEL;
			facade.setFuelFeed(tank(fuel));
			core.setFuelFeed(tank(fuel));
			facade.setSparkPlug(spark);
			core.setSparkPlug(spark);
			facade.setThrottle(0.8);
			core.setThrottle(0.8);
			facade.setColdness(0.2);
			core.setColdness(0.2);
			facade.setIntakePressure(1.3);
			core.setIntakePressure(1.3);
			facade.setIntakeTemperature(1.05);
			core.setIntakeTemperature(1.05);
			facade.setExhaustPressure(1.2);
			core.setExhaustPressure(1.2);
			// Above the intake pressure set just before, so that it is what fills the chamber
			facade.setScavengePressure(1.5);
			core.setScavengePressure(1.5);
			double work = 0;
			double used = 0;
			for (int step = 0; step < 4000; step++) {
				double angle = step * 3 % 720;
				double a = facade.step(angle, 3, 0.002);
				assertEquals(core.step(angle, 3, 0.002), a, "step " + step);
				work += a;
				assertEquals(core.fuelUsedLastStep(), facade.fuelUsedLastStep(), "step " + step);
				used += facade.fuelUsedLastStep();
				if (step % 25 == 24) {
					facade.endTick();
					core.endTick();
					assertAlike(facade, core, "step " + step);
				}
			}
			assertTrue(facade.fired() && work != 0 && used > 0, "it ran");
			assertEquals(core.takeSoot(), facade.takeSoot());

			Chamber copy = facade.copy(true);
			ChamberCore coreCopy = core.copy(true);
			for (int step = 0; step < 720; step++)
				assertEquals(coreCopy.step(step % 720, 1, 0.001), copy.step(step % 720, 1, 0.001), "copy step " + step);
			facade.resetGas(90);
			core.resetGas(90);
			assertEquals(core.step(90, 3, 0.002), facade.step(90, 3, 0.002));
		}
	}

	private static com.createengines.api.sim.FuelFeed tank(FuelSpec fuel) {
		return new Tank(fuel);
	}

	/** What the engine hands a source: a feed it can also draw from as a supply. */
	private static final class Tank implements com.createengines.api.sim.FuelFeed, FuelSupply {
		private final FuelSpec fuel;

		Tank(FuelSpec fuel) {
			this.fuel = fuel;
		}

		@Override
		public double draw(double mb) {
			return mb;
		}

		@Override
		public FuelSpec fuel() {
			return fuel;
		}

		@Override
		public String fuelId() {
			return "test:fuel";
		}

		@Override
		public double energyPerMb() {
			return fuel.energyPerMb();
		}
	}
}
