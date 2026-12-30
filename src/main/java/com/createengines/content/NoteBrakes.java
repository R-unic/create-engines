package com.createengines.content;

/**
 * What the brakes add to an engine note.
 * <p>
 * A compression brake lets each cylinder's squeezed charge out at the top of its stroke, which barks: {@link NoteJake}.
 * <p>
 * An exhaust brake shuts a butterfly in the pipe: every pulse of gas swells a pressure behind it, which squeals out past
 * the blade as a rush and a thin whistle through the gap, and each pulse lands dull and heavy against it. The blade clanks
 * shut, and opening it lets the held pressure go in one falling breath. How muffled and choked the note itself is, is
 * {@link NoteListening}'s part.
 * <p>
 * The rushes are shaped noise with a noise of their own, so an engine with no brake on sounds to the
 * sample as it did. Nothing is worked out while no brake sounds. Pure Java; the sound thread alone uses it.
 */
final class NoteBrakes {

	private static final int RATE = EngineNoteSynth.SAMPLE_RATE;
	private static final int OUTLETS = EngineNoteSynth.MOST_OUTLETS;

	/** The exhaust brake: how loud the rush past the blade is, and the thud of each pulse against it. */
	private static final float HISS = 10.5f;
	private static final float WHUFF = 5.5f;
	/** The whistle of the gas squeezing past the blade: how loud, its pitch half shut and how far up shut takes it. */
	private static final float WHISTLE = 0.23f;
	private static final double WHISTLE_HZ = 950;
	private static final double WHISTLE_UP = 750;
	private static final double WHISTLE_RINGS = 0.004;
	/** How fast the whistle follows the held pressure: slower than the pulses, so it sings rather than flutters. */
	private static final float WHISTLE_FOLLOW = pole(2.5);
	/** Each pulse against the shut blade booming in the pipe behind it. */
	private static final float BOOM = 1.9f;
	private static final double BOOM_HZ = 74;
	private static final double BOOM_RINGS = 0.022;
	/** The blade's own metal as it stops against its seat. */
	private static final float CLANK = 5.5f;
	private static final double CLANK_LOW_HZ = 610;
	private static final double CLANK_HIGH_HZ = 1460;
	private static final double CLANK_RINGS = 0.022;
	/** Seconds in which the pressure held behind the blade falls to about a third, and how fast a pulse swells it. */
	private static final float HELD_FALL = fall(0.17);
	private static final float HELD_RISE = pole(14);
	private static final float PULSE_SHARE = 0.65f;
	/** Where the rush past the blade sits: it rises the further the blade is shut and the narrower the gap. */
	private static final double HISS_FLOOR = 450;
	private static final double HISS_TOP = 1400;
	private static final double HISS_SHUT = 1500;
	/** The blade clapping shut. */
	private static final float CLAP = 40f;
	private static final float CLAP_BLOW = 2.8f;
	private static final float CLAP_FALL = fall(0.012);
	/** The held pressure let go: a breath that opens in a hundredth of a second, falls and darkens. */
	private static final float LET = 48f;
	private static final float LET_BLOW = 1.8f;
	private static final float LET_RISE = pole(45);
	private static final float LET_FALL = fall(0.13);
	/** A blade worked again sooner than this makes no second clap. */
	private static final int BETWEEN_CLAPS = RATE / 6;

	private static final float WHUFF_RISE = pole(120);
	private static final float WHUFF_FALL = fall(0.02);
	/** How the blow of the pressure let go opens and dies. */
	private static final float BLOW_RISE = pole(900);
	private static final float BLOW_FALL = fall(0.0033);
	private static final float GLIDE = (float) (1 - Math.exp(-EngineNoteSynth.SLOW_EVERY / (0.03 * RATE)));
	private static final float SILENT = 0.0004f;

	private static float pole(double hz) {
		return (float) (1 - Math.exp(-2 * Math.PI * hz / RATE));
	}

	private static float fall(double seconds) {
		return (float) Math.exp(-1 / (seconds * RATE));
	}

	/** Noise between two edges: three poles off the top, so little is left up where it would fizz, and one off the bottom. */
	private static final class Band {
		private float top = pole(HISS_TOP);
		private float floor = pole(HISS_FLOOR);
		private float one;
		private float two;
		private float three;
		private float under;

