package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

import org.junit.jupiter.api.Test;

import com.createengines.engine.sim.TwoStrokeTest.Engine;
import com.createengines.engine.sim.TwoStrokeTest.Kind;

/**
 * The two-strokes against the Cylinder on the Dynamometer (docs/ROADMAP-3.0.md, "Two-strokes: the Ported Cylinder"). Writes the
 * table to {@code build/reports/two-stroke.md} and holds the shape of it: the targets themselves are the author's to settle.
 */
class TwoStrokeTableTest {

	private static final int CYLINDERS = 4;
	private static final double SU_PER_TORQUE = 78.7;
	private static final CylinderSpec PRECISION = CylinderSpec.build(true, true, true, true);

	/** One engine's figures: power and fuel at its best speed, and its torque low, middle and high. */
	private record Row(String name, double power, double rpm, double fuel, double[] curve) {

		double fuelPerPower() {
			return fuel / power;
		}

		double torqueAt(double speed) {
			for (int i = 0; i < curve.length; i++)
				if (Dynamometer.speed(i) == speed)
					return curve[i];
			throw new IllegalArgumentException("no point at " + speed);
		}
	}

	private final StringBuilder out = new StringBuilder();

	private Row row(String name, Engine engine, Row against) {
		Dynamometer.Measurement measurement = new Dynamometer.Measurement(engine.sim, 512);
		while (!measurement.advance()) {
		}
		double[] curve = measurement.curve();
		double power = 0, rpm = 0, fuel = 0;
		for (int i = 0; i < curve.length; i++) {
			double at = curve[i] * Dynamometer.speed(i) * SU_PER_TORQUE;
			if (at > power) {
				power = at;
				rpm = Dynamometer.speed(i);
				fuel = measurement.fuel()[i];
			}
		}
		Row row = new Row(name, power, rpm, fuel, curve);
		double rated = Dynamometer.ratedTorque(curve, measurement.ripples(), 256);
		out.append(String.format(Locale.ROOT, "| %s | %.0f | %.0f | %.1f | %.2f | %.2f | %.2f | %.2f | %s | %s |%n", name, power, rpm,
			fuel / power * 100_000, row.torqueAt(16), row.torqueAt(64), row.torqueAt(128), rated,
			against == null ? "" : String.format(Locale.ROOT, "%.2f", power / against.power),
			against == null ? "" : String.format(Locale.ROOT, "%.2f", row.fuelPerPower() / against.fuelPerPower())));
		return row;
	}

	private void heading(String title) {
		out.append(String.format(Locale.ROOT, "%n### %s%n%n", title))
			.append("| Engine | Peak SU | at RPM | mB/s per 100k SU | Torque 16 | Torque 64 | Torque 128 | Rated torque | Power x | Fuel x |\n")
			.append("| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |\n");
	}

	private static Engine engine(Kind kind, CylinderSpec spec, FuelSpec fuel, double limit) {
		return TwoStrokeTest.build(kind, spec, fuel, CYLINDERS, limit);
	}

	/** As a player leaves it: no MAF sensor, the injector at its ordinary shot. */
	private static Engine untuned(Kind kind, FuelSpec fuel) {
		Engine engine = TwoStrokeTest.build(kind, fuel, CYLINDERS, 0);
		for (CylinderModel cylinder : engine.sim.cylinders()) {
			cylinder.metering = 1;
			cylinder.airMatch = 0;
		}
		return engine;
	}

	/** The best of Fuel Metering's settings for peak power, as a line of text. */
	private static String byHand(Kind kind, FuelSpec fuel, String fuelName) {
		double best = 0, bestRpm = 0, bestSetting = 0;
		for (double setting = 0.25; setting <= CylinderModel.INJECTOR_CAPACITY; setting += 0.25) {
			Engine engine = untuned(kind, fuel);
			for (CylinderModel cylinder : engine.sim.cylinders())
				cylinder.metering = setting;
			double[] curve = Dynamometer.torqueCurve(engine.sim, 512);
			for (int i = 0; i < curve.length; i++) {
				double at = curve[i] * Dynamometer.speed(i) * SU_PER_TORQUE;
				if (at > best) {
					best = at;
					bestRpm = Dynamometer.speed(i);
					bestSetting = setting;
				}
			}
		}
		return String.format(Locale.ROOT, "- %s, %s: %.0f SU at %.0f RPM, shot %.0f%%%n",
			kind == Kind.CRANKCASE ? "Ported" : "Cylinder", fuelName, best, bestRpm, bestSetting * 100);
	}

