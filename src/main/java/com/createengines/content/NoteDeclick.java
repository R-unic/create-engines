package com.createengines.content;

/**
 * Keeps a note from crackling. A wave leaned hard ({@link NoteShock}), torn and clipped can climb half of full scale from
 * one sample to the next, which is heard as a click on top of the firing and not as part of it. A step up to {@link #FREE}
 * goes through untouched, to the bit; past it the step is bent over, and never exceeds {@link #MOST}, the rest following
 * in the next samples. Pure Java; the sound thread alone uses it.
 */
final class NoteDeclick {

	/** The step from one sample to the next that goes through as it is, and the most one can be. */
	static final float FREE = 0.2f;
	static final float MOST = 0.3f;

	private float last;

	float next(float in) {
		float step = in - last;
		float size = Math.abs(step);
		if (size <= FREE)
			return last = in;
		last += Math.copySign(FREE + (MOST - FREE) * NoteMath.tanh((size - FREE) / (MOST - FREE)), step);
		return last;
	}

	void clear() {
		last = 0;
	}
}
