package com.createengines.content;

/**
 * What sets an engine ticking over apart from the same engine on the throttle, beside its level ({@link NoteThrottle}). An
 * idle is low and thumpy: a nearly shut throttle lets little into each cylinder, so a firing is a soft push of low pressure
 * with hardly any edge, and no two are alike. Under throttle the note growls: its middle is torn by its own strength into
 * overtones, mostly from half a kilohertz to three, and the deepest bass gives way to them. The overtones are the firings' own, in step with
 * them, and not noise laid on top, which was heard as broken (see {@link NoteDense}).
 * <p>
 * Each cylinder has its own share of both, the same every cycle, so the growl has the cycle's own beat in it, and
 * both stray slowly, so neither an idle nor a pull is one held sound. A muffler takes the growl and leaves the thump. Pure
 * Java; the sound thread alone uses it.
 */
final class NoteGrowl {

	private static final int RATE = EngineNoteSynth.SAMPLE_RATE;

	/** The work up to which an engine idles, and from which none of its idle is left. */
	static final float IDLES_TO = 0.12f;
	static final float WORKS_FROM = 0.5f;
	/** The work from which it growls, over a middling one, where the kinds of engine are told apart, and at which it growls with all it has. */
	static final float GROWLS_FROM = 0.45f;
	static final float GROWLS_WHOLLY = 0.9f;

	/**
	 * The thump an idle has more of is a broad rise about here, where a speaker still plays it: under it more bass only made an
	 * idle louder, and a narrower one rang on into the gaps between slow firings and hollowed them out
	 * ({@code NoteContinuityTest}). Over the edge is what an idle has less of; a diesel keeps all of its own, as it knocks at idle.
	 */
	private static final float THUMP_TURN = (float) Math.tan(Math.PI * 105 / RATE);
	private static final float THUMP_WIDTH = 1 / 0.7f;
	private static final float THUMP_IN = 1 / (1 + THUMP_TURN * (THUMP_TURN + THUMP_WIDTH));
	private static final float EDGE = pole(420);
	private static final float MORE_THUMP = 1f;
	private static final float LESS_EDGE = 0.4f;

	/** The part of the note that is torn lies over the first and under the second; what comes of it is heard over the third. */
	private static final float TORN_FROM = pole(130);
	private static final float TORN_TO = pole(500);
	private static final float HEARD_FROM = pole(520);
	/** How hard it is driven, how far off centre (which gives the even overtones, the brass of it) and how much is heard. */
	private static final float DRIVE = 2.6f;
	private static final float OFF_CENTRE = -0.45f;
	private static final float CENTRED = NoteMath.tanh(OFF_CENTRE);
	private static final float HEARD = 0.24f;
	/** How long the heights the drive and the growl are measured against are remembered, in seconds, and the least of them. */
	private static final float FORGET = (float) Math.exp(-1 / (0.15 * RATE));
	private static final float LEAST = 1e-4f;
	/** The top of the torn note, so it is a snarl and not a fizz. */
	private static final float TOP = pole(3200);
	/** The deepest bass under a growl, and the share of it that gives way. */
	private static final float DEEP = pole(75);
	private static final float LESS_DEEP = 0.3f;
	/** How much of a wave's crest goes into its overtones, as a steepening wave's does, instead of their standing on top of it. */
	private static final float EATEN = 0.4f;
	/** How much of the growl a diesel has, whose own voice is its knock. */
	private static final float DIESEL_GROWL = 0.65f;
	/**
	 * The whole is held about as loud as it came, over about this many seconds, so neither end changes how loud an idle is beside a
	 * pull; and the furthest it is turned for it. Both are learnt whichever is heard: a stab that had to wait for its level
	 * lost its bark ({@link NoteTipIn}).
	 */
	private static final float LEVELLED = (float) (1 - Math.exp(-EngineNoteSynth.SLOW_EVERY / (1.5 * RATE)));
	private static final float QUIETEST = 0.4f;
	private static final float LOUDEST = 1.6f;
	/**
	 * What a burning note is turned down to at any load, so the growl's crests have room: held at a knee instead, every firing
	 * of a single came to the same height.
	 */
	private static final float ROOM = 0.9f;
	/** Where the note begins to be held, and how much higher it can get: well under where the note's own limit bends. */
	private static final float KNEE = 0.8f;
	private static final float OVER_KNEE = 0.13f;

