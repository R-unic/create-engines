package com.createengines.content.pack;

/**
 * The server's settings for packed engines ({@code [packed]} in the server config), laid over a size's {@link PackSize.Figures},
 * whether those are the mod's own or a datapack's. Everything at 1 changes nothing.
 * <p>
 * No Minecraft imports: the arithmetic is held by unit tests.
 *
 * @param output      scale on what every pack makes
 * @param third       the same for a pack at a third of the size alone, on top
 * @param fifth       the same at a fifth
 * @param ninth       the same at a ninth
 * @param fuelPenalty scale on the extra fuel a pack burns for each SU: 0 makes it as thrifty as the full engine
 * @param cooling     scale on the share of its cooling a pack keeps
 * @param spinUp      how many times as quickly a pack speeds up and slows down
 * @param falloff     how steeply every figure changes with size, as a power: 0 gives a pack the full engine's figures
 */
public record PackTuning(double output, double third, double fifth, double ninth, double fuelPenalty, double cooling, double spinUp,
						 double falloff) {

	/** Every figure as the size or a datapack gives it. */
	public static final PackTuning NONE = new PackTuning(1, 1, 1, 1, 1, 1, 1, 1);

	/** The least share of the full engine's output, cooling or weight the settings can leave a pack. */
	static final double LEAST = 0.01;

	private static volatile PackTuning current = NONE;

	/** The settings in force: the server's, on a client too once it has been told them. */
	public static PackTuning current() {
		return current;
	}

	/** Puts the settings in force; the config calls it whenever it is read. */
	public static void configure(PackTuning tuning) {
		current = tuning;
	}

	/**
	 * What a pack at {@code size} runs on, given its {@code figures}. A pack is never better than the engine it was made from:
	 * output, cooling and weight stop at the full engine's, and it never burns less for each SU. Its weight follows its output,
	 * so a pack given more power by the settings answers no quicker and runs no rougher for it.
	 */
	public PackSize.Figures apply(PackSize size, PackSize.Figures figures) {
		if (equals(NONE))
			return figures;
		double share = Math.pow(figures.output(), falloff);
		double made = share(share * output * of(size));
		double weight = Math.pow(figures.weight(), falloff) * made / share / spinUp;
		return new PackSize.Figures(made, 1 + (Math.pow(figures.fuel(), falloff) - 1) * fuelPenalty,
			share(Math.pow(figures.cooling(), falloff) * cooling), share(weight));
	}

	private double of(PackSize size) {
		return switch (size) {
			case THIRD -> third;
			case FIFTH -> fifth;
			case NINTH -> ninth;
		};
	}

	private static double share(double value) {
		return Math.max(LEAST, Math.min(1, value));
	}
}
