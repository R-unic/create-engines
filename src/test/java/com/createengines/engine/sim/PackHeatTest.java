package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.createengines.content.pack.PackSize;

/**
 * Benchtop designer, stage 5 (docs/ROADMAP-3.0.md): a pack sheds its heat through a small surface, so under a sustained full
 * load it overheats, short of the temperature that breaks parts, and a half-size piston four does not out-work the full-size
 * twin rotary that fills as many blocks (4 x 2 x 2).
 */
class PackHeatTest {

	/** Ticks of full load: long past where the block's temperature settles. */
	private static final int SOAK = 40_000;

	@AfterEach
	void resetTuning() {
		Tuning.reset();
	}

	/** An engine's power on the dyno, fresh and after soaking at that speed, and the block's temperature after the soak. */
	private record Soaked(double fresh, double sustained, double temperature) {
	}

	private static Soaked four(CylinderSpec spec, PartStats stats, double surface) {
		Camshaft cam = new Camshaft();
		List<CylinderModel> models = new ArrayList<>();
		for (int i = 0; i < 4; i++) {
			double fire = i * 180d;
			models.add(fed(new CylinderModel(stats.apply(spec), CamProfile.BASIC, fire % 360, cam, fire / 2)));
		}
		EngineSimulation sim = new EngineSimulation(models, 2.4, 0.09);
		for (CylinderModel model : models)
			model.resetGas(0);
		sim.thermal()
			.setSurface(surface);
		return soak(sim);
	}

	private static Soaked twinRotor() {
		List<CylinderModel> models = new ArrayList<>();
		for (int rotor = 0; rotor < 2; rotor++)
			for (int chamber = 0; chamber < 3; chamber++)
				models.add(fed(CylinderModel.rotary(CylinderSpec.ROTARY, CamProfile.ROTARY, 180d * rotor, chamber)));
		EngineSimulation sim = new EngineSimulation(models, 2.6, 0.07);
		sim.restore(0, 0, 1);
		for (CylinderModel model : models)
			model.resetGas(model.pistonAngle(0, 1));
		return soak(sim);
	}

	private static CylinderModel fed(CylinderModel model) {
		model.fuelSupply = MixtureTest.unlimited(FuelSpec.GASOLINE);
		model.metering = 2;
		model.airMatch = 1;
		model.ignition = IgnitionSource.UNLIMITED;
		return model;
	}

	private static Soaked soak(EngineSimulation sim) {
		double[] curve = Dynamometer.torqueCurve(sim);
		double fresh = 0;
		double speed = 0;
		for (int i = 0; i < curve.length; i++)
			if (curve[i] * Dynamometer.SPEEDS[i] > fresh) {
				fresh = curve[i] * Dynamometer.SPEEDS[i];
				speed = Dynamometer.SPEEDS[i];
			}
		for (CylinderModel model : sim.cylinders())
			model.resetGas(model.pistonAngle(0, 1));
		sim.setThermalLive(true);
		for (int tick = 0; tick < SOAK; tick++)
			sim.tickDriven(EngineSimulation.rpmToOmega(speed), 1);
		return new Soaked(fresh, sim.netTorque() * speed, sim.thermal()
			.temperature());
	}

	private static Soaked pack(CylinderSpec spec, PackSize size) {
		return four(spec, size.figures()
			.scale()
			.stats(), size.figures()
				.cooling());
	}

	@Test
	void aPackUnderSustainedFullLoadOverheatsButStaysShortOfCritical() {
		CylinderSpec precision = CylinderSpec.build(true, true, true, true);
		Soaked full = four(precision, PartStats.NONE, 1);
		assertTrue(full.temperature() < Thermal.HOT, "The full-size engine needs no cooling: " + full);
		for (PackSize size : PackSize.values()) {
			Soaked packed = pack(precision, size);
			assertTrue(packed.temperature() > Thermal.OVERHEATING && packed.temperature() < Thermal.CRITICAL,
				size + " overheats and no worse: " + packed);
			assertTrue(packed.sustained() < 0.9 * packed.fresh(), size + " loses power to it: " + packed);
		}
	}

	@Test
	void aHalfSizeFourDoesNotOutWorkTheTwinRotaryThatFillsAsManyBlocks() {
		Soaked rotary = twinRotor();
		for (CylinderSpec spec : new CylinderSpec[] {CylinderSpec.CRUDE, CylinderSpec.build(true, true, true, true)}) {
			Soaked packed = pack(spec, PackSize.HALF);
			assertTrue(packed.sustained() <= rotary.sustained(),
				"A half-size four sustains " + packed.sustained() + " against the twin rotary's " + rotary.sustained());
		}
	}
}
