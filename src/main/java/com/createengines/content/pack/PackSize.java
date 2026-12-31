package com.createengines.content.pack;

import com.createengines.engine.EngineScale;

/**
 * The three sizes a design is packed at (benchtop designer, docs/ROADMAP-3.0.md) and what each does to the engine inside. Every
 * size is an odd fraction, so a block of the world has a block of the design in its very middle and a pack's shaft can stand in
 * line with the shaft outside ({@link #inset(int, int)}); an even one has a seam there. The
 * {@link Figures} here are what the mod ships with; a datapack can retune them through the {@code create_engines:pack_figures}
 * data map on the size's casing item, and the server's settings are laid over either ({@link PackTuning}), which is what a running
 * pack reads ({@code CEDataMaps.packFigures}).
 * <p>
 * No Minecraft imports: the arithmetic is held by unit tests.
 */
public enum PackSize {

	/** A third of the size: 27 times less volume, 44% of the output. */
	THIRD(3, 0.44, 1.15, 0.18, 0.29, 1.3f, 0.63f),
	/** A fifth of the size. */
	FIFTH(5, 0.29, 1.24, 0.13, 0.16, 1.45f, 0.5f),
	/** A ninth of the size. */
	NINTH(9, 0.18, 1.38, 0.08, 0.08, 1.65f, 0.37f);

	/** Most blocks of the world one pack's casing takes: a design bigger than that is not packed at that size. */
	public static final int MAX_CELLS = 256;

	/**
	 * How much more a small cylinder has to sweep than its share of the output, per part of the output given up: pumping and
	 * the fuel penalty's extra friction do not shrink with the cylinder, so sweeping the share alone lands under it.
	 */
	private static final double MAKE_UP = 0.04;

	/** The weight of figures that name none, as a power of their output: weight falls away faster than output does. */
	private static final double WEIGHT_POWER = 1.5;

	/**
	 * What a size does to the engine inside. All of it is applied from outside {@code engine/sim}, but for the cooling, which the
	 * simulation takes as the share of a block's surface.
	 *
	 * @param output  share of the full-size engine's dyno output a pack makes, (0, 1]
	 * @param fuel    friction on top, per SU: a small engine is thirstier, above 1
	 * @param cooling share of the full-size engine's cooling a pack sheds, from its block to the air and from its radiators,
	 *                (0, 1]
	 * @param weight  share of the full-size engine's weight on the crank (cylinders, crank blocks and flywheels), (0, 1]. Below
	 *                {@link #output}, a pack speeds up and slows down more quickly than the engine it was made from. 0 works it out
	 *                from the output
	 */
	public record Figures(double output, double fuel, double cooling, double weight) {

		public Figures {
			if (weight == 0)
				weight = Math.pow(output, WEIGHT_POWER);
		}

		/** The share of its displacement and fuel shot each cylinder of a pack is left with: a little more than {@link #output}. */
		public double swept() {
			return output + (1 - output) * MAKE_UP;
		}

		/** What the pack does to its engine. Friction scales with the sweep (a smaller cylinder rubs less) and the penalty on top. */
		public EngineScale scale() {
			return new EngineScale(swept(), swept() * fuel, cooling, weight);
		}
	}

	private final int divisor;
	private final Figures figures;
	private final float pitch;
	private final float loudness;

	PackSize(int divisor, double output, double fuel, double cooling, double weight, float pitch, float loudness) {
		this.divisor = divisor;
		this.figures = new Figures(output, fuel, cooling, weight);
		this.pitch = pitch;
		this.loudness = loudness;
	}

	/** How much quicker a pack's note is heard to fire than its crank turns: a small engine sounds higher. Only the sound. */
	public float pitch() {
		return pitch;
	}

	/** How loud a pack's note is beside the full-size engine's, 0 to 1. */
	public float loudness() {
		return loudness;
	}

	/** The figures the mod ships with, which the data map may replace. */
	public Figures figures() {
		return figures;
	}

	/** The edge of a design box is divided by this: 3, 5 or 9, always odd. */
	public int divisor() {
		return divisor;
	}

	/**
	 * Cells a design box of {@code width} by {@code height} by {@code depth} blocks stands in when packed at this size: each edge
	 * divided by the size, rounded up, and never below one block.
	 */
	public int[] footprint(int width, int height, int depth) {
		return new int[] {cells(width), cells(height), cells(depth)};
	}

	/**
	 * How far in from its casing's lowest corner a design {@code edge} blocks long stands along one axis, in blocks of the design,
	 * to be in the middle of the cells it takes. An odd block over is left on the far side.
	 */
	public int inset(int edge) {
		return spare(edge) / 2;
	}

	/**
	 * The same for a design with something to line up: its block at {@code offset} comes as near to the middle of a cell as it can
	 * without the design taking another cell, and of two places as near, the one that stands the design more in the middle.
	 */
	public int inset(int edge, int offset) {
		int best = 0;
		for (int inset = 1; inset <= spare(edge); inset++) {
			int nearer = fromMiddle(offset + best) - fromMiddle(offset + inset);
			if (nearer > 0 || nearer == 0 && Math.abs(2 * inset - spare(edge)) < Math.abs(2 * best - spare(edge)))
				best = inset;
		}
		return best;
	}

	/** How many blocks of the design are left over in the cells an {@code edge} takes. */
	public int spare(int edge) {
		return cells(edge) * divisor - edge;
	}

	private int fromMiddle(int offset) {
		return Math.abs(Math.floorMod(offset, divisor) - divisor / 2);
	}

	/** The cell of the casing, along one axis, that a block of the design at {@code offset} from the casing's corner falls in. */
	public int cell(int offset) {
		return Math.floorDiv(offset, divisor);
	}

	/** How many blocks of the world a design box of this size takes. */
	public int footprintCells(int width, int height, int depth) {
		int[] edges = footprint(width, height, depth);
		return edges[0] * edges[1] * edges[2];
	}

	private int cells(int edge) {
		if (edge < 1)
			throw new IllegalArgumentException("A design box edge is at least one block: " + edge);
		return Math.max(1, (edge + divisor - 1) / divisor);
	}

	/** The size whose name is {@code name} ("third", "fifth" or "ninth", any case), or null. */
	public static PackSize byName(String name) {
		for (PackSize size : values())
			if (size.name().equalsIgnoreCase(name))
				return size;
		return null;
	}
}
