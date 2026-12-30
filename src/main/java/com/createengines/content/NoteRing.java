package com.createengines.content;

/**
 * One mode of something struck: a two-pole resonance that rings at a pitch and dies away. A kick of 1 makes a swing of
 * about 1, whatever the pitch.
 */
final class NoteRing {

	private static final float SILENT = 0.0004f;

	private float gain;
	private float back;
	private float twoBack;
	private float one;
	private float two;

	void tune(double hz, double seconds) {
		double turn = 2 * Math.PI * hz / EngineNoteSynth.SAMPLE_RATE;
		double keeps = Math.exp(-1 / (seconds * EngineNoteSynth.SAMPLE_RATE));
		gain = (float) Math.sin(turn);
		back = (float) (2 * keeps * Math.cos(turn));
		twoBack = (float) (keeps * keeps);
	}

	float next(float kick) {
		float out = Denormals.flush(gain * kick + back * one - twoBack * two);
		two = one;
		one = out;
		return out;
	}

	boolean ringing() {
		return Math.abs(one) > SILENT || Math.abs(two) > SILENT;
	}

	void clear() {
		one = two = 0;
	}
}
