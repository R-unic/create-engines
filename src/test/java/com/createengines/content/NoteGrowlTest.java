package com.createengines.content;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;

import org.junit.jupiter.api.Test;

import com.createengines.content.EngineNoteSynth.Ignition;
import com.createengines.content.EngineNoteSynth.Params;
import com.createengines.content.EngineNoteSynth.Voice;

/**
 * An idle is low and thumpy and an engine on the throttle growls ({@link NoteGrowl}), whatever is on its shaft
 * ({@link NoteThrottle#worked}); neither is louder for it, nor ever wild.
 */
class NoteGrowlTest {

	private static final int RATE = EngineNoteSynth.SAMPLE_RATE;
	private static final float IDLE = 0.05f;

	private record Build(String name, float[] angles, int[] outlets, boolean diesel, boolean rotary) {
		Params at(float rpm, float load) {
			return new Params(rpm, angles, 1, load, 1, EngineNoteVoicing.size(angles.length), 0.15f + 0.55f * Math.min(1, load),
				0.05f, new Voice(outlets, new float[] {0.5f, 0.5f}, diesel ? Ignition.COMPRESSION : Ignition.SPARK, 0.5f, 0,
					new float[0], rotary));
		}
	}

	private static float[] even(int firings) {
		float[] angles = new float[firings];
		for (int i = 0; i < firings; i++)
			angles[i] = i * 720f / firings;
		return angles;
	}

	private static final Build[] BUILDS = {
		new Build("single", even(1), new int[1], false, false),
		new Build("V-twin", new float[] {0, 315}, new int[2], false, false),
		new Build("inline four", even(4), new int[4], false, false),
		new Build("inline six", even(6), new int[6], false, false),
		new Build("diesel six", even(6), new int[6], true, false),
		new Build("crossplane V8", even(8), new int[] {0, 1, 0, 0, 1, 1, 1, 0}, false, false),
		new Build("V12", even(12), new int[12], false, false),
		new Build("two rotors", even(4), new int[4], false, true),
	};

	private static float[] render(Params params, float muffling) {
		EngineNoteSynth synth = new EngineNoteSynth(7);
		synth.set(params);
		synth.setMuffling(muffling);
		for (int i = 0; i < 2 * RATE; i++)
			synth.next();
		float[] out = new float[6 * RATE];
		for (int i = 0; i < out.length; i++)
			out[i] = synth.next();
		return out;
	}

	/** The share of the sound above {@code hz}, in dB of the whole. */
	private static double above(float[] samples, double hz) {
		double pole = 1 - Math.exp(-2 * Math.PI * hz / RATE);
		double[] low = new double[3];
		double high = 0;
		double whole = 0;
		for (float sample : samples) {
			double left = sample;
			for (int stage = 0; stage < low.length; stage++) {
				low[stage] += pole * (left - low[stage]);
				left -= low[stage];
			}
			high += left * left;
			whole += sample * sample;
		}
		return 10 * Math.log10(high / whole);
	}

	@Test
	void theThrottleOpensTheTopOfEveryKindOfEngine() {
		for (Build build : BUILDS) {
			double idle = above(render(build.at(256, IDLE), 0), 1000);
			double full = above(render(build.at(256, 1), 0), 1000);
			System.out.printf("GROWL %s: above 1 kHz %.1f dB idling, %.1f dB flat out%n", build.name, idle, full);
			// A diesel knocks at idle, so it opens up least: it used to get duller
			assertTrue(full - idle >= (build.diesel ? 2 : 14), build.name + " opens by " + (full - idle) + " dB");
		}
	}

	/** Through the stage alone: an idle keeps its loudness, moves it down to the thump and loses edge; a middling load is left be. */
	@Test
	void anIdleIsMovedDownToItsThump() {
		System.out.printf("GROWL idle gains at 30, 40, 80, 120, 1500 Hz: %.2f %.2f %.2f %.2f %.2f, of a diesel at 1500 %.2f%n",
			gain(IDLE, 30, false), gain(IDLE, 40, false), gain(IDLE, 80, false), gain(IDLE, 120, false), gain(IDLE, 1500, false),
			gain(IDLE, 1500, true));
		assertTrue(gain(IDLE, 80, false) > gain(IDLE, 40, false) * 1.3, "the thump over what speakers do not play");
		assertTrue(gain(IDLE, 80, false) > gain(IDLE, 1500, false) * 2.5, "the thump over the edge");
		assertTrue(gain(IDLE, 80, true) < gain(IDLE, 1500, true) * 2.5, "a diesel's knock is kept");
	}

