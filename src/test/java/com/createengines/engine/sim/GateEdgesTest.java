package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.createengines.engine.sim.ColumnShape.Fault;
import com.createengines.engine.sim.ColumnShape.Part;

/** Figures the mutation gate found no test held: a MAF sensor's reading, the speed's lead and what stands above a leaning column. */
class GateEdgesTest {

	private static EngineSimulation four(double fuelTrim, double metering) {
		Camshaft cam = new Camshaft();
		List<CylinderModel> models = new ArrayList<>();
		for (int i = 0; i < 4; i++) {
			double fire = i * 180;
			CylinderModel model = new CylinderModel(CylinderSpec.CRUDE, CamProfile.BASIC, fire % 360, cam, fire / 2);
			model.fuelSupply = MixtureTest.unlimited(FuelSpec.GASOLINE);
			model.ignition = IgnitionSource.UNLIMITED;
			model.airMatch = 1;
			model.intakeFactor = 0.5;
			model.fuelTrim = fuelTrim;
			model.metering = metering;
			models.add(model);
		}
		EngineSimulation engine = new EngineSimulation(models, 2.4, 0.09);
		for (CylinderModel model : models)
			model.resetGas(0);
		double omega = EngineSimulation.rpmToOmega(128);
		for (int tick = 0; tick < 400; tick++)
			engine.tickDriven(omega, 1);
		return engine;
	}

	/**
	 * A sensor reads its shot against what the injector was set to give, linkage and all. Half the shot taken off by the
	 * linkage and half taken off by the injector's setting are the same setting, so they read the same.
	 */
	@Test
	void theLinkageCountsInAMafReadingAsTheSettingDoes() {
		EngineSimulation linkage = four(0.5, 1);
		EngineSimulation setting = four(1, 0.5);
		for (int i = 0; i < 4; i++) {
			CycleStats a = linkage.cylinders()
				.get(i)
				.lastCycle();
			CycleStats b = setting.cylinders()
				.get(i)
				.lastCycle();
			assertTrue(a.mafCut + a.mafAdded > 0.01, "the sensor moved the shot: " + a.mafCut + " / " + a.mafAdded);
			assertEquals(b.mafCut, a.mafCut, 1e-9);
			assertEquals(b.mafAdded, a.mafAdded, 1e-9);
		}
	}

	/** However steeply the crank climbs, the speed is carried no further past its mean than the cap. */
	@Test
	void theLeadOfAClimbingSpeedIsCapped() {
		SlidingSpeed mean = new SlidingSpeed();
		double angle = 0;
		double most = 0;
		for (int tick = 0; tick < 200; tick++) {
			// Level, then a climb that doubles every few ticks: the mean, half a window old, is far behind
			double rpm = tick < 100 ? 20 : Math.min(20_000, 20 * Math.pow(1.3, tick - 100));
			double degrees = rpm * 6 * EngineSimulation.TICK;
			int steps = (int) Math.ceil(degrees / 3);
			for (int step = 0; step < steps; step++)
				mean.turn(degrees / steps, EngineSimulation.TICK / steps);
			angle += degrees;
			mean.update(rpm, true);
			if (mean.rpm() > 0)
				most = Math.max(most, mean.leadRpm() / mean.rpm());
		}
		assertTrue(angle > 0);
		assertEquals(1.3, most, 1e-9, "the climb reaches the cap and goes no further");
	}

	/** What stands above a column that leans both ways is judged over the leaned footprint, not the Reboiler's. */
	@Test
	void theLayerAboveALeanedColumnIsReadWhereTheColumnIs() {
		// The footprint of the top section is x 1 to 2 and z 1 to 2
		assertEquals(Fault.RAGGED, aboveALean(2, 2), "the far corner of the leaned footprint");
		assertEquals(Fault.NO_CONDENSER, aboveALean(0, 1), "beside it on x");
		assertEquals(Fault.NO_CONDENSER, aboveALean(1, 0), "beside it on z");
	}

	/** A width 2 column whose second section leans +x and third +z, with one stray section block above at x, z. */
	private static Fault aboveALean(int strayX, int strayZ) {
		int[][] corners = { { 0, 0 }, { 0, 0 }, { 1, 0 }, { 1, 1 } };
		ColumnShape.World world = new ColumnShape.World() {
			@Override
			public Part at(int x, int y, int z) {
				if (y == corners.length)
					return x == strayX && z == strayZ ? Part.SECTION : Part.OTHER;
				if (y < 0 || y > corners.length)
					return Part.OTHER;
				boolean in = x >= corners[y][0] && x < corners[y][0] + 2 && z >= corners[y][1] && z < corners[y][1] + 2;
				return !in ? Part.OTHER : y == 0 ? Part.REBOILER : Part.SECTION;
			}

			@Override
			public boolean clear(int x, int y, int z) {
				return at(x, y, z) == Part.OTHER;
			}
		};
		return ColumnShape.scan(world, 0, 0, 0)
			.fault();
	}
}
