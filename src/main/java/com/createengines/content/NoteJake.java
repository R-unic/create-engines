package com.createengines.content;

/**
 * A compression brake's bark, the sound of a Jake brake: each release is a hammering run of hard, evenly spaced cracks of
 * pressure, ringing the stack and driven flat. The run starts where the engine fires and is cut into the gap to the next
 * release, so it stays in time with the crank: a slow engine goes "braaap, braaap", a faster one runs it all together
 * with each cylinder's first crack standing out.
 * <p>
 * Nothing here is noise. Pure Java; the sound thread alone uses it.
 */
final class NoteJake {

	private static final int RATE = EngineNoteSynth.SAMPLE_RATE;
	private static final int OUTLETS = EngineNoteSynth.MOST_OUTLETS;

	/** Cracks a second in a run, and how many more when releases come fast. */
	private static final float RATTLE = 62f;
	private static final float RATTLE_UP = 34f;
	/** Releases a second at which the rattle is at its quickest. */
	private static final float QUICKEST_AT = 40f;
	/** The longest a run lasts, seconds: under a slow engine there is quiet between. */
	private static final double LONGEST = 0.17;
	/** The first crack over the rest, and what is left of them by the run's end. */
	private static final float FIRST = 1.35f;
	private static final float LAST = 0.4f;
	/** Releases a second at which each has come down by 3 dB. */
	private static final float CROWDED_AT = 14;

	/** The stack's modes: pitch under a mid-sized cylinder, seconds to fall to about a third, and share of the bark. */
	private static final double[] PITCH = {125, 390, 980, 2150};
	private static final double[] FALL = {0.006, 0.0042, 0.0024, 0.0012};
	private static final float[] SHARE = {0.55f, 0.8f, 1f, 0.85f};
	/** How much of the crack itself is heard beside what it rings. */
	private static final float FRONT = 1.3f;
	private static final float FRONT_FALL = (float) Math.exp(-1 / (0.0005 * RATE));
	/** How far the crack's low-pass follows each sample: a pole near 3 kHz. */
	private static final float FRONT_EDGE = 0.43f;
	/** How hard the whole is driven into its own clip, and how loud it comes out. */
	private static final float DRIVE = 1.7f;
	private static final float LOUD = 17f;
	/** The shove down the pipe beside it. */
	private static final float BLOW = 5f;
	private static final float BLOW_FALL = (float) Math.exp(-1 / (0.0028 * RATE));
	private static final float BLOW_RISE = (float) (1 - Math.exp(-2 * Math.PI * 700 / RATE));
	private static final float SILENT = 0.0004f;

	/** One way out, open or through mufflers: its crack and the modes it rings. */
	private static final class Stack {
		private final NoteRing[] modes = {new NoteRing(), new NoteRing(), new NoteRing(), new NoteRing()};
		private float kick;
		private float front;
		private float edged;
		private boolean sounding;
		private float out;

		void tune(float size) {
			double scale = 1.22 - 0.44 * size;
			for (int i = 0; i < modes.length; i++)
				modes[i].tune(PITCH[i] * scale, FALL[i] / scale);
		}

		void strike(float amount) {
			if (amount <= 0)
				return;
			kick += amount;
			front += amount;
			sounding = true;
		}

		void advance() {
			out = 0;
			if (!sounding)
				return;
			front = Denormals.flush(front * FRONT_FALL);
			edged = Denormals.flush(edged + FRONT_EDGE * (front - edged));
			float sum = edged * FRONT;
			boolean ringing = edged > SILENT || front > SILENT;
			for (int i = 0; i < modes.length; i++) {
				sum += modes[i].next(kick) * SHARE[i];
				ringing |= modes[i].ringing();
			}
			kick = 0;
			out = NoteMath.tanh(sum * DRIVE) * LOUD;
			sounding = ringing;
		}

		void clear() {
			for (NoteRing mode : modes)
				mode.clear();
			kick = front = edged = out = 0;
			sounding = false;
		}
	}

	private final Stack open = new Stack();
	private final Stack shut = new Stack();
	private final float[] blowDrive = new float[OUTLETS];
	private final float[] blow = new float[OUTLETS];
	private float size = -1;

	/** The run in hand: cracks still to come, samples to the next and between them, and how hard the next is. */
	private int left;
	private float until;
	private float period;
	private float level;
	private float fade;
	private int out;
	private float muffled;

	/**
	 * A compression release out of {@code outlet}.
	 *
	 * @param strength the firing's strength times how hard the brake is on, about 1 for a whole one
	 * @param size     how big each cylinder sounds, 0 to 1
	 * @param muffle   how muffled the outlet is
	 * @param apart    releases a second
	 */
	void release(int outlet, float strength, float size, float muffle, float apart) {
		if (size != this.size) {
			this.size = size;
			open.tune(size);
			shut.tune(size);
		}
		// Releases crowding together each give way a little, or a fast engine would only be one flat roar
		strength /= (float) Math.sqrt(1 + apart / CROWDED_AT);
		float longest = (float) (LONGEST * RATE);
		float span = apart > 0 ? Math.min(longest, RATE / apart) : longest;
		float rattle = RATE / (RATTLE + RATTLE_UP * Math.min(1f, apart / QUICKEST_AT));
		int cracks = Math.max(1, Math.round(span / rattle));
		period = span / cracks;
		fade = cracks > 2 ? (float) Math.pow(LAST, 1.0 / (cracks - 2)) : 1;
		out = outlet;
		muffled = muffle;
		crack(strength * FIRST);
		left = cracks - 1;
		level = strength;
		until = period;
	}

	private void crack(float amount) {
		open.strike(amount * (1 - muffled));
		shut.strike(amount * muffled);
		blowDrive[out] += amount;
	}

	/** Moves on a sample. */
	void advance() {
		if (left > 0 && --until <= 0) {
			crack(level);
			level *= fade;
			until += period;
			left--;
		}
		open.advance();
		shut.advance();
		for (int o = 0; o < OUTLETS; o++) {
			blowDrive[o] = Denormals.flush(blowDrive[o] * BLOW_FALL);
			blow[o] = Denormals.flush(blow[o] + BLOW_RISE * (blowDrive[o] - blow[o]));
		}
	}

	/** What this sample puts into {@code outlet}'s pipe. */
	float into(int outlet) {
		return blow[outlet] * BLOW;
	}

	/** What this sample leaves open outlets straight, past their pipes. */
	float open() {
		return open.out;
	}

	/** And through mufflers. */
	float shut() {
		return shut.out;
	}

	boolean sounding() {
		if (left > 0 || open.sounding || shut.sounding)
			return true;
		for (int o = 0; o < OUTLETS; o++)
			if (blow[o] > SILENT || blowDrive[o] > SILENT)
				return true;
		return false;
	}

	void clear() {
		open.clear();
		shut.clear();
		java.util.Arrays.fill(blowDrive, 0);
		java.util.Arrays.fill(blow, 0);
		left = 0;
		until = period = level = 0;
	}
}