	/**
	 * How far a cylinder's own share is from the rest, how much more a firing that hits harder has than one that does not (a
	 * stronger wave steepens more, which also carries a rough engine's stumbles and an uneven bank's lope), and the slow drift.
	 */
	private static final float OWN = 0.3f;
	private static final float HARDER = 1.1f;
	private static final float USUAL = 0.95f;
	private static final float DRIFT = 0.18f;
	/** How many times further an idle's thump strays than a growl: a pull is steadier. */
	private static final float IDLE_STRAYS = 0.8f;
	/** The furthest one firing's share strays: past it, a rough idle seemed to miss one. */
	private static final float FURTHEST = 0.45f;
	/** How long the drift takes to forget where it was, in seconds. */
	private static final double DRIFT_SECONDS = 0.6;
	private static final float DRIFT_KEEPS =
		(float) Math.exp(-EngineNoteSynth.SLOW_EVERY / (DRIFT_SECONDS * RATE));
	private static final float DRIFT_STEP = (float) Math.sqrt(3 * (1 - DRIFT_KEEPS * DRIFT_KEEPS));
	/** A firing's share is taken up over a few thousandths of a second: within the firing, and too slowly to click. */
	private static final float TAKE_UP = pole(45);

	private float idle;
	private float growl;
	private float wanted = 1;
	private float share = 1;
	private float drift;
	/** How high the note and the part of it that is torn have lately been, and what the second is driven by for it. */
	private float height;
	private float tornHeight;
	private float drive;
	/** The squares of what came and of what a whole idle and a whole growl of it leave, since they were last taken up. */
	private int heard;
	private float cameNow;
	private float idledNow;
	private float growledNow;
	/** How strong the note came, how strong a whole idle and a whole growl of it leave, and what each is turned by. */
	private float came;
	private float idled;
	private float growled;
	private float idleLevel = 1;
	private float growlLevel = 1;
	private float level = 1;
	private float softened = LESS_EDGE;
	private float thumpOne;
	private float thumpTwo;
	private float edge;
	private float low;
	private float torn;
	private float under;
	private float top;
	private float deep;
	private int random;

	NoteGrowl(int seed) {
		random = seed * 0x9E3779B1 | 1;
	}

	private static float pole(double hz) {
		return (float) (1 - Math.exp(-2 * Math.PI * hz / RATE));
	}

	private static float eased(float from, float to, float at) {
		float along = Math.clamp((at - from) / (to - from), 0f, 1f);
		return along * along * (3 - 2 * along);
	}

	/** How much of an idle there is in an engine working this hard, 1 to 0. */
	static float idling(float load) {
		return 1 - eased(IDLES_TO, WORKS_FROM, load);
	}

	/** How much of its growl it has, 0 to 1. */
	static float growling(float load) {
		return eased(GROWLS_FROM, GROWLS_WHOLLY, load);
	}

	/**
	 * Takes up how the engine is working; every {@link EngineNoteSynth#SLOW_EVERY} samples.
	 *
	 * @param load    how hard it works, 0 to 1.3
	 * @param burning how much of the note is burning, 0 to 1: an engine that is only turned over neither idles nor growls
	 * @param clear   how much of its sharp end gets out, 0 (muffled, clad or far off) to 1
	 * @param knocks  whether it lights by compression, and so has an edge at idle to keep
	 * @param dense   how far its firings have run together, 0 to 1 ({@link NoteDense}, which has a growl of its own)
	 */
	void follow(float load, float burning, float clear, boolean knocks, float dense) {
		float lit = eased(NoteThrottle.COASTING, NoteThrottle.WORKING, burning);
		// However light its load, an engine whose firings have run together is not ticking over
		float apart = (1 - dense) * (1 - dense);
		idle = idling(load) * lit * apart;
		growl = growling(load) * lit * clear * (knocks ? DIESEL_GROWL : 1) * apart;
		drift = DRIFT_KEEPS * drift + DRIFT_STEP * noise();
		settle();
		drive = DRIVE / Math.max(LEAST, tornHeight);
		softened = knocks ? 0 : LESS_EDGE;
		idleLevel = level(idled);
		growlLevel = level(growled);
		level = (1 + idle * (idleLevel - 1) + growl * (growlLevel - 1)) * (1 - (1 - ROOM) * lit);
	}

