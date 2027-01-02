package com.createengines.engine.sim;

/** The volts and ohms of this mod's parts as other mods' circuits see them. No Minecraft types, so it is unit tested. */
public final class TerminalElectrics {

	/** A flat battery's EMF and a full one's. */
	public static final double FLAT_VOLTS = 11.8;
	public static final double FULL_VOLTS = 12.7;
	/** What the Alternator's regulator holds, and the resistance behind it. */
	public static final double ALTERNATOR_VOLTS = 14.4;
	public static final double ALTERNATOR_OHMS = 0.2;

	private TerminalElectrics() {
	}

	/** The EMF of a battery this full, 0 to 1. */
	public static double batteryVolts(double fraction) {
		return FLAT_VOLTS + (FULL_VOLTS - FLAT_VOLTS) * SimMath.clamp(fraction, 0, 1);
	}

	/** The internal resistance of a battery: less in a bigger one, and more in a cold one of a kind the cold holds back. */
	public static double batteryOhms(BatteryTier tier, double cold) {
		double warm = switch (tier) {
			case PLAIN -> 0.25;
			case DRY_CELL -> 0.4;
			case LARGE -> 0.1;
		};
		return warm * (1 + 3 * SimMath.clamp(cold, 0, 1) * tier.coldLoss());
	}

	/**
	 * The regulator's next EMF. It holds {@link #ALTERNATOR_VOLTS} and lowers it in small steps while the circuit draws more
	 * than the alternator is making, so a heavy load sags it.
	 *
	 * @param emf   the EMF of the last solve
	 * @param watts what left that EMF
	 * @param most  what the alternator is making, in watts
	 */
	public static double regulate(double emf, double watts, double most) {
		if (most <= 0 || !(emf > 0))
			return ALTERNATOR_VOLTS;
		if (watts > most * 1.05)
			return emf * Math.max(0.97, Math.sqrt(Math.sqrt(most / watts)));
		return watts < most * 0.95 ? Math.min(ALTERNATOR_VOLTS, emf * 1.01) : emf;
	}
}
