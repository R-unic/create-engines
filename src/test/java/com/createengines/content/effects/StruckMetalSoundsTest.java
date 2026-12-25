package com.createengines.content.effects;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;

/**
 * The cooling metal's ticks and the starter's clanks are metal struck or slipping, as in the recordings they were set beside:
 * many modes, over almost at once. The first ticks were one tone ringing for 17 ms, which is a glass.
 */
class StruckMetalSoundsTest {

	private static final Path SOUNDS = Path.of("src/main/resources/assets/create_engines/sounds");
	private static final int RATE = 44100;
	private static final int WINDOW = 1024;

	private static float[] recording(String name) throws IOException {
		return VorbisSamples.decode(Files.readAllBytes(SOUNDS.resolve(name + ".ogg")));
	}

	@Test
	void noTickIsANote() throws IOException {
		for (int take = 1; take <= 6; take++) {
			double most = narrowest(recording("metal_tick" + take));
			assertTrue(most < 0.4, "metal_tick" + take + ": " + most + " of it is within a twelfth of an octave of one pitch");
		}
	}

	@Test
	void theMeasureTellsAToneFromATick() {
		float[] tone = new float[RATE / 5];
		for (int i = 0; i < tone.length; i++)
			tone[i] = (float) (0.6 * Math.sin(2 * Math.PI * 3000 * i / RATE) * Math.exp(-i / (0.017 * RATE)));
		assertTrue(narrowest(tone) > 0.8, "a ringing tone reads " + narrowest(tone));
	}

	@Test
	void theyAreOverAlmostAtOnce() throws IOException {
		for (int take = 1; take <= 6; take++)
			gone("metal_tick" + take, 0.045);
		gone("starter_engage", 0.1);
		gone("starter_release", 0.1);
	}

	@Test
	void aClankIsHeardOnAnySpeaker() throws IOException {
		for (String name : new String[] { "starter_engage", "starter_release" }) {
			double[] power = power(recording(name));
			double all = 0, heard = 0;
			for (int k = 1; k < power.length; k++) {
				double hz = k * (double) RATE / WINDOW;
				all += power[k];
				if (hz > 400 && hz < 4000)
					heard += power[k];
			}
			assertTrue(heard > 0.7 * all, name + ": only " + heard / all + " of it is between 400 Hz and 4 kHz");
		}
	}

	/** Holds that {@code seconds} after its loudest moment, a sound is 20 dB down for good. */
	private static void gone(String name, double seconds) throws IOException {
		float[] x = recording(name);
		int step = RATE / 500;
		double[] level = new double[x.length / step];
		int loudest = 0;
		for (int i = 0; i < level.length; i++) {
			for (int j = 0; j < step; j++)
				level[i] += x[i * step + j] * x[i * step + j];
			if (level[i] > level[loudest])
				loudest = i;
		}
		for (int i = loudest + (int) (seconds * 500); i < level.length; i++)
			assertTrue(level[i] < 0.01 * level[loudest], name + " is still heard " + (i - loudest) * 2 + " ms after its peak");
	}

	/** The most of a sound's power, round its loudest moment, that lies within a twelfth of an octave. */
	private static double narrowest(float[] samples) {
		double[] power = power(samples);
		double all = 0, most = 0;
		for (int k = 1; k < power.length; k++) {
			all += power[k];
			double near = 0;
			for (int j = k; j < power.length && j <= Math.max(k + 3, k * Math.pow(2, 1 / 12.0)); j++)
				near += power[j];
			most = Math.max(most, near);
		}
		return most / all;
	}

	private static double[] power(float[] samples) {
		int loudest = 0;
		for (int i = 0; i < samples.length; i++)
			if (Math.abs(samples[i]) > Math.abs(samples[loudest]))
				loudest = i;
		int start = Math.max(0, loudest - WINDOW / 4);
		double[] power = new double[WINDOW / 2];
		for (int k = 0; k < power.length; k++) {
			double re = 0, im = 0;
			for (int i = 0; i < WINDOW && start + i < samples.length; i++) {
				double v = samples[start + i] * (0.5 - 0.5 * Math.cos(2 * Math.PI * i / WINDOW)), a = 2 * Math.PI * k * i / WINDOW;
				re += v * Math.cos(a);
				im += v * Math.sin(a);
			}
			power[k] = re * re + im * im;
		}
		return power;
	}
}
