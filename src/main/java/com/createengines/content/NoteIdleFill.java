package com.createengines.content;

/**
 * An engine's own idle. A shaft here idles at about 60 RPM, where a six fires three times a second: a tick, a gap, a tick,
 * like a stationary engine and nothing like a truck, which idles near 600 RPM and fires thirty times a second. So an idling
 * compression engine of four cylinders or more is heard with softer beats between its firings, evenly spaced, up to what it
 * would fire at {@link #HEARD_RPM}. The firings themselves keep the crank's time, with their flames, and hit hardest.
 * <p>
 * Every beat, and every idling engine's every cylinder, has a strength of its own, the same each cycle and different from
 * one engine to the next, so an idle lopes and no two engines sound quite alike. All of it goes as the engine takes up
 * work: a pull is as it was. Pure Java; the sound thread alone uses it.
 */
final class NoteIdleFill {

	/** The speed an idling diesel is heard to turn at, at the slowest, and the most beats a second it is given. */
	static final float HEARD_RPM = 600;
	static final float MOST_A_SECOND = 32;
	static final int MOST_BEATS = 12;
	/** With fewer cylinders each firing is meant to be heard by itself. */
	static final int FEWEST_CYLINDERS = 4;
	/** A filled beat's strength beside a firing's, and how far the beats of an engine differ from each other. */
	static final float BEAT = 0.55f;
	private static final float LOPE = 0.35f;
	/** How far an idling engine's cylinders differ from each other. */
	static final float CHARACTER = 0.18f;
	/** The load up to which all of this is heard, and from which none: an idle drives next to nothing. */
	static final float ALL_TO = 0.15f;
	static final float NONE_FROM = 0.38f;
	/** How far past the next whole number of beats the speed must go before the count changes. */
	private static final float HOLDS = 0.55f;
	/** The share of the way to a changed idle each slow step moves: about a quarter of a second in all. */
	private static final float GLIDE =
		EngineNoteSynth.SLOW_EVERY / (0.25f * EngineNoteSynth.SAMPLE_RATE);
	private static final double CYCLE = 720;

	private final int seed;
	private int beats = 1;
	private float share;
	/** How much of an idle there is, whether or not beats are filled in it. */
	private float idle;
	/** The beat the cycle was last in. */
	private int last = -1;
	/** The mean of this engine's cylinders' figures and their spread about it, and how many cylinders they are over. */
	private float mean;
	private float spread;
	private int counted;

	NoteIdleFill(int seed) {
		this.seed = seed * 0x2C1B3C6D;
	}

	/**
	 * Takes up how the engine is working; every {@link EngineNoteSynth#SLOW_EVERY} samples.
	 *
	 * @param cylinders  firings a cycle
	 * @param burning    how much of the note is burning, 0 to 1: an engine only turned over does not idle
	 * @param compression whether it is a diesel, which is what gets the filled beats
	 * @param pistons    false for a rotary, and while braking, starting or stalling, when the engine's own time is heard
	 */
	void follow(int cylinders, float rpm, float load, float burning, boolean compression, boolean pistons) {
		float lit = Math.clamp((burning - NoteThrottle.COASTING) / (NoteThrottle.WORKING - NoteThrottle.COASTING), 0f, 1f);
		float wanted = pistons ? idling(load) * lit : 0;
		idle = toward(idle, wanted);
		if (cylinders != counted)
			count(cylinders);
		boolean fills = compression && cylinders >= FEWEST_CYLINDERS && rpm > 1;
		share = toward(share, fills ? wanted : 0);
		if (!fills) {
			beats = 1;
			return;
		}
		float ideal = Math.clamp(Math.min(HEARD_RPM, MOST_A_SECOND * 120 / cylinders) / rpm, 1f, MOST_BEATS);
		if (Math.abs(ideal - beats) > HOLDS)
			beats = Math.round(ideal);
	}

	/** How much of an idle there is in an engine working this hard, 1 to 0. */
	static float idling(float load) {
		float along = Math.clamp((load - ALL_TO) / (NONE_FROM - ALL_TO), 0f, 1f);
		return 1 - along * along * (3 - 2 * along);
	}

	private void count(int cylinders) {
		counted = cylinders;
		float sum = 0;
		for (int i = 0; i < cylinders; i++)
			sum += own(i * MOST_BEATS);
		mean = cylinders > 0 ? sum / cylinders : 0;
		float squares = 0;
		for (int i = 0; i < cylinders; i++) {
			float off = own(i * MOST_BEATS) - mean;
			squares += off * off;
		}
		spread = cylinders > 0 ? squares / cylinders : 0;
	}

	private static float toward(float from, float to) {
		float next = from + (to - from) * GLIDE;
		return to == 0 && next < 0.001f ? 0 : next;
	}

	/** How many times as many beats are heard as the engine fires. */
	float crowd() {
		return 1 + (beats - 1) * share;
	}

	boolean filling() {
		return share > 0 && beats > 1;
	}

	/**
	 * Once a sample while {@link #filling}: the firing after which the cycle has just stepped into a filled beat, or -1.
	 *
	 * @param phase  where in the cycle it is, 0 to 720
	 * @param angles where each firing is, sorted
	 */
	int due(double phase, float[] angles) {
		int count = angles.length;
		if (count == 0)
			return -1;
		int index = NoteFirings.firstAfter(angles, phase) - 1;
		if (index < 0)
			index = count - 1;
		double from = angles[index];
		double to = index + 1 < count ? angles[index + 1] : angles[0] + CYCLE;
		// Two cylinders firing as one have no gap to fill between them
		if (to - from < 1)
			return -1;
		double at = phase >= from ? phase : phase + CYCLE;
		int beat = (int) ((at - from) * beats / (to - from));
		int slot = index * MOST_BEATS + beat;
		if (slot == last)
			return -1;
		last = slot;
		return beat > 0 && beat < beats ? index : -1;
	}

	/** How hard the beat {@link #due} last gave hits, beside a firing of 1. */
	float beat() {
		return BEAT * share * (1 + LOPE * own(last));
	}

	/**
	 * What the firing at {@code index} of the cycle is multiplied by for being this engine's, at idle. Over a cycle they
	 * even out, so it changes the engine's pattern and not how loud it is.
	 */
	float cylinder(int index) {
		float far = CHARACTER * idle;
		// Divided by the strength they would add together, as louder ones count for more than quieter ones take away
		return (1 + far * (own(index * MOST_BEATS) - mean)) / (float) Math.sqrt(1 + far * far * spread);
	}

	/** A fixed figure for one place in this engine's cycle, -1 to 1. */
	private float own(int place) {
		int hash = (place + seed + 1) * 0x9E3779B1;
		hash ^= hash >>> 15;
		hash *= 0x85EBCA6B;
		return ((hash >>> 8) & 0xFFFF) / 32767.5f - 1;
	}

	void clear() {
		beats = 1;
		share = idle = 0;
		last = -1;
	}
}
