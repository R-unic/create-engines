package com.createengines.content;

/**
 * Keeps a note's cycle in step with the engine's crank. The synthesizer keeps its own clock, which would otherwise wander
 * against the real one (a speed it follows a tenth of a second late, the stream's own delay, a start at any angle), so
 * firings were heard off from the flames and puffs that follow the cam. The game thread says where the cam is or was, and
 * the audio thread closes the gap smoothly, jumping only on the first call or a large error. Pure Java, tested through the
 * synthesizer.
 */
final class NoteCrankLock {

	private static final double CYCLE = 720;
	/** The degrees after which the engine's firings come round again: a whole cycle, or one turn for a two-stroke. */
	private volatile double repeats = CYCLE;
	/** Per-sample share of a phase error closed: about a fifth of a second, so the correction is a glide and never a click. */
	private static final double FOLLOW = 1 / (0.2 * EngineNoteSynth.SAMPLE_RATE);
	/** The most the cycle may be sped up or slowed by catching up, as a share of its own speed; it never runs backwards. */
	private static final double SLEW = 0.35;
	/** An error this large is a different place in the cycle, not drift, and the cycle jumps there. */
	private static final double SNAP = 180;
	/** The share of the way to what a sighting says, so one read late or between frames moves the cycle only part way. */
	private static final double TRUST = 0.5;

	/** Where the cam was, and when: what the game thread saw, aimed ahead by the audio thread when it takes it up. */
	private record Sighting(double degrees, long atNanos) {
	}

	private volatile double wanted = Double.NaN;
	private volatile Sighting sighting;
	private boolean locked;
	private double correction;
	private final EngineNoteClock clock = new EngineNoteClock();
	private long rendered;
	/** Sightings in a row that put the cycle somewhere else altogether. */
	private int astray;
	/** The pitch the sound engine plays the voice at, and how far its sound is behind, in seconds ({@link NoteDoppler}). */
	private volatile float dopplerPitch = 1;
	private volatile double dopplerLag;
	/** The first sample of the block being rendered, when it is heard, and the pitch it is played at. */
	private long blockSample;
	private long blockHeard;
	private float blockPitch = 1;
	/** The sighting taken up with this block, if there was one. */
	private Sighting seen;

	/** Whether every firing comes round each turn, so that a place in one turn is as good as its place a turn on. */
	void repeats(boolean eachTurn) {
		repeats = eachTurn ? CYCLE / 2 : CYCLE;
	}

	/** Where the cycle should be now; from the game thread. */
	void lockTo(double cycleDegrees) {
		if (Double.isFinite(cycleDegrees))
			wanted = wrapped(cycleDegrees);
	}

	/** Where the cam was at {@code atNanos}; from the game thread. */
	void sight(double cycleDegrees, long atNanos) {
		if (Double.isFinite(cycleDegrees))
			sighting = new Sighting(cycleDegrees, atNanos);
	}

	void joinRunningStream() {
		clock.joinRunningStream();
	}

	/** The pitch the voice now plays at, and the lag that goes with it; from the game thread. */
	void setDoppler(float pitch, double lagSeconds) {
		if (Float.isFinite(pitch) && pitch > 0 && Double.isFinite(lagSeconds)) {
			dopplerPitch = pitch;
			dopplerLag = lagSeconds;
		}
	}

	/** One more sample has been rendered. */
	void rendered() {
		rendered++;
	}

	boolean locked() {
		return locked;
	}

	/** The cycle is now where it was aimed. */
	void jumped() {
		astray = 0;
		locked = true;
		correction = 0;
	}

	/** Free again: the next aim or sighting is taken as it is. */
	void unlock() {
		locked = false;
		correction = 0;
	}

	/** Takes up the game thread's aim: where to jump to from {@code phase}, or NaN if there is no need. */
	double takeAim(double phase) {
		double target = wanted;
		if (Double.isNaN(target))
			return Double.NaN;
		wanted = Double.NaN;
		double error = error(target, phase);
		if (!locked || Math.abs(error) > SNAP)
			return target;
		correction = error;
		return Double.NaN;
	}

	/**
	 * Starts a block of samples rendered at {@code nowNanos}.
	 *
	 * @return whether there is a sighting waiting to be followed
	 */
	boolean startBlock(long nowNanos) {
		float pitch = dopplerPitch;
		long heard = clock.heardAt(rendered, nowNanos, pitch);
		blockSample = rendered;
		blockHeard = heard;
		blockPitch = pitch;
		seen = sighting;
		return seen != null;
	}

	/**
	 * Follows the sighting {@link #startBlock} found, for a cycle at {@code phase} turning at {@code rpm}: where to jump
	 * to, or NaN to glide there.
	 */
	double follow(float rpm, double phase) {
		sighting = null;
		double lag = dopplerLag;
		double target = lag == 0 ? seen.degrees + rpm * 6.0 * (blockHeard - seen.atNanos) * 1e-9
			: seen.degrees + rpm * 6.0 * ((blockHeard - seen.atNanos) * 1e-9 - lag);
		target = wrapped(target);
		double error = error(target, phase);
		if (!locked)
			return target;
		if (Math.abs(error) <= SNAP) {
			astray = 0;
			correction = error * TRUST;
			return Double.NaN;
		}
		// One wild reading is a hitch; two are a different place in the cycle
		return ++astray >= 2 ? target : Double.NaN;
	}

	/** How far to move the cycle beside its own {@code advance} this sample, in degrees. */
	double trim(double advance) {
		// Clamped by hand: Math.clamp goes the long way round when both bounds are zero, as they are while nothing turns
		double trim = Math.min(SLEW * advance, Math.max(correction * FOLLOW, -SLEW * advance));
		correction -= trim;
		return trim;
	}

	/** When the sample last rendered is heard, in nanoseconds. */
	long heardAt() {
		return blockHeard + (long) ((rendered - blockSample) * 1e9 / EngineNoteSynth.SAMPLE_RATE / blockPitch);
	}

	private static double wrapped(double degrees) {
		return (degrees % CYCLE + CYCLE) % CYCLE;
	}

	/** From {@code phase} to {@code target}, the short way round. */
	private double error(double target, double phase) {
		double round = repeats;
		return ((target - phase) % round + round * 1.5) % round - round / 2;
	}
}