	/** The block's temperature after five minutes flat out at {@code rpm}, with nothing cooling it. */
	private static double heat(Engine engine, double rpm) {
		engine.sim.setThermalLive(true);
		engine.sim.thermal()
			.setTemperature(Thermal.NORMAL);
		for (Supercharger blower : engine.sim.superchargers())
			blower.rpm = rpm;
		engine.run(rpm, 6000);
		return engine.sim.thermal()
			.temperature();
	}

	@Test
	void theTable() throws IOException {
		out.append("Four cylinders on one crank. MAF sensor, injectors wide, SU at the default 78.7 per torque.\n")
			.append("\"Power x\" and \"Fuel x\" (fuel per unit of work) are against the four-stroke named first in each group.\n");

		heading("Crude parts");
		Row plant4 = row("Cylinder, plant oil", engine(Kind.FOUR_STROKE, CylinderSpec.CRUDE, FuelSpec.PLANT_OIL, 0), null);
		Row plant2 = row("Ported, plant oil", engine(Kind.CRANKCASE, CylinderSpec.CRUDE, FuelSpec.PLANT_OIL, 0), plant4);
		Row gas4 = row("Cylinder, gasoline", engine(Kind.FOUR_STROKE, CylinderSpec.CRUDE, FuelSpec.GASOLINE, 0), null);
		Row gas2 = row("Ported, gasoline", engine(Kind.CRANKCASE, CylinderSpec.CRUDE, FuelSpec.GASOLINE, 0), gas4);
		Row ethanol4 = row("Cylinder, ethanol", engine(Kind.FOUR_STROKE, CylinderSpec.CRUDE, FuelSpec.ETHANOL, 0), null);
		row("Ported, ethanol", engine(Kind.CRANKCASE, CylinderSpec.CRUDE, FuelSpec.ETHANOL, 0), ethanol4);

		heading("Blown diesel, crude parts");
		Row diesel4 = row("Cylinder, supercharger 0.5", engine(Kind.FOUR_STROKE, CylinderSpec.CRUDE, FuelSpec.DIESEL, 0.5), null);
		Row uniflow = row("Uniflow, supercharger 0.5", engine(Kind.UNIFLOW, CylinderSpec.CRUDE, FuelSpec.DIESEL, 0.5), diesel4);
		Row diesel4High = row("Cylinder, supercharger 1.0", engine(Kind.FOUR_STROKE, CylinderSpec.CRUDE, FuelSpec.DIESEL, 1), null);
		row("Uniflow, supercharger 1.0", engine(Kind.UNIFLOW, CylinderSpec.CRUDE, FuelSpec.DIESEL, 1), diesel4High);

		heading("Precision parts");
		Row fine4 = row("Cylinder, plant oil", engine(Kind.FOUR_STROKE, PRECISION, FuelSpec.PLANT_OIL, 0), null);
		row("Ported, plant oil", engine(Kind.CRANKCASE, PRECISION, FuelSpec.PLANT_OIL, 0), fine4);
		Row fineGas4 = row("Cylinder, gasoline", engine(Kind.FOUR_STROKE, PRECISION, FuelSpec.GASOLINE, 0), null);
		row("Ported, gasoline", engine(Kind.CRANKCASE, PRECISION, FuelSpec.GASOLINE, 0), fineGas4);
		Row fineDiesel4 = row("Cylinder, diesel, supercharger 0.5", engine(Kind.FOUR_STROKE, PRECISION, FuelSpec.DIESEL, 0.5), null);
		row("Uniflow, diesel, supercharger 0.5", engine(Kind.UNIFLOW, PRECISION, FuelSpec.DIESEL, 0.5), fineDiesel4);

		heading("Untuned: no MAF sensor, shot at 100%");
		Row plainPlant = row("Cylinder, plant oil", untuned(Kind.FOUR_STROKE, FuelSpec.PLANT_OIL), null);
		row("Ported, plant oil", untuned(Kind.CRANKCASE, FuelSpec.PLANT_OIL), plainPlant);
		Row plainGas = row("Cylinder, gasoline", untuned(Kind.FOUR_STROKE, FuelSpec.GASOLINE), null);
		row("Ported, gasoline", untuned(Kind.CRANKCASE, FuelSpec.GASOLINE), plainGas);

		out.append("\n### No MAF sensor, Fuel Metering at its best setting for peak power\n\n");
		for (FuelSpec fuel : new FuelSpec[] {FuelSpec.PLANT_OIL, FuelSpec.GASOLINE})
			for (Kind kind : new Kind[] {Kind.FOUR_STROKE, Kind.CRANKCASE})
				out.append(byHand(kind, fuel, fuel == FuelSpec.GASOLINE ? "gasoline" : "plant oil"));

		out.append("\n### Cold start, stone cold block, starter alone\n\n");
		boolean plantCold = untuned(Kind.CRANKCASE, FuelSpec.PLANT_OIL).startsCold();
		boolean gasCold = untuned(Kind.CRANKCASE, FuelSpec.GASOLINE).startsCold();
		out.append(String.format(Locale.ROOT, "Ported, untuned: plant oil %s, gasoline %s. Uniflow with a blower: %s.%n",
			plantCold ? "starts" : "does not start", gasCold ? "starts" : "does not start",
			TwoStrokeTest.build(Kind.UNIFLOW, FuelSpec.DIESEL, CYLINDERS).startsCold() ? "starts" : "does not start"));

		out.append("\n### Block temperature after five minutes flat out, no coolant\n\n")
			.append("Overheating is from ").append(Thermal.OVERHEATING).append(", critical from ").append(Thermal.CRITICAL).append(".\n\n")
			.append("| Engine | At RPM | Temperature |\n| --- | --- | --- |\n");
		for (Object[] hot : new Object[][] {
			{"Cylinder, gasoline", engine(Kind.FOUR_STROKE, CylinderSpec.CRUDE, FuelSpec.GASOLINE, 0), gas4},
			{"Ported, gasoline", engine(Kind.CRANKCASE, CylinderSpec.CRUDE, FuelSpec.GASOLINE, 0), gas2},
			{"Cylinder, plant oil", engine(Kind.FOUR_STROKE, CylinderSpec.CRUDE, FuelSpec.PLANT_OIL, 0), plant4},
			{"Ported, plant oil", engine(Kind.CRANKCASE, CylinderSpec.CRUDE, FuelSpec.PLANT_OIL, 0), plant2},
			{"Cylinder, diesel, supercharger 0.5", engine(Kind.FOUR_STROKE, CylinderSpec.CRUDE, FuelSpec.DIESEL, 0.5), diesel4},
			{"Uniflow, diesel, supercharger 0.5", engine(Kind.UNIFLOW, CylinderSpec.CRUDE, FuelSpec.DIESEL, 0.5), uniflow}})
			out.append(String.format(Locale.ROOT, "| %s | %.0f | %.2f |%n", hot[0], ((Row) hot[2]).rpm,
				heat((Engine) hot[1], ((Row) hot[2]).rpm)));

		Path report = Path.of("build/reports/two-stroke.md");
		Files.createDirectories(report.getParent());
		Files.writeString(report, out.toString());

		assertTrue(plant2.power > plant4.power, "the plant oil two-stroke makes at least a crude cylinder's power");
		assertTrue(plant2.fuelPerPower() > plant4.fuelPerPower(), "and burns more for it");
		assertTrue(gas2.power > 1.2 * gas4.power && gas2.fuelPerPower() > 1.4 * gas4.fuelPerPower(), "the dirt bike: power, thirstily");
		assertTrue(gas2.rpm > gas4.rpm, "high up");
		assertTrue(gas2.torqueAt(16) < gas4.torqueAt(16), "and weak low down");
		assertTrue(uniflow.torqueAt(128) > 1.4 * diesel4.torqueAt(128), "the blown diesel: torque");
		assertTrue(plantCold, "cold plant oil lights by compression");
	}
}
