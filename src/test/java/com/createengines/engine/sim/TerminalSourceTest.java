package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TerminalSourceTest {

	/** Ten FE a watt, as Power Grid has it. */
	private static final double RATE = 10;

	private static final class Cell implements TerminalSource.Store {
		int held;
		final int capacity;

		Cell(int held, int capacity) {
			this.held = held;
			this.capacity = capacity;
		}

		@Override
		public int take(int energy) {
			int out = Math.min(energy, held);
			held -= out;
			return out;
		}

		@Override
		public int give(int energy) {
			int in = Math.min(energy, capacity - held);
			held += in;
			return in;
		}

		@Override
		public boolean canGive() {
			return held > 0;
		}

		@Override
		public boolean canTake() {
			return held < capacity;
		}
	}

	/** The voltage across a source wired to a resistor, as a circuit solver gives it. */
	private static double loaded(TerminalSource source, double load) {
		return source.emf() * load / (load + source.ohms());
	}

	/** Joins two sources terminal to terminal and returns the voltage across both. */
	private static double joined(TerminalSource a, TerminalSource b) {
		return (a.emf() / a.ohms() + b.emf() / b.ohms()) / (1 / a.ohms() + 1 / b.ohms());
	}

	@Test
	void aLoadIsPaidForFromTheStore() {
		TerminalSource source = new TerminalSource();
		Cell cell = new Cell(1_000_000, 1_000_000);
		double spentByCircuit = 0;
		double volts = 0;
		for (int tick = 0; tick < 100; tick++) {
			source.step(volts, 12, 0.25, RATE, cell);
			volts = loaded(source, 6);
			if (source.ohms() < TerminalSource.OPEN_OHMS)
				spentByCircuit += 12 * (12 - volts) / 0.25 * RATE;
		}
		assertEquals(spentByCircuit, 1_000_000 - cell.held, spentByCircuit * 0.02);
		assertTrue(spentByCircuit > 10_000);
		assertEquals(12 / 6.25, source.amps(), 1e-6);
	}

	@Test
	void anEmptyStoreGivesALoadNothing() {
		TerminalSource source = new TerminalSource();
		Cell cell = new Cell(0, 1000);
		double volts = 0;
		for (int tick = 0; tick < 50; tick++) {
			source.step(volts, 12, 0.25, RATE, cell);
			assertEquals(TerminalSource.OPEN_OHMS, source.ohms());
			volts = loaded(source, 6);
		}
		assertEquals(0, cell.held);
	}

	@Test
	void aFlatOneOpensAndDoesNotRunUpADebt() {
		TerminalSource source = new TerminalSource();
		Cell cell = new Cell(500, 1_000_000);
		double volts = 0;
		double given = 0;
		for (int tick = 0; tick < 100; tick++) {
			source.step(volts, 12, 0.25, RATE, cell);
			volts = loaded(source, 1);
			if (source.ohms() < TerminalSource.OPEN_OHMS)
				given += 12 * (12 - volts) / 0.25 * RATE;
		}
		assertEquals(0, cell.held);
		// No more than what it held and the one solve that emptied it
		assertTrue(given <= 500 + 12 * (12 / 1.25) * RATE + 1, "gave " + given);
	}

	@Test
	void oneChargesAnotherAndNoEnergyIsMade() {
		TerminalSource high = new TerminalSource();
		TerminalSource low = new TerminalSource();
		Cell from = new Cell(500_000, 1_000_000);
		Cell to = new Cell(0, 1_000_000);
		double volts = 0;
		for (int tick = 0; tick < 500; tick++) {
			high.step(volts, 14.4, 0.2, RATE, from);
			low.step(volts, 11.8, 0.25, RATE, to);
			volts = joined(high, low);
		}
		assertTrue(to.held > 0, "nothing arrived");
		assertTrue(to.held < 500_000 - from.held, "gained " + to.held + " for " + (500_000 - from.held));
		assertTrue(low.amps() < 0);
	}

	@Test
	void aFullStoreTakesNothingAndTheChargerKeepsItsEnergy() {
		TerminalSource charger = new TerminalSource();
		TerminalSource full = new TerminalSource();
		Cell from = new Cell(500_000, 1_000_000);
		Cell to = new Cell(1000, 1000);
		double volts = 0;
		for (int tick = 0; tick < 200; tick++) {
			charger.step(volts, 14.4, 0.2, RATE, from);
			full.step(volts, 12.7, 0.25, RATE, to);
			volts = joined(charger, full);
		}
		assertTrue(500_000 - from.held < 2_000, "lost " + (500_000 - from.held));
		assertEquals(0, full.amps(), 1e-3);
	}

	@Test
	void aBadVoltageBooksNothing() {
		TerminalSource source = new TerminalSource();
		Cell cell = new Cell(1000, 2000);
		source.step(0, 12, 0.25, RATE, cell);
		source.step(Double.NaN, 12, 0.25, RATE, cell);
		assertEquals(1000, cell.held);
		assertEquals(0, source.amps());
		source.disconnect();
		assertFalse(source.ohms() < TerminalSource.OPEN_OHMS);
	}

	@Test
	void theRegulatorHoldsItsVoltsAndSagsUnderTooMuchLoad() {
		double emf = TerminalElectrics.ALTERNATOR_VOLTS;
		for (int tick = 0; tick < 400; tick++) {
			double amps = emf / (1 + TerminalElectrics.ALTERNATOR_OHMS);
			emf = TerminalElectrics.regulate(emf, emf * amps, 40);
		}
		assertEquals(40, emf * emf / 1.2, 40 * 0.08);
		assertEquals(TerminalElectrics.ALTERNATOR_VOLTS, TerminalElectrics.regulate(TerminalElectrics.ALTERNATOR_VOLTS, 1, 40), 1e-9);
	}

	@Test
	void batteriesSagWithChargeAndCold() {
		assertEquals(TerminalElectrics.FLAT_VOLTS, TerminalElectrics.batteryVolts(0), 1e-9);
		assertEquals(TerminalElectrics.FULL_VOLTS, TerminalElectrics.batteryVolts(2), 1e-9);
		assertTrue(TerminalElectrics.batteryOhms(BatteryTier.LARGE, 0) < TerminalElectrics.batteryOhms(BatteryTier.PLAIN, 0));
		assertTrue(TerminalElectrics.batteryOhms(BatteryTier.PLAIN, 1) > TerminalElectrics.batteryOhms(BatteryTier.PLAIN, 0));
		assertEquals(TerminalElectrics.batteryOhms(BatteryTier.DRY_CELL, 0), TerminalElectrics.batteryOhms(BatteryTier.DRY_CELL, 1));
	}

	/** A store that only notes what it is asked. */
	private static final class Ledger implements TerminalSource.Store {
		boolean gives;
		boolean takes;
		int asked;
		int given;

		Ledger(boolean gives, boolean takes) {
			this.gives = gives;
			this.takes = takes;
		}

		@Override
		public int take(int energy) {
			asked += energy;
			return 0;
		}

		@Override
		public int give(int energy) {
			given += energy;
			return energy;
		}

		@Override
		public boolean canGive() {
			return gives;
		}

		@Override
		public boolean canTake() {
			return takes;
		}
	}

	private static boolean closed(TerminalSource source) {
		return source.ohms() < TerminalSource.OPEN_OHMS;
	}

	@Test
	void anOpenSourceClosesOnlyPastTheMargin() {
		TerminalSource giver = new TerminalSource();
		giver.step(12.0 - 0.2, 12, 1, RATE, new Ledger(true, false));
		assertFalse(closed(giver), "at the margin");
		giver.step(12.1, 12, 1, RATE, new Ledger(true, false));
		assertFalse(closed(giver), "a higher voltage is not a load");
		giver.step(11.7, 12, 1, RATE, new Ledger(true, false));
		assertTrue(closed(giver));
		assertEquals(11.7, giver.volts());

		TerminalSource taker = new TerminalSource();
		taker.step(12.0 + 0.2, 12, 1, RATE, new Ledger(false, true));
		assertFalse(closed(taker), "at the margin");
		taker.step(11.9, 12, 1, RATE, new Ledger(false, true));
		assertFalse(closed(taker), "a lower voltage is not a charger");
		taker.step(12.3, 12, 1, RATE, new Ledger(false, true));
		assertTrue(closed(taker));
	}

	@Test
	void aWholeUnitOwedIsAskedForAndCountsAsEmptyUntilPaid() {
		TerminalSource source = new TerminalSource();
		Ledger ledger = new Ledger(true, true);
		source.step(0, 1, 1, 1, ledger);
		assertTrue(closed(source));
		// One volt, one amp, one FE a watt: exactly one unit, which the store does not pay
		source.step(0, 1, 1, 1, ledger);
		assertEquals(1, ledger.asked);
		assertFalse(closed(source), "a whole unit owed is already too much");
		ledger.takes = false;
		source.step(0, 1, 1, 1, ledger);
		assertFalse(closed(source), "a unit is still owed");
	}

	@Test
	void aWholeUnitThatCameInIsPutIn() {
		TerminalSource source = new TerminalSource();
		Ledger ledger = new Ledger(true, true);
		source.step(0, 1, 1, 1, ledger);
		source.step(2, 1, 1, 1, ledger);
		assertEquals(-1, source.amps());
		assertEquals(1, ledger.given);
	}

	@Test
	void aTrickleTooSmallToCountDoesNotOpenIt() {
		TerminalSource out = new TerminalSource();
		out.step(0, 1e-6, 1, RATE, new Ledger(true, true));
		out.step(0, 1e-6, 1, RATE, new Ledger(false, true));
		assertTrue(closed(out));
		TerminalSource in = new TerminalSource();
		in.step(0, 0, 1, RATE, new Ledger(true, true));
		in.step(1e-6, 0, 1, RATE, new Ledger(true, false));
		assertTrue(closed(in));
	}

	@Test
	void anOpenOrNonsenseResistanceCarriesNothing() {
		TerminalSource source = new TerminalSource();
		source.step(0, 12, TerminalSource.OPEN_OHMS, RATE, new Ledger(true, true));
		source.step(0, 12, TerminalSource.OPEN_OHMS, RATE, new Ledger(true, true));
		assertEquals(0, source.amps());
		source.step(0, 12, 0, RATE, new Ledger(true, true));
		assertEquals(TerminalSource.OPEN_OHMS, source.ohms());
	}

	@Test
	void theRegulatorMovesOnlyOutsideItsBand() {
		assertEquals(12, TerminalElectrics.regulate(12, 105, 100));
		assertEquals(12, TerminalElectrics.regulate(12, 100, 100));
		assertEquals(12, TerminalElectrics.regulate(12, 95, 100));
		assertEquals(12 * 1.01, TerminalElectrics.regulate(12, 90, 100), 1e-12);
		assertEquals(12 * 0.97, TerminalElectrics.regulate(12, 1000, 100), 1e-12);
		assertEquals(TerminalElectrics.ALTERNATOR_VOLTS, TerminalElectrics.regulate(10, 5, 0));
		assertEquals(TerminalElectrics.ALTERNATOR_VOLTS, TerminalElectrics.regulate(0, 0, 100));
	}
}
