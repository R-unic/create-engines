package com.createengines.content.pack;

import com.createengines.engine.EngineScale;

/**
 * The three sizes a design is packed at (benchtop designer, docs/ROADMAP-3.0.md) and what each does to the engine inside. The
 * figures are the author's first proposal, none approved, and they live here and nowhere else so that tuning them after playing
 * is one edit. A pack applies {@link #output} to each cylinder's displacement, shot and friction through {@code PartStats}, the
 * {@link #fuel} penalty to friction, and {@link #cooling} to its radiators' quality, all from outside {@code engine/sim}.
 * <p>
 * No Minecraft imports: the arithmetic is held by unit tests.
 */
public enum PackSize {

	/** Half size: eight times less volume, 60% of the output. */
	HALF(2, 0.60, 1.10, 0.50, 1.2f, 0.75f),
	/** Quarter size. */
	QUARTER(4, 0.35, 1.20, 0.25, 1.4f, 0.55f),
	/** Eighth size. */
	EIGHTH(8, 0.20, 1.35, 0.12, 1.6f, 0.4f);

	/** Most blocks of the world one pack's casing takes: a design bigger than that is not packed at that size. */
	public static final int MAX_CELLS = 256;

	private final int divisor;
	private final double output;
	private final double fuel;
	private final double cooling;
	private final float pitch;
	private final float loudness;

	PackSize(int divisor, double output, double fuel, double cooling, float pitch, float loudness) {
		this.divisor = divisor;
		this.output = output;
		this.fuel = fuel;
		this.cooling = cooling;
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

	/** What this size does to the engine inside: output and fuel penalty on the cylinders' swept volume and friction, cooling on the radiators.
	 * Friction scales with the output (a smaller cylinder rubs less) and with the fuel penalty on top (it rubs more per SU). */
	public EngineScale scale() {
		return new EngineScale(output, output * fuel, cooling);
	}

	/** The edge of a design box is divided by this: 2, 4 or 8. */
	public int divisor() {
		return divisor;
	}

	/** Share of the full-size engine's output that a pack of this size makes, 0 to 1. */
	public double output() {
		return output;
	}

	/** Fuel per SU compared with the full-size engine: above 1, since a small engine is thirstier. */
	public double fuel() {
		return fuel;
	}

	/** Share of the full-size engine's cooling that a pack sheds, 0 to 1. */
	public double cooling() {
		return cooling;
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