	/** Both ends are for firings that are told apart: a dense engine is only turned down, whatever its load. */
	@Test
	void aDenseEngineHasNeitherEnd() {
		for (float load : new float[] {IDLE, 0.3f, 0.7f, 1}) {
			NoteGrowl growl = new NoteGrowl(5);
			growl.follow(load, 1, 1, false, 1);
			growl.fired(3, 1.2f);
			float down = growl.next(0.1f) / 0.1f;
			for (int i = 1; i < RATE; i++) {
				if (i % EngineNoteSynth.SLOW_EVERY == 0)
					growl.follow(load, 1, 1, false, 1);
				float in = (float) (0.5 * Math.sin(i * 0.05));
				assertEquals(in * down, growl.next(in), 1e-6f, "load " + load + ", sample " + i);
			}
		}
	}

	/** How loud a tone leaves beside a louder steady one at 200 Hz, which holds the level. */
	private static double gain(float load, double hz, boolean knocks) {
		NoteGrowl growl = new NoteGrowl(5);
		double re = 0;
		double im = 0;
		for (int i = -3 * RATE; i < 2 * RATE; i++) {
			if (i % EngineNoteSynth.SLOW_EVERY == 0)
				growl.follow(load, 1, 1, knocks, 0);
			double turn = 2 * Math.PI * hz * i / RATE;
			float out = growl.next((float) (0.05 * Math.sin(turn) + 0.2 * Math.sin(2 * Math.PI * 200 * i / RATE)));
			if (i >= 0) {
				re += out * Math.cos(turn);
				im += out * Math.sin(turn);
			}
		}
		return Math.hypot(re, im) / RATE / 0.05;
	}

	/** Noise laid on each firing sounded broken: every overtone of the growl is the note's own. */
	@Test
	void theGrowlIsTheNotesOwnOvertonesAndNotAHiss() {
		NoteGrowl growl = new NoteGrowl(5);
		double whole = 0;
		double sum = 0;
		double[] re = new double[80];
		double[] im = new double[80];
		for (int i = -3 * RATE; i < RATE; i++) {
			if (i % EngineNoteSynth.SLOW_EVERY == 0)
				growl.follow(1, 1, 1, false, 0);
			float out = growl.next(0.4f * (float) Math.sin(2 * Math.PI * 200 * i / RATE));
			if (i < 0)
				continue;
			whole += out * out;
			sum += out;
			for (int h = 1; h < re.length; h++) {
				re[h] += out * Math.cos(2 * Math.PI * 200 * h * i / RATE);
				im[h] += out * Math.sin(2 * Math.PI * 200 * h * i / RATE);
			}
		}
		double harmonics = 0;
		double over = 0;
		for (int h = 1; h < re.length; h++) {
			double power = 2 * (re[h] * re[h] + im[h] * im[h]) / RATE;
			harmonics += power;
			if (h > 1)
				over += power;
		}
		assertEquals(1, harmonics / whole, 0.01, "the share of the sound in its own harmonics");
		// Nearly all of a lone tone at 200 Hz is under what is torn, so a little is a lot: with no growl there is nothing
		assertTrue(over / whole > 0.004, "it does growl: " + over / whole);
		assertEquals(0, sum / RATE, 0.003, "pushed off centre, a stab of the throttle would thud");
	}

	@Test
	void neitherAnIdleNorAPullIsLouderForIt() {
		for (float load : new float[] {0, IDLE, 0.5f, 1, 1.3f}) {
			NoteGrowl growl = new NoteGrowl(5);
			Random random = new Random(3);
			double came = 0;
			double left = 0;
			float low = 0;
			for (int i = -3 * RATE; i < 6 * RATE; i++) {
				if (i % EngineNoteSynth.SLOW_EVERY == 0)
					growl.follow(load, 1, 1, false, 0);
				if (i % 1600 == 0)
					growl.fired(Math.floorMod(i / 1600, 8), 1);
				low += 0.05f * (random.nextFloat() * 2 - 1 - low);
				float in = low * 1.5f;
				float out = growl.next(in);
				if (i >= 0) {
					came += in * in;
					left += out * out;
				}
			}
			assertEquals(-0.9, 10 * Math.log10(left / came), 0.5, "dB louder at a load of " + load);
		}
	}

