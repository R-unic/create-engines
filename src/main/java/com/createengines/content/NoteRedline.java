package com.createengines.content;

/**
 * What changes past the fastest rates the rest of a note was made for, which an engine reaches only with Create's speed limit
 * raised, or packed small and so heard faster still. A firing then lasts a few tens of samples. The random scatter between
 * firings, set in time, is a large part of that; the rush of gas is about all the noise left beside the firings; and a wave
 * leaned forward ({@link NoteShock}) by more than a firing's length folds into the firings around it. Together they were
 * heard as air and clipping (the author, 2027-01-01). So each fades out, and the firings are left to make their own tone.
 * Nothing under {@link #FROM} firings a second is changed. Pure Java, tested through the synthesizer.
 */
final class NoteRedline {

	/** Firings a second up to which nothing changes: just over twenty-four cylinders at 2048 RPM. */
	static final float FROM = 420;
	/** And from which the scatter, the rush and the lean are all gone. */
	static final float BY = 640;

	private NoteRedline() {
	}

	/** How far past that firings coming this often are, 0 to 1, easing in and out. */
	static float past(float firingsASecond) {
		float along = Math.clamp((firingsASecond - FROM) / (BY - FROM), 0f, 1f);
		return along * along * (3 - 2 * along);
	}
}
