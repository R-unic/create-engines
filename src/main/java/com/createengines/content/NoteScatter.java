package com.createengines.content;

import com.createengines.content.EngineNoteSynth.Params;

/**
 * How far apart from the last few each firing of a note falls, in time and in strength: more at idle, on a rough engine
 * and with crude parts. Pure Java, tested through the synthesizer.
 *
 * @param jitterDegrees how late a firing may land
 * @param strength      how much weaker than the cylinder's best it may be
 * @param wanderDepth   how far the strength drifts from firing to firing ({@link NoteWander})
 */
record NoteScatter(float jitterDegrees, float strength, float wanderDepth) {

	/** How far a firing's strength drifts from the last few: always, more at idle, on a rough engine and with crude parts. */
	private static final float WANDER = 0.32f;
	private static final float WANDER_IDLE = 0.1f;
	private static final float WANDER_ROUGH = 0.15f;
	private static final float WANDER_CRUDE = 0.05f;
	/** Dense engines lose this share of what steadies their scatter from the drift: it is smooth, not the roughness they lose. */
	private static final float DENSE_STILLS = 0.8f;

	/** How far apart in time, in seconds, even a smooth engine's firings fall from where the cam puts them. */
	private static final float SCATTER = 0.0007f;

	/** The latest a firing's variation may make it, in seconds: too little to be heard against the flash it belongs to. */
	static final float MOST_LATE = 0.006f;

	/**
	 * @param closest the fewest degrees between two firings
	 * @param steady  what dense firing leaves of the scatter, 1 for all of it
	 */
	static NoteScatter of(Params p, float rpm, float load, float closest, float steady) {
		// Idle is below half load; a working engine fires as evenly as its parts allow
		float idle = Math.max(0f, 1 - 2 * load);
		float crude = 1 - p.voice()
			.precision();
		// Capped in time as well as in degrees: a slow engine's few degrees are long enough to be heard as bad timing
		float mostLate = rpm * 6 * MOST_LATE;
		float scatter = rpm * 6 * SCATTER * steady;
		float jitter = Math.min(Math.min(0.3f * closest, mostLate), scatter + 1.5f * idle + 8 * p.roughness() + 2 * crude);
		float strength = Math.min(0.6f, 0.2f + 0.15f * idle + 0.35f * p.roughness() + 0.1f * crude) * steady;
		// A cold, idling or rough engine wanders most; a smooth one under load still never sits quite still
		float wander = (WANDER + WANDER_IDLE * idle + WANDER_ROUGH * p.roughness() + WANDER_CRUDE * crude)
			* (1 - DENSE_STILLS * (1 - steady));
		return new NoteScatter(jitter, strength, wander);
	}

	/** This with {@code share} of it taken away, 0 to 1. */
	NoteScatter still(float share) {
		float left = 1 - share;
		return new NoteScatter(jitterDegrees * left, strength * left, wanderDepth * left);
	}
}