	@Test
	void noTwoFiringsOfAnIdleOrAPullAreAlike() {
		for (float load : new float[] {IDLE, 1}) {
			float[] out = render(BUILDS[2].at(256, load), 0);
			// Each cylinder's own firing, cycle after cycle
			int cycle = RATE * 120 / 256;
			double mean = 0;
			int cycles = out.length / cycle;
			double[] level = new double[cycles];
			for (int c = 0; c < cycles; c++) {
				for (int i = c * cycle; i < c * cycle + cycle / 4; i++)
					level[c] += out[i] * out[i];
				level[c] = 10 * Math.log10(level[c]);
				mean += level[c] / cycles;
			}
			double spread = 0;
			for (double l : level)
				spread += (l - mean) * (l - mean) / cycles;
			assertTrue(Math.sqrt(spread) > 0.5, "firings stray " + Math.sqrt(spread) + " dB at a load of " + load);
		}
	}

	@Test
	void aMufflerAnIdlingLoadOrNoFireLeavesNoGrowl() {
		assertTrue(above(render(BUILDS[2].at(256, 1), 1), 1000) < above(render(BUILDS[2].at(256, 1), 0), 1000) - 10);
		assertEquals(0, NoteGrowl.growling(0.2f));
		assertEquals(1, NoteGrowl.growling(1));
		assertEquals(1, NoteGrowl.idling(0));
		assertEquals(0, NoteGrowl.idling(0.6f));
		NoteGrowl growl = new NoteGrowl(1);
		for (int i = 0; i < RATE; i++) {
			// A coasting engine, however its load reads, is left exactly as it was
			growl.follow(1, 0.22f, 1, false, 0);
			float in = 0.5f * (float) Math.sin(i * 0.05);
			assertEquals(in, growl.next(in), 1e-3f);
		}
	}

	@Test
	void anEngineRevvedWithNothingOnItsShaftIsHeardToWork() {
		assertEquals(0.1f, NoteThrottle.worked(0.1f, -1), "with no throttle its load alone says");
		assertEquals(0.1f, NoteThrottle.worked(0.1f, 0.2f), 1e-6, "a throttle on its idle stop is an idle");
		assertTrue(NoteThrottle.worked(0, 1) >= 0.7f, "wide open with no load");
		float last = 0;
		for (float open = 0; open <= 1; open += 0.05f) {
			float worked = NoteThrottle.worked(0.1f, open);
			assertTrue(worked >= last, "it falls as the throttle opens, at " + open);
			last = worked;
		}
		for (float asked : new float[] {0, 0.4f, 1, 1.3f})
			for (float open : new float[] {-1, 0, 0.5f, 1, 7, Float.NaN, Float.POSITIVE_INFINITY}) {
				float worked = NoteThrottle.worked(asked, open);
				assertTrue(worked >= asked && worked <= 1.3f, asked + " with the throttle at " + open + ": " + worked);
			}
	}

	@Test
	void whateverGoesInNothingWildComesOutAndItRecovers() {
		NoteGrowl growl = new NoteGrowl(0);
		Random random = new Random(9);
		for (int i = 0; i < 20 * RATE; i++) {
			if (i % 16 == 0)
				growl.follow(random.nextFloat() * 1.3f, random.nextFloat(), random.nextFloat(), random.nextBoolean(), random.nextFloat());
			if (i % 500 == 0)
				growl.fired(random.nextInt(64), random.nextFloat() * 2);
			// Silence, a full-scale square and noise by turns, as the note's own limit lets nothing past 1
			float in = switch (i / RATE % 3) {
				case 0 -> 0;
				case 1 -> (i / 100 & 1) * 2 - 1;
				default -> random.nextFloat() * 2 - 1;
			};
			float out = growl.next(in);
			assertTrue(Math.abs(out) <= 1, "at " + i + ": " + out);
		}
		for (float bad : new float[] {Float.NaN, Float.POSITIVE_INFINITY}) {
			growl.next(bad);
			growl.clear();
			growl.follow(1, 1, 1, false, 0);
			for (int i = 0; i < 1000; i++)
				assertTrue(Float.isFinite(growl.next(0.5f)), "after " + bad);
		}
	}

	/** A pedal pumped as fast as it can be steps nowhere: no sample jumps further than the note's own waves do. */
	@Test
	void aPumpedThrottleDoesNotClick() {
		EngineNoteSynth synth = new EngineNoteSynth(7);
		float last = 0;
		float furthest = 0;
		float steady = 0;
		for (int i = 0; i < 12 * RATE; i++) {
			if (i % 1600 == 0)
				synth.set(BUILDS[2].at(256, i < 6 * RATE || i / 4800 % 2 == 0 ? 1 : 0));
			float sample = synth.next();
			float step = Math.abs(sample - last);
			last = sample;
			if (i > 6 * RATE)
				furthest = Math.max(furthest, step);
			else if (i > RATE)
				steady = Math.max(steady, step);
		}
		assertTrue(furthest < steady * 1.35f, "pumped " + furthest + ", steady " + steady);
	}
}
