package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.createengines.content.pack.PackSize;
import com.createengines.content.pack.PackTuning;
import com.createengines.engine.EngineScale;

/** A packed engine's lighter crank, and the server's {@code [packed]} settings over a size's figures, on the simulation itself. */
class PackTuningTest {

	/** What the crank, its journals and a small flywheel weigh in the engines run here. */
	private static final double CRANK = 2.4;

	@AfterEach
	void resetTuning() {
		Tuning.reset();
	}

	private static EngineSimulation engine(EngineScale scale, int cylinders) {
		Camshaft cam = new Camshaft();
		List<CylinderModel> models = new ArrayList<>();
		for (int i = 0; i < cylinders; i++) {
			double fire = i * 720d / cylinders;
			CylinderModel model = new CylinderModel(scale.apply(CylinderSpec.CRUDE), CamProfile.BASIC, fire % 360, cam, fire / 2);
			model.fuelSupply = MixtureTest.unlimited(FuelSpec.GASOLINE);
			model.metering = 2;
			model.airMatch = 1;
			model.ignition = IgnitionSource.UNLIMITED;
			models.add(model);
		}
		EngineSimulation sim = new EngineSimulation(models, CRANK * scale.weight(), 0.09);
		for (CylinderModel model : models)
			model.resetGas(0);
		return sim;
	}

	/** Ticks from 60 to 150 RPM with nothing on the shaft. */
	private static int spinUp(EngineScale scale, int cylinders) {
		EngineSimulation sim = engine(scale, cylinders);
		sim.restore(0, EngineSimulation.rpmToOmega(60), 1);
		for (int tick = 1; tick <= 2000; tick++) {
			sim.tickFree(0, EngineSimulation.rpmToOmega(256));
			if (sim.rpm() >= 150)
				return tick;
		}
		throw new AssertionError("never reached 150 RPM at " + scale + ", " + sim.rpm());
	}

	/** The best power of the rating, roughness and all, which is what a network is offered. */
	private static double rated(EngineScale scale, int cylinders) {
		Dynamometer.Measurement run = new Dynamometer.Measurement(engine(scale, cylinders), 256);
		while (!run.advance()) {
			// a speed at a time
		}
		double best = 0;
		for (int i = 0; i < run.curve().length; i++)
			best = Math.max(best, run.curve()[i] * Roughness.smoothness(run.ripples()[i]) * Dynamometer.speed(i));
		return best;
	}

	/** With the full engine's weight to turn, a pack took two to eight times as long as the engine it was made from. */
	@Test
	void everyPackSpinsUpQuickerThanTheEngineItWasMadeFrom() {
		for (int cylinders : new int[] {2, 4}) {
			int full = spinUp(EngineScale.FULL, cylinders);
			for (PackSize size : PackSize.values()) {
				int ticks = spinUp(size.figures()
					.scale(), cylinders);
				assertTrue(ticks < 0.8 * full, cylinders + " cylinders at " + size + ": " + ticks + " ticks against " + full);
			}
		}
	}

	@Test
	void ofAFourTheSmallerPackIsTheQuicker() {
		int previous = spinUp(EngineScale.FULL, 4);
		for (PackSize size : PackSize.values()) {
			int ticks = spinUp(size.figures()
				.scale(), 4);
			assertTrue(ticks < previous, size + ": " + ticks + " ticks against " + previous);
			previous = ticks;
		}
	}

	/** A light crank runs rougher, which costs rating: little of it on a four, and under a tenth on a twin. */
	@Test
	void aLighterCrankCostsLittleOfWhatAPackMakes() {
		for (PackSize size : PackSize.values()) {
			EngineScale light = size.figures()
				.scale();
			EngineScale heavy = new EngineScale(light.output(), light.friction(), light.cooling(), 1);
			assertTrue(rated(light, 4) > 0.96 * rated(heavy, 4), "a four at " + size + ": " + rated(light, 4) + " of " + rated(heavy, 4));
			assertTrue(rated(light, 2) > 0.9 * rated(heavy, 2), "a twin at " + size + ": " + rated(light, 2) + " of " + rated(heavy, 2));
		}
	}

	@Test
	void withNothingSetAPackHasItsFiguresAsTheyAre() {
		for (PackSize size : PackSize.values())
			assertSame(size.figures(), PackTuning.NONE.apply(size, size.figures()));
	}

