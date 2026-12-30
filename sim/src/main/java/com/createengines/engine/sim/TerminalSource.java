package com.createengines.engine.sim;

/**
 * One two-terminal source in another mod's circuit: an EMF behind a resistance, fed from a store of Forge Energy. The circuit
 * is solved by the other mod; each tick this reads the voltage that solve left across the terminals, books the energy that
 * crossed them against the store, and says what to put into the next solve. No Minecraft types, so it is unit tested.
 * <p>
 * A real source only passes current one way when its store is empty, full or not for spending, which neither mod's circuit has
 * a part for. So it opens (a resistance of {@link #OPEN_OHMS}) when current flows the forbidden way, and closes again when the
 * voltage across it shows the allowed way. Energy is never made: what leaves the EMF is owed until the store has paid it.
 */
public final class TerminalSource {

	/** The resistance of an open source. */
	public static final double OPEN_OHMS = 1e9;
	/** How far past the EMF the terminals must be before an open source closes: more than the ripple of a solve. */
	private static final double MARGIN = 0.2;
	/** No source here passes more: a solve that says otherwise is not to be believed. */
	private static final double MOST_AMPS = 10_000;

	/** The energy behind the source, in Forge Energy. */
	public interface Store {
		/** Takes up to {@code energy} and returns how much it gave. */
		int take(int energy);

		/** Puts in up to {@code energy} and returns how much it took. */
		int give(int energy);

		/** Whether anything can be taken now. */
		boolean canGive();

		/** Whether there is room, and it may be filled. */
		boolean canTake();
	}

	private double emf;
	private double ohms = OPEN_OHMS;
	/** Forge Energy that has left the EMF and not yet been taken from the store (negative: come in and not yet put in). */
	private double owed;
	private boolean conducting;
	private double volts;
	private double amps;

	/** The EMF to put in the circuit, in volts. */
	public double emf() {
		return emf;
	}

	/** The resistance in series with it, in ohms: {@link #OPEN_OHMS} while open. */
	public double ohms() {
		return ohms;
	}

	/** The volts across the terminals at the last step. */
	public double volts() {
		return volts;
	}

	/** The amps out of the source at the last step: negative while it is being charged. */
	public double amps() {
		return amps;
	}

	/** Opens the source, as when nothing is wired to it: nothing flows and nothing is read. */
	public void disconnect() {
		conducting = false;
		ohms = OPEN_OHMS;
		volts = 0;
		amps = 0;
	}

	/**
	 * @param terminalVolts  the voltage across the terminals in the solve made with {@link #emf()} and {@link #ohms()}
	 * @param nextEmf        the EMF the source should have now
	 * @param nextOhms       its internal resistance now
	 * @param fePerWattTick  the other mod's rate: Forge Energy a watt is worth each tick
	 */
	public void step(double terminalVolts, double nextEmf, double nextOhms, double fePerWattTick, Store store) {
		volts = Double.isFinite(terminalVolts) ? terminalVolts : 0;
		amps = ohms >= OPEN_OHMS || !Double.isFinite(terminalVolts) ? 0
			: SimMath.clamp((emf - terminalVolts) / ohms, -MOST_AMPS, MOST_AMPS);
		owed += emf * amps * Math.max(0, fePerWattTick);
		settle(store);

		// Owing more than the store has paid counts as empty, so a flat source cannot run up a debt
		boolean canGive = owed < 1 && store.canGive();
		boolean canTake = store.canTake();
		if (conducting) {
			if ((amps > 1e-6 && !canGive) || (amps < -1e-6 && !canTake))
				conducting = false;
		} else if (canGive && canTake || canGive && volts < nextEmf - MARGIN || canTake && volts > nextEmf + MARGIN) {
			conducting = true;
		}
		if (!canGive && !canTake)
			conducting = false;
		emf = Double.isFinite(nextEmf) ? Math.max(0, nextEmf) : 0;
		ohms = conducting && nextOhms > 0 ? nextOhms : OPEN_OHMS;
	}

	private void settle(Store store) {
		if (owed >= 1) {
			int wanted = (int) Math.min(Integer.MAX_VALUE, Math.floor(owed));
			owed -= SimMath.clamp(store.take(wanted), 0, wanted);
		} else if (owed <= -1) {
			int in = (int) Math.min(Integer.MAX_VALUE, Math.floor(-owed));
			store.give(in);
			// What found no room is lost, never saved up
			owed += in;
		}
	}
}