	/** What need not be done every sample: takes up how loud it was, and keeps the filters out of the subnormal numbers. */
	private void settle() {
		if (heard > 0) {
			came += LEVELLED * (cameNow / heard - came);
			idled += LEVELLED * (idledNow / heard - idled);
			growled += LEVELLED * (growledNow / heard - growled);
		}
		heard = 0;
		cameNow = idledNow = growledNow = 0;
		came = Denormals.flush(came);
		idled = Denormals.flush(idled);
		growled = Denormals.flush(growled);
		thumpOne = Denormals.flush(thumpOne);
		thumpTwo = Denormals.flush(thumpTwo);
		edge = Denormals.flush(edge);
		low = Denormals.flush(low);
		torn = Denormals.flush(torn);
		under = Denormals.flush(under);
		top = Denormals.flush(top);
		deep = Denormals.flush(deep);
		height = Denormals.flush(height);
		tornHeight = Denormals.flush(tornHeight);
	}

	private float level(float left) {
		return left > LEAST * LEAST ? Math.clamp((float) Math.sqrt(came / left), QUIETEST, LOUDEST) : 1;
	}

	/** The firing at {@code index} of the cycle has lit, this hard: about 1 for a usual one. */
	void fired(int index, float strength) {
		int hash = (index + 29) * 0x9E3779B1;
		hash ^= hash >>> 15;
		float own = (hash & 0xFFFF) / 32767.5f - 1;
		wanted = 1 + Math.clamp(OWN * own + HARDER * (strength - USUAL) + DRIFT * drift, -FURTHEST, FURTHEST);
	}

	/** One sample of the note, about as loud as it came. */
	float next(float in) {
		// A dense, coasting or cranking engine has neither. Both fade in from nothing, so the filters may start where they stopped
		if (idle == 0 && growl == 0)
			return held(in * level);
		share += TAKE_UP * (wanted - share);
		// Both followed while either is heard, so an idle that becomes a pull has its growl's level learnt
		float swing = THUMP_IN * (thumpOne + THUMP_TURN * (in - thumpTwo));
		float carried = THUMP_TURN * swing;
		thumpOne = 2 * swing - thumpOne;
		thumpTwo += 2 * carried;
		edge += EDGE * (in - edge);
		low += TORN_FROM * (in - low);
		torn += TORN_TO * (in - low - torn);
		deep += DEEP * (in - deep);
		height = higher(Math.abs(in), height * FORGET);
		tornHeight = higher(Math.abs(torn), tornHeight * FORGET);
		float idling = MORE_THUMP * (1 + IDLE_STRAYS * (share - 1)) * THUMP_WIDTH * swing - softened * (in - edge);
		float driven = drive * torn;
		float shaped = NoteMath.tanh(driven + OFF_CENTRE) - CENTRED;
		// The same both ways, or the whole would be pushed off centre by the load, and a stab would thud
		float crest = driven * driven / (1 + driven * driven);
		under += HEARD_FROM * (shaped - under);
		top += TOP * (shaped - under - top);
		float growling = HEARD * share * height * top - LESS_DEEP * deep - EATEN * crest * in;
		heard++;
		cameNow += in * in;
		idledNow += (in + idling) * (in + idling);
		growledNow += (in + growling) * (in + growling);
		return held((in + idle * idling + growl * growling) * level);
	}

	/** The higher of two that are numbers: {@link Math#max} pays for telling when one is not. */
	private static float higher(float one, float other) {
		return one > other ? one : other;
	}

	private static float held(float sample) {
		float size = Math.abs(sample);
		if (size <= KNEE)
			return sample;
		return Math.copySign(KNEE + OVER_KNEE * NoteMath.tanh((size - KNEE) / OVER_KNEE), sample);
	}

	private float noise() {
		random ^= random << 13;
		random ^= random >>> 17;
		random ^= random << 5;
		return random / (float) Integer.MAX_VALUE;
	}

	void clear() {
		idle = growl = drift = 0;
		wanted = share = 1;
		height = tornHeight = drive = came = idled = growled = cameNow = idledNow = growledNow = 0;
		heard = 0;
		level = idleLevel = growlLevel = 1;
		thumpOne = thumpTwo = edge = low = torn = under = top = deep = 0;
	}
}