	@Test
	void outputIsScaledForEverySizeAndForOneAloneAndStopsAtTheFullEngine() {
		PackTuning tuning = new PackTuning(1.5, 1, 2, 1, 1, 1, 1, 1);
		assertEquals(0.44 * 1.5, tuning.apply(PackSize.THIRD, PackSize.THIRD.figures()).output(), 1e-12);
		assertEquals(0.29 * 3, tuning.apply(PackSize.FIFTH, PackSize.FIFTH.figures()).output(), 1e-12);
		assertEquals(0.18 * 1.5, tuning.apply(PackSize.NINTH, PackSize.NINTH.figures()).output(), 1e-12);
		assertEquals(1, new PackTuning(10, 1, 1, 1, 1, 1, 1, 1).apply(PackSize.THIRD, PackSize.THIRD.figures()).output(), 0);
	}

	/** More power by the settings alone is not a quicker or a rougher engine: its weight goes with it. */
	@Test
	void morePowerLeavesTheSpinUpAsItWas() {
		PackSize.Figures plain = PackSize.FIFTH.figures();
		PackSize.Figures strong = new PackTuning(2, 1, 1, 1, 1, 1, 1, 1).apply(PackSize.FIFTH, plain);
		assertEquals(plain.weight() / plain.output(), strong.weight() / strong.output(), 1e-12);
	}

	@Test
	void theOtherSettingsEachMoveTheirOwnFigure() {
		PackSize.Figures plain = PackSize.THIRD.figures();
		PackSize.Figures thrifty = new PackTuning(1, 1, 1, 1, 0, 1, 1, 1).apply(PackSize.THIRD, plain);
		assertEquals(1, thrifty.fuel(), 0);
		assertEquals(plain.output(), thrifty.output(), 1e-12);
		assertEquals(0.36, new PackTuning(1, 1, 1, 1, 1, 2, 1, 1).apply(PackSize.THIRD, plain).cooling(), 1e-12);
		PackSize.Figures quick = new PackTuning(1, 1, 1, 1, 1, 1, 2, 1).apply(PackSize.THIRD, plain);
		assertEquals(plain.weight() / 2, quick.weight(), 1e-12);
		assertTrue(spinUp(quick.scale(), 4) < spinUp(plain.scale(), 4), "a pack told to spin up quicker does");
	}

	@Test
	void theFalloffRunsFromTheFullEngineToSteeperThanTheSizes() {
		for (PackSize size : PackSize.values()) {
			assertEquals(new PackSize.Figures(1, 1, 1, 1), new PackTuning(1, 1, 1, 1, 1, 1, 1, 0).apply(size, size.figures()));
			PackSize.Figures steep = new PackTuning(1, 1, 1, 1, 1, 1, 1, 2).apply(size, size.figures());
			assertEquals(size.figures().output() * size.figures().output(), steep.output(), 1e-12);
			assertTrue(steep.fuel() > size.figures().fuel() && steep.cooling() < size.figures().cooling());
		}
	}

	/** Each setting at both ends of its range, and all of them together at each end: a scale an engine takes, and a sane speed. */
	@Test
	void everySettingAtItsExtremesLeavesAPackSound() {
		double[][] ranges = {{0.1, 10}, {0.1, 10}, {0.1, 10}, {0.1, 10}, {0, 5}, {0.1, 20}, {0.25, 4}, {0, 3}};
		for (int corner = 0; corner < 1 << ranges.length; corner++) {
			double[] v = new double[ranges.length];
			for (int i = 0; i < v.length; i++)
				v[i] = ranges[i][corner >> i & 1];
			PackTuning tuning = new PackTuning(v[0], v[1], v[2], v[3], v[4], v[5], v[6], v[7]);
			for (PackSize size : PackSize.values()) {
				EngineSimulation sim = engine(tuning.apply(size, size.figures())
					.scale(), 1);
				sim.restore(0, EngineSimulation.rpmToOmega(120), 1);
				for (int tick = 0; tick < 40; tick++)
					sim.tickFree(0, EngineSimulation.rpmToOmega(256));
				assertTrue(Double.isFinite(sim.rpm()) && sim.rpm() >= 0 && sim.rpm() <= 256.001, size + " with " + tuning + ": " + sim.rpm());
			}
		}
	}
}
