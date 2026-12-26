package com.createengines.content;

/**
 * How much louder an engine working hard is than the same engine ticking over. The note's level is held steady by
 * {@link NoteExit}, which flattened the gap: at one speed an idling engine and a flat-out one differed by about a decibel.
 * Real engines open up under throttle, as the intake and exhaust flow rises with the load: a car's idle and its
 * wide-open throttle at the same revs are commonly 6 to 10 dB apart, and the top of the range is rough and bright.
 * So the level follows the load: turned down at idle, as it was at full load.
 * The gain is applied last, after the clip, so a dense engine's headroom (see {@link NoteDense}) is as before and only
 * idle moves.
 * Pure Java; the sound thread alone uses it.
 */
final class NoteThrottle {

	/** The level of an idling engine, just over 5 dB down on a steadily levelled note. */
	static final float IDLE = 0.55f;
	/** The level of an engine at full load: as before, so its loud end and its headroom do not move. */
	static final float FULL = 1f;
	/** Where the engine counts as idling (a load at or under this) and where it counts as working flat out. */
	static final float IDLE_LOAD = 0.1f;
	static final float FULL_LOAD = 0.9f;
	/** The combustion share of a coasting or cranking engine at most (no throttle: left alone), and of one that is working at least. */
	static final float COASTING = 0.5f;
	static final float WORKING = 0.85f;

	/** How open a throttle still is at an idle, and how hard an engine wide open is heard to work with nothing on its shaft. */
	static final float SHUT = 0.25f;
	static final float REVVED = 0.85f;

	private NoteThrottle() {
	}

	/**
	 * How hard an engine is heard to work. Its load alone does not say: revved with nothing on its shaft an engine takes a
	 * whole charge at every firing and is as loud and hard as it sounds in life, and by its load it was still idling.
	 *
	 * @param asked    what the network asks of the engine against what it could give, 0 to 1.3
	 * @param throttle how far its throttle is open, 0 to 1, or less than 0 for an engine with none, which goes by its load
	 */
	static float worked(float asked, float throttle) {
		if (!(throttle > SHUT))
			return asked;
		float open = Math.min(1f, (throttle - SHUT) / (1 - SHUT));
		return Math.max(asked, asked + (1 - asked) * REVVED * open);
	}

	/**
	 * What the level is multiplied by.
	 *
	 * @param load       work against what the engine could do, 0 to 1.3 (smoothed by the synthesizer)
	 * @param combustion how much of the note is burning: a coasting or cranking engine has no throttle to speak of and is
	 *                   left as it was, so a slow start or a stall is not made quieter
	 */
	static float gain(float load, float combustion) {
		float along = Math.max(0f, Math.min(1f, (load - IDLE_LOAD) / (FULL_LOAD - IDLE_LOAD)));
		// Opens quickly off idle and eases into full load, like a throttle plate: the first part of the pedal matters most
		float shaped = along * (2 - along);
		float throttled = IDLE + (FULL - IDLE) * shaped;
		float burning = Math.max(0f, Math.min(1f, (combustion - COASTING) / (WORKING - COASTING)));
		return 1 + (throttled - 1) * burning;
	}
}
