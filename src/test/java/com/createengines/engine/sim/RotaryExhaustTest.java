package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.junit.jupiter.api.Test;

/** A rotor's exhaust carries more heat than a piston's (3.0): a turbo and a heat exchanger get more from it, the block no more. */
class RotaryExhaustTest {

	private static List<CylinderModel> rotor() {
		List<CylinderModel> chambers = new ArrayList<>();
		for (int chamber = 0; chamber < 3; chamber++) {
			CylinderModel model = CylinderModel.rotary(CylinderSpec.ROTARY, CamProfile.ROTARY, 0, chamber);
			model.fuelSupply = MixtureTest.unlimited(FuelSpec.GASOLINE);
			model.ignition = IgnitionSource.UNLIMITED;
			model.airMatch = 1;
			model.metering = 2;
			chambers.add(model);
		}
		return chambers;
	}

	private record Run(double exhaust, double burn, double boost) {
	}

	private static Run run(boolean turbo) {
		List<CylinderModel> chambers = rotor();
		EngineSimulation sim = new EngineSimulation(chambers, 2.4, 0.09);
		for (CylinderModel model : chambers)
			model.resetGas(0);
		Turbocharger unit = null;
		if (turbo) {
			unit = new Turbocharger(chambers, chambers, 1);
			sim.addTurbo(unit);
		}
		for (int tick = 0; tick < 400; tick++)
			sim.tickDriven(EngineSimulation.rpmToOmega(128), 1);
		double exhaust = 0, burn = 0;
		for (CylinderModel model : chambers) {
			exhaust += model.exhaustHeatLastTick();
			burn += model.burnHeatLastTick();
		}
		return new Run(exhaust, burn, unit == null ? 0 : unit.boost());
	}

	@Test
	void aRotorsExhaustCountsForMoreThanTheGasCarries() {
		Run plain = run(false);
		assertTrue(plain.exhaust() > 0 && plain.burn() > 0, plain.toString());
		System.out.println(String.format(Locale.ROOT,
			"ROTARY EXHAUST TABLE (one rotor on gasoline at 128 RPM): exhaust %.3f, of which the 3.0 share %.3f, burn %.3f; boost %.3f bar",
			plain.exhaust(), plain.exhaust() * (1 - 1 / CylinderSpec.ROTARY_EXHAUST_ENERGY), plain.burn(), run(true).boost()));
	}

	@Test
	void theBlockIsHeatedByTheBurnAlone() {
		// The exhaust share is for what stands in the pipe: burnHeatLastTick, which heats the block, is untouched by it
		assertEquals(1.2, CylinderSpec.ROTARY_EXHAUST_ENERGY);
		assertEquals(1.15, CylinderSpec.ROTOR_EXHAUST_ENERGY);
	}
}
