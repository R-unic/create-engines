package com.createengines.content.starter;

/**
 * The bell housing a starter is bolted to, as far as it is heard: four broad resonances that the pinion's teeth ring
 * ({@link StarterSynth}). They stand still while the gear's pitch moves through them, which is what makes the moving pitch
 * sound like a machine and not a siren. The recorded starters are strongest between 1 and 2 kHz, about 5 dB down an
 * octave below, and fall away above 3 kHz. A diesel's is a bigger casting, and rings lower. Pure Java, for one thread.
 */
final class StarterHousing {

	private static final float[] HZ = { 720, 1290, 1980, 3150 };
	private static final float[] LEVEL = { 0.66f, 0.52f, 0.22f, 0.12f };
	/** How soon each stops ringing: what a filter's band width is of its pitch. */
	private static final float[] DAMPING = { 0.24f, 0.12f, 0.13f, 0.2f };
	private static final float DIESEL = 0.82f;
	private static final float SILENT = 1e-12f;

	private final int sampleRate;
	private final float size;
	private final float[] tune = new float[HZ.length];
	private final float[] low = new float[HZ.length];
	private final float[] band = new float[HZ.length];

	/** @param size how high this one rings, 1 for the usual */
	StarterHousing(int sampleRate, float size) {
		this.sampleRate = sampleRate;
		this.size = size;
		tune(false);
	}

	void tune(boolean diesel) {
		for (int i = 0; i < HZ.length; i++)
			tune[i] = 2 * (float) Math.sin(Math.PI * HZ[i] * size * (diesel ? DIESEL : 1) / sampleRate);
	}

	/** What is heard of it, struck by {@code x}. */
	float ring(float x) {
		float sum = 0;
		for (int i = 0; i < tune.length; i++) {
			low[i] += tune[i] * band[i];
			band[i] += tune[i] * (x - low[i] - DAMPING[i] * band[i]);
			sum += LEVEL[i] * band[i];
		}
		return sum;
	}

	/** Drops a ring too faint to matter, which would otherwise shrink for ever and slow the sound thread. */
	void settle() {
		for (int i = 0; i < tune.length; i++)
			if (Math.abs(low[i]) + Math.abs(band[i]) < SILENT)
				low[i] = band[i] = 0;
	}
}
