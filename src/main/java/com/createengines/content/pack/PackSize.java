package com.createengines.content.pack;

import com.createengines.engine.EngineScale;

/**
 * The three sizes a design is packed at (benchtop designer, docs/ROADMAP-3.0.md) and what each does to the engine inside. The
 * {@link Figures} here are what the mod ships with; a datapack can retune them through the {@code create_engines:pack_figures}
 * data map on the size's casing item, which is what a running pack reads ({@code CEDataMaps.packFigures}).
 * <p>
 * No Minecraft imports: the arithmetic is held by unit tests.
 */
public enum PackSize {

	/** Half size: eight times less volume, 60% of the output. */
	HALF(2, 0.60, 1.10, 0.24, 1.2f, 0.75f),
	/** Quarter size. */
	QUARTER(4, 0.35, 1.20, 0.15, 1.4f, 0.55f),
	/** Eighth size. */
	EIGHTH(8, 0.20, 1.35, 0.09, 1.6f, 0.4f);

	/** Most blocks of the world one pack's casing takes: a design bigger than that is not packed at that size. */
	public static final int MAX_CELLS = 256;

	/**
	 * How much more a small cylinder has to sweep than its share of the output, per part of the output given up: pumping and
	 * the fuel penalty's extra friction do not shrink with the cylinder, so sweeping the share alone lands under it.
	 */
	private static final double MAKE_UP = 0.045;

	/**
	 * What a size does to the engine inside. All of it is applied from outside {@code engine/sim}, but for the cooling, which the
	 * simulation takes as the share of a block's surface.
	 *
	 * @param output  share of the full-size engine's dyno output a pack makes, (0, 1]
	 * @param fuel    friction on top, per SU: a small engine is thirstier, above 1
	 * @param cooling share of the full-size engine's cooling a pack sheds, from its block to the air and from its radiators,
	 *                (0, 1]
	 */
	public record Figures(double output, double fuel, double cooling) {

		/** The share of its displacement and fuel shot each cylinder of a pack is left with: a little more than {@link #output}. */
		public double swept() {
			return output + (1 - output) * MAKE_UP;
		}

		/** What the pack does to its engine. Friction scales with the sweep (a smaller cylinder rubs less) and the penalty on top. */
		public EngineScale scale() {
			return new EngineScale(swept(), swept() * fuel, cooling);
		}
	}

	private final int divisor;
	private final Figures figures;
	private final float pitch;
	private final float loudness;

	PackSize(int divisor, double output, double fuel, double cooling, float pitch, float loudness) {
		this.divisor = divisor;
		this.figures = new Figures(output, fuel, cooling);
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

	/** The edge of a design box is divided by this: 2, 4 or 8. */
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

	/** The cell of the casing, along one axis, that a design's block at {@code offset} along it falls in. */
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

	/** The size whose name is {@code name} ("half", "quarter" or "eighth", any case), or null. */
	public static PackSize byName(String name) {
		for (PackSize size : values())
			if (size.name().equalsIgnoreCase(name))
				return size;
		return null;
	}
}