		void place(double from, double to) {
			floor = pole(from);
			top = pole(to);
		}

		float next(float noise) {
			one = Denormals.flush(one + top * (noise - one));
			two = Denormals.flush(two + top * (one - two));
			three = Denormals.flush(three + top * (two - three));
			under = Denormals.flush(under + floor * (three - under));
			return three - under;
		}

		void clear() {
			one = two = three = under = 0;
		}
	}

	private final NoteJake jake = new NoteJake();

	/** How far shut each outlet's blade is asked to be, and is. */
	private final float[] asked = new float[OUTLETS];
	private final float[] shut = new float[OUTLETS];
	private final float[] muffled = new float[OUTLETS];
	/** The blow into each pipe of the held pressure let go. */
	private final float[] blowDrive = new float[OUTLETS];
	private final float[] blow = new float[OUTLETS];
	private final NoteRing whistleOpen = new NoteRing();
	private final NoteRing whistleShut = new NoteRing();
	private float steadyOpen;
	private float steadyShut;
	private final NoteRing boomOpen = new NoteRing();
	private final NoteRing boomShut = new NoteRing();
	private float boomKickOpen;
	private float boomKickShut;
	private final NoteRing clankLow = new NoteRing();
	private final NoteRing clankHigh = new NoteRing();
	private float clankKick;
	private float clankMuffle;
	/** The pressure held behind each blade as the pulses leave it, and as it is heard. */
	private final float[] held = new float[OUTLETS];
	private final float[] swell = new float[OUTLETS];
	private final float[] whuffDrive = new float[OUTLETS];
	private final float[] whuff = new float[OUTLETS];
	private final Band hiss = new Band();
	private final Band clapBand = new Band();
	private final Band letBand = new Band();
	private float clapOpen;
	private float clapShut;
	private float letOpenDrive;
	private float letOpen;
	private float letShutDrive;
	private float letShut;
	private int sinceClap = BETWEEN_CLAPS;
	/** Whether the valves have been seen on a turning engine: how they stood then is no change to be heard. */
	private boolean seen;
	private float placedFor = -1;

	private final float[] into = new float[OUTLETS];
	private float open;
	private float closed;
	private int random = 0x1F83D9AB;
	/** Samples a brake's sound still has to run at the least, so an idle one costs one test a sample. */
	private int running;
	private static final int AT_LEAST = RATE / 20;
	/** The outlets the engine has: the rest are never worked out. */
	private int count = 1;
	private int sinceDarkened;

	NoteBrakes() {
		clapBand.place(260, 1700);
		letBand.place(240, 1500);
		whistleOpen.tune(WHISTLE_HZ, WHISTLE_RINGS);
		whistleShut.tune(WHISTLE_HZ, WHISTLE_RINGS);
		boomOpen.tune(BOOM_HZ, BOOM_RINGS);
		boomShut.tune(BOOM_HZ, BOOM_RINGS);
		clankLow.tune(CLANK_LOW_HZ, CLANK_RINGS);
		clankHigh.tune(CLANK_HIGH_HZ, CLANK_RINGS * 0.6);
	}

	/** A compression release out of {@code outlet}: see {@link NoteJake#release}. */
	void release(int outlet, float strength, float size, float muffle, float apart) {
		if (!(strength > 0))
			return;
		jake.release(outlet, strength, size, muffle, apart);
		running = AT_LEAST;
	}

	/** A pulse of gas out of {@code outlet}, which only a shut blade makes anything of. */
	void pushed(int outlet, float strength) {
		float blade = shut[outlet];
		if (blade <= 0 || !(strength > 0))
			return;
		held[outlet] += (1 - held[outlet]) * Math.min(1f, strength * PULSE_SHARE);
		whuffDrive[outlet] += strength * blade;
		boomKickOpen += strength * blade * (1 - muffled[outlet]);
		boomKickShut += strength * blade * muffled[outlet];
		running = AT_LEAST;
	}

