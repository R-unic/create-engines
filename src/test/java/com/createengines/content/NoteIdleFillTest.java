package com.createengines.content;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.createengines.content.EngineNoteSynth.Ignition;
import com.createengines.content.EngineNoteSynth.Params;
import com.createengines.content.EngineNoteSynth.Voice;

import org.junit.jupiter.api.Test;

/** An idling diesel's filled beats ({@link NoteIdleFill}), and what makes each engine's idle its own. */
class NoteIdleFillTest {

	private static final int RATE = EngineNoteSynth.SAMPLE_RATE;

	private static float[] even(int cylinders) {
		float[] angles = new float[cylinders];
		for (int i = 0; i < cylinders; i++)
			angles[i] = i * 720f / cylinders;
		return angles;
	}

	private static NoteIdleFill settled(int seed, int cylinders, float rpm, float load, boolean compression) {
		NoteIdleFill fill = new NoteIdleFill(seed);
		for (int i = 0; i < 2 * RATE / EngineNoteSynth.SLOW_EVERY; i++)
			fill.follow(cylinders, rpm, load, 1, compression, true);
		return fill;
	}

	@Test
	void anIdlingDieselSixIsHeardAsOftenAsATruckFires() {
		// 600 RPM at 64 is 9 beats to a firing: a six is heard 29 times a second
		assertEquals(9, settled(1, 6, 64, 0, true).crowd(), 0.05);
		assertEquals(28.8, 6 * 64 / 120f * settled(1, 6, 64, 0, true).crowd(), 0.2);
		// Never more than a truck's, however many cylinders
		for (int cylinders = 4; cylinders <= 24; cylinders++)
			for (float rpm : new float[] {16, 32, 64, 100, 256, 600, 2048}) {
				float real = cylinders * rpm / 120;
				float heard = real * settled(1, cylinders, rpm, 0, true).crowd();
				assertTrue(heard <= Math.max(real, NoteIdleFill.MOST_A_SECOND * 1.35f), cylinders + " at " + rpm + ": " + heard);
			}
	}

	@Test
	void onlyAnIdlingDieselOfFourCylindersOrMoreIsFilled() {
		assertEquals(1, settled(1, 6, 64, 0.5f, true).crowd(), 0, "working");
		assertEquals(1, settled(1, 6, 64, 0, false).crowd(), 0, "petrol");
		assertEquals(1, settled(1, 1, 64, 0, true).crowd(), 0, "a single");
		assertEquals(1, settled(1, 3, 64, 0, true).crowd(), 0, "a triple");
		NoteIdleFill braking = new NoteIdleFill(1);
		for (int i = 0; i < RATE; i++)
			braking.follow(6, 64, 0, 1, true, false);
		assertTrue(!braking.filling(), "braking, starting or stalling, the engine's own time is heard");
	}

	@Test
	void theBeatsFallEvenlyBetweenTheFiringsAndOnceEach() {
		NoteIdleFill fill = settled(1, 6, 64, 0, true);
		float[] angles = even(6);
		int filled = 0;
		double step = 64 * 6.0 / RATE;
		double previous = -1;
		for (double turned = 0; turned < 720 * 3; turned += step) {
			int after = fill.due(turned % 720, angles);
			if (after < 0)
				continue;
			filled++;
			if (previous >= 0) {
				double gap = turned - previous;
				assertTrue(Math.abs(gap - 40 / 3.0) < 0.1 || Math.abs(gap - 80 / 3.0) < 0.1, "a gap of " + gap + " degrees");
			}
			previous = turned;
		}
		assertEquals(3 * 6 * 8, filled, "eight between each firing and the next");
	}

	/** Each engine's cylinders differ in their own way, without any of it changing how loud the engine is. */
	@Test
	void everyEngineHasItsOwnPatternAtTheSameLoudness() {
		float[][] patterns = new float[2][6];
		for (int engine = 0; engine < 2; engine++) {
			NoteIdleFill fill = settled(engine + 11, 6, 64, 0, true);
			double power = 0;
			for (int i = 0; i < 6; i++) {
				patterns[engine][i] = fill.cylinder(i);
				power += patterns[engine][i] * patterns[engine][i];
			}
			assertEquals(1, power / 6, 0.002);
		}
		double apart = 0;
		for (int i = 0; i < 6; i++)
			apart += Math.abs(patterns[0][i] - patterns[1][i]);
		assertTrue(apart > 0.1, "two engines: " + apart);
		NoteIdleFill pulling = settled(11, 6, 64, 1, true);
		for (int i = 0; i < 6; i++)
			assertEquals(1, pulling.cylinder(i), 0, "a pull is as it was");
	}

	/** The point of it: a truck's steady pulse where there was a tick and a gap. */
	@Test
	void aDieselSixIdlingPulsesThirtyTimesASecond() {
		EngineNoteSynth synth = new EngineNoteSynth(7);
		synth.set(new Params(64, even(6), 1, 0, 1, 0.57f, 0.15f, 0,
			new Voice(new int[6], new float[] {0.9f}, Ignition.COMPRESSION, 1)));
		for (int i = 0; i < 2 * RATE; i++)
			synth.next();
		double[] level = new double[4 * 1000];
		for (int i = 0; i < 4 * RATE; i++) {
			float sample = synth.next();
			level[i / (RATE / 1000)] += Math.abs(sample);
		}
		assertTrue(at(level, 28.8) > 4 * at(level, 3.2), "29 Hz " + at(level, 28.8) + " against the firings' " + at(level, 3.2));
	}

	/** The strength of {@code hz} in a level taken a thousand times a second. */
	private static double at(double[] level, double hz) {
		double mean = 0;
		for (double value : level)
			mean += value / level.length;
		double re = 0;
		double im = 0;
		for (int i = 0; i < level.length; i++) {
			re += (level[i] - mean) * Math.cos(2 * Math.PI * hz * i / 1000);
			im += (level[i] - mean) * Math.sin(2 * Math.PI * hz * i / 1000);
		}
		return Math.hypot(re, im);
	}

	@Test
	void whateverItIsToldItStaysSane() {
		NoteIdleFill fill = new NoteIdleFill(3);
		float[][] wild = {{}, {0}, {0, 0, 0, 0}, {700, 710, 715, 719}};
		for (float rpm : new float[] {0, -5, Float.MIN_VALUE, 1e9f, Float.NaN}) {
			for (float[] angles : wild) {
				for (int i = 0; i < 2000; i++)
					fill.follow(angles.length, rpm, 0, 1, true, true);
				assertTrue(Float.isFinite(fill.crowd()) && fill.crowd() >= 1 && fill.crowd() <= NoteIdleFill.MOST_BEATS);
				for (double phase = 0; phase < 720; phase += 1.3)
					assertTrue(fill.due(phase, angles) < angles.length);
			}
		}
		fill.clear();
		assertArrayEquals(new float[] {1, 1}, new float[] {fill.crowd(), fill.cylinder(2)}, 0);
	}
}
