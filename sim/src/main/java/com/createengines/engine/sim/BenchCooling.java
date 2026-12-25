package com.createengines.engine.sim;

/**
 * Gives a copy of an engine the block and the cooling of the engine it was copied from, spending none of the coolant: a copy run
 * to see what heat does to it must leave the radiators and the pan as they stand. It reads as cooling kept filled.
 */
final class BenchCooling {

	private BenchCooling() {
	}

	static void match(EngineSimulation live, EngineSimulation copy) {
		copy.thermal()
			.setSurface(live.thermal()
				.surface());
		copy.setRadiators(filled(live.thermal()
			.radiators()));
		copy.setCoolant(filled(live.coolant()));
	}

	private static Radiator.Supply filled(Radiator.Supply real) {
		return new Radiator.Supply() {
			@Override
			public int count() {
				return real.count();
			}

			@Override
			public double quality(int i) {
				return real.quality(i);
			}

			@Override
			public double airflow(int i) {
				return real.airflow(i);
			}

			@Override
			public void ran(int i, double shed, double boiled) {
				// Nothing is boiled off the real radiator
			}
		};
	}

	private static CoolantSupply filled(CoolantSupply real) {
		return new CoolantSupply() {
			@Override
			public double draw(double mb) {
				return real.quality() > 0 ? mb : 0;
			}

			@Override
			public double quality() {
				return real.quality();
			}
		};
	}
}