	/**
	 * Takes up how far shut each outlet's blade is, once every {@link EngineNoteSynth#SLOW_EVERY} samples.
	 *
	 * @param blades  for each outlet, how far shut, 0 to 1; outlets it does not reach are open
	 * @param muffles how muffled each outlet is as built
	 * @param turning whether the engine is turning: a blade worked on a still one is not heard
	 */
	void follow(float[] blades, float[] muffles, int outlets, boolean turning) {
		sinceClap = Math.min(BETWEEN_CLAPS, sinceClap + EngineNoteSynth.SLOW_EVERY);
		count = outlets;
		if (!turning)
			return;
		float most = 0;
		for (int o = 0; o < OUTLETS; o++) {
			float wanted = o < outlets && o < blades.length ? blades[o] : 0;
			muffled[o] = muffles[o];
			if (seen && wanted > 0 && asked[o] == 0)
				clap(o, wanted);
			else if (seen && wanted == 0 && asked[o] > 0)
				let(o, asked[o]);
			// A brake already on when the engine is first heard is simply on
			if (!seen)
				shut[o] = wanted;
			asked[o] = wanted;
			shut[o] = Denormals.flush(shut[o] + (wanted - shut[o]) * GLIDE);
			if (wanted == 0 && shut[o] < 0.002f)
				shut[o] = 0;
			most = Math.max(most, shut[o]);
		}
		seen = true;
		if (Math.abs(most - placedFor) > 0.01f) {
			placedFor = most;
			hiss.place(HISS_FLOOR, HISS_TOP + HISS_SHUT * most);
			whistleOpen.tune(WHISTLE_HZ + WHISTLE_UP * most, WHISTLE_RINGS);
			whistleShut.tune(WHISTLE_HZ + WHISTLE_UP * most, WHISTLE_RINGS);
		}
	}

	private void clap(int outlet, float blade) {
		if (sinceClap < BETWEEN_CLAPS)
			return;
		sinceClap = 0;
		clapOpen += blade * (1 - muffled[outlet]);
		clapShut += blade * muffled[outlet];
		clankKick += blade;
		clankMuffle = muffled[outlet];
		whuffDrive[outlet] += CLAP_BLOW * blade / WHUFF;
		running = AT_LEAST;
	}

	/** The pressure behind an opening blade goes: as hard as it was shut, and more where it had built up. */
	private void let(int outlet, float blade) {
		float gone = blade * (0.4f + 0.6f * held[outlet]);
		letOpenDrive += gone * (1 - muffled[outlet]);
		letShutDrive += gone * muffled[outlet];
		blowDrive[outlet] += gone * LET_BLOW;
		held[outlet] = 0;
		running = AT_LEAST;
	}

	/** Whether no brake is making a sound. */
	boolean idle() {
		return running == 0;
	}

