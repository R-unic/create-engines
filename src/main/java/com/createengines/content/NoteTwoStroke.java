package com.createengines.content;

/**
 * What tells a two-stroke's exhaust from a four-stroke's beyond firing twice as often: a ring each firing sets going in
 * its pipe. A crankcase engine lit by compression has a slow hollow pop, one with a spark plug the thin ring of a dirt
 * bike's expansion chamber, and a blown engine a howl that its firings run together into. Silent for any other engine.
 * Pure Java, tested through the synthesizer; it draws its own chance, so no other engine's note moves.
 */
final class NoteTwoStroke {

	/** Which ring an engine has. */
	enum Kind {
		NONE(0, 0, 0, 0, 0, 0),
		/** A hot-bulb engine's pop: low, soft and short of bright. */
		POP(165, 0.055f, 2.35f, 0.022f, 0.45f, 0.11f),
		/** An expansion chamber, high and quickly gone. */
		RING(920, 0.016f, 1.47f, 0.009f, 0.5f, 0.11f),
		/** The blower engine's howl, long enough to run from one firing into the next. */
		HOWL(340, 0.06f, 2, 0.04f, 0.55f, 0.075f);

		/** The first ring, hertz, and the seconds it takes to fall to a third. */
		final float pitch, dies;
		/** The second ring, as a multiple of the first, how long it lasts and how loud it is beside it. */
		final float over, overDies, overLevel;
		/** How loud one firing alone rings, against full scale. */
		final float level;

		Kind(float pitch, float dies, float over, float overDies, float overLevel, float level) {
			this.pitch = pitch;
			this.dies = dies;
			this.over = over;
			this.overDies = overDies;
			this.overLevel = overLevel;
			this.level = level;
		}
	}

	/** A damped oscillator: struck, it rings from silence, so a strike never clicks. */
	private static final class Ring {
		private float across, up, turnCos = 1, turnSin, keep;

		void tune(float hertz, float dies) {
			double turn = 2 * Math.PI * hertz / EngineNoteSynth.SAMPLE_RATE;
			turnCos = (float) Math.cos(turn);
			turnSin = (float) Math.sin(turn);
			keep = (float) Math.exp(-1 / (dies * EngineNoteSynth.SAMPLE_RATE));
		}

		void strike(float strength) {
			across += strength;
		}

		float next() {
			float wasAcross = across;
			across = keep * (across * turnCos - up * turnSin);
			up = keep * (wasAcross * turnSin + up * turnCos);
			// Below hearing, to nothing: a long tail of denormals would cost more than the note
			if (Math.abs(across) + Math.abs(up) < 1e-6f)
				across = up = 0;
			return up;
		}

		void clear() {
			across = up = 0;
		}
	}

	private final Ring first = new Ring();
	private final Ring second = new Ring();
	private Kind kind = Kind.NONE;
	/** What one firing strikes, once those still ringing are allowed for. */
	private float share;
	private float load;
	private int random = 0x2F6E2B1D;
	private boolean missed;

	static Kind kind(TwoStrokeVoice voice, boolean compression) {
		return switch (voice) {
			case NONE -> Kind.NONE;
			case CRANKCASE -> compression ? Kind.POP : Kind.RING;
			case BLOWN -> Kind.HOWL;
		};
	}

	/**
	 * Keeps the rings tuned: {@code size} of the cylinders 0 to 1, {@code rev} the engine's speed against its fastest and
	 * {@code firingsASecond} how often it is struck.
	 */
	void follow(TwoStrokeVoice voice, boolean compression, float size, float rev, float firingsASecond, float working) {
		kind = kind(voice, compression);
		load = working;
		if (kind == Kind.NONE)
			return;
		float speed = Math.clamp(rev, 0, 1);
		float pitch = kind.pitch * switch (kind) {
			// A bigger barrel pops lower
			case POP -> 1.2f - 0.4f * size;
			// The chamber's note climbs as the gas in it warms with the revs
			case RING -> 0.9f + 0.3f * speed;
			default -> 0.85f + 0.4f * speed;
		};
		first.tune(pitch, kind.dies);
		second.tune(pitch * kind.over, kind.overDies);
		share = kind.level / (float) Math.sqrt(1 + 2 * firingsASecond * kind.dies);
	}

	/** How much of a diesel's knock is left: a hot-bulb engine's charge burns slowly and softly. */
	float knockShare() {
		return kind == Kind.POP ? 0.35f : 1;
	}

	/** A firing this strong, out of an outlet muffled this much. */
	void fired(float strength, float muffle) {
		if (kind == Kind.NONE)
			return;
		float chance = chance();
		float struck = strength * share * (0.8f + 0.4f * chance) * (1 - (kind == Kind.POP ? 0.5f : 0.85f) * muffle);
		// A dirt bike off load "four-strokes": it misses now and then, and the next charge goes off the harder for it
		if (kind == Kind.RING && load < 0.35f) {
			if (missed)
				struck *= 1.5f;
			missed = !missed && chance < 0.3f;
			if (missed)
				struck *= 0.2f;
		}
		first.strike(struck);
		second.strike(struck * kind.overLevel);
	}

	/** One sample of the ringing, to lay over the note. */
	float next() {
		return first.next() + second.next();
	}

	void clear() {
		first.clear();
		second.clear();
		missed = false;
	}

	private float chance() {
		random ^= random << 13;
		random ^= random >>> 17;
		random ^= random << 5;
		return (random >>> 8) / (float) (1 << 24);
	}
}