	/** Moves on a sample; then {@link #into}, {@link #open} and {@link #shut} say what it is. Only while not idle. */
	void advance() {
		float loudest = 0;
		float openHeld = 0;
		float shutHeld = 0;
		jake.advance();
		for (int o = 0; o < count; o++) {
			blowDrive[o] = Denormals.flush(blowDrive[o] * BLOW_FALL);
			blow[o] = Denormals.flush(blow[o] + BLOW_RISE * (blowDrive[o] - blow[o]));
			whuffDrive[o] = Denormals.flush(whuffDrive[o] * WHUFF_FALL);
			whuff[o] = Denormals.flush(whuff[o] + WHUFF_RISE * (whuffDrive[o] - whuff[o]));
			held[o] = Denormals.flush(held[o] * HELD_FALL);
			swell[o] = Denormals.flush(swell[o] + HELD_RISE * (held[o] - swell[o]));
			into[o] = blow[o] + whuff[o] * WHUFF + jake.into(o);
			float rushing = swell[o] * shut[o];
			openHeld += rushing * (1 - muffled[o]);
			shutHeld += rushing * muffled[o];
			loudest = Math.max(loudest, Math.max(blow[o], Math.max(whuff[o], rushing)));
		}
		open = jake.open();
		closed = jake.shut();
		open += boomOpen.next(boomKickOpen) * BOOM;
		closed += boomShut.next(boomKickShut) * BOOM;
		float clank = (clankLow.next(clankKick) + 0.7f * clankHigh.next(clankKick)) * CLANK;
		open += clank * (1 - clankMuffle);
		closed += clank * clankMuffle;
		boomKickOpen = boomKickShut = clankKick = 0;
		steadyOpen = Denormals.flush(steadyOpen + WHISTLE_FOLLOW * (openHeld - steadyOpen));
		steadyShut = Denormals.flush(steadyShut + WHISTLE_FOLLOW * (shutHeld - steadyShut));
		if (steadyOpen > SILENT || steadyShut > SILENT) {
			float air = white();
			open += whistleOpen.next(air * steadyOpen) * WHISTLE;
			closed += whistleShut.next(air * steadyShut) * WHISTLE;
			loudest = Math.max(loudest, Math.max(steadyOpen, steadyShut));
		}
		if (openHeld > SILENT || shutHeld > SILENT) {
			float rush = hiss.next(white()) * HISS;
			open += rush * openHeld;
			closed += rush * shutHeld;
		}
		if (clapOpen > SILENT || clapShut > SILENT) {
			float slap = clapBand.next(white()) * CLAP;
			open += slap * clapOpen;
			closed += slap * clapShut;
			clapOpen *= CLAP_FALL;
			clapShut *= CLAP_FALL;
			loudest = Math.max(loudest, Math.max(clapOpen, clapShut));
		} else
			clapOpen = clapShut = 0;
		letOpenDrive = Denormals.flush(letOpenDrive * LET_FALL);
		letOpen = Denormals.flush(letOpen + LET_RISE * (letOpenDrive - letOpen));
		letShutDrive = Denormals.flush(letShutDrive * LET_FALL);
		letShut = Denormals.flush(letShut + LET_RISE * (letShutDrive - letShut));
		if (letOpen > SILENT || letShut > SILENT) {
			// It darkens as it goes, moved no oftener than the note's own tuning is
			float left = Math.max(letOpen, letShut);
			if (--sinceDarkened <= 0) {
				sinceDarkened = EngineNoteSynth.SLOW_EVERY;
				letBand.place(240, 500 + 2400 * Math.min(1f, left));
			}
			float breath = letBand.next(white()) * LET;
			open += breath * letOpen;
			closed += breath * letShut;
			loudest = Math.max(loudest, left);
		}
		if (loudest > SILENT || jake.sounding() || boomOpen.ringing() || boomShut.ringing() || clankLow.ringing()
			|| clankHigh.ringing())
			running = AT_LEAST;
		else if (--running == 0)
			quiet();
	}

	/** What this sample puts into {@code outlet}'s pipe. */
	float into(int outlet) {
		return into[outlet];
	}

	/** What this sample leaves open outlets straight, past their pipes. */
	float open() {
		return open;
	}

	/** And through mufflers. */
	float shut() {
		return closed;
	}

	/** Rung out: what is left is too small to hear, and is dropped so the next starts from rest. */
	private void quiet() {
		java.util.Arrays.fill(blowDrive, 0);
		java.util.Arrays.fill(blow, 0);
		java.util.Arrays.fill(whuffDrive, 0);
		java.util.Arrays.fill(whuff, 0);
		java.util.Arrays.fill(held, 0);
		java.util.Arrays.fill(swell, 0);
		java.util.Arrays.fill(into, 0);
		steadyOpen = steadyShut = boomKickOpen = boomKickShut = clankKick = 0;
		letOpenDrive = letOpen = letShutDrive = letShut = clapOpen = clapShut = 0;
		open = closed = 0;
		jake.clear();
		whistleOpen.clear();
		whistleShut.clear();
		boomOpen.clear();
		boomShut.clear();
		clankLow.clear();
		clankHigh.clear();
		hiss.clear();
		clapBand.clear();
		letBand.clear();
	}

	void clear() {
		quiet();
		java.util.Arrays.fill(asked, 0);
		java.util.Arrays.fill(shut, 0);
		seen = false;
		placedFor = -1;
		sinceDarkened = 0;
		sinceClap = BETWEEN_CLAPS;
		running = 0;
	}

	/** White noise, -1 to 1, from its own sequence, so a brake leaves the note's own firings as they were. */
	private float white() {
		random ^= random << 13;
		random ^= random >>> 17;
		random ^= random << 5;
		return random / (float) Integer.MAX_VALUE;
	}
}
