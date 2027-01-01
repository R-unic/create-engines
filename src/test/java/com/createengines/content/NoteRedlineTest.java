package com.createengines.content;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.createengines.content.EngineNoteSynth.Ignition;
import com.createengines.content.EngineNoteSynth.Params;
import com.createengines.content.EngineNoteSynth.Voice;

/**
 * An engine far past the fastest rates the rest of the note was made for, as a packed one at 12000 RPM is, sounded airy and
 * clipped (the author, 2027-01-01). Pure synth, no Minecraft.
 */
class NoteRedlineTest {

	private static final int RATE = EngineNoteSynth.SAMPLE_RATE;
	private static final int WINDOW = 1 << 15;

	private static float[] render(int cylinders, float rpm, Ignition ignition) {
		float[] angles = new float[cylinders];
		for (int i = 0; i < cylinders; i++)
			angles[i] = i * 720f / cylinders;
		EngineNoteSynth synth = new EngineNoteSynth(7);
		synth.setTopRpm(12000);
		synth.set(new Params(rpm, angles, 1, 0.8f, 1, EngineNoteVoicing.size(cylinders), 0.5f, 0,
			new Voice(new int[0], new float[0], ignition, 1, 0)));
		for (int i = 0; i < 2 * RATE; i++)
			synth.next();
		float[] out = new float[WINDOW];
		for (int i = 0; i < out.length; i++)
			out[i] = synth.next();
		return out;
	}

	private static double decibels(float[] samples) {
		double sum = 0;
		for (float sample : samples)
			sum += sample * sample;
		return 10 * Math.log10(sum / samples.length);
	}

	/** The share of what is heard that is not one of the tones of the engine's cycle, and so is noise. */
	private static double noise(float[] samples, float rpm) {
		int n = samples.length;
		double[] re = new double[n];
		double[] im = new double[n];
		for (int i = 0, j = 0; i < n; i++) {
			re[j] = samples[i] * (0.5 - 0.5 * Math.cos(2 * Math.PI * i / n));
			for (int bit = n >> 1; (j ^= bit) < bit && bit > 0; bit >>= 1);
		}
		for (int size = 2; size <= n; size <<= 1)
			for (int start = 0; start < n; start += size)
				for (int k = 0; k < size / 2; k++) {
					double turn = -2 * Math.PI * k / size;
					int a = start + k;
					int b = a + size / 2;
					double x = re[b] * Math.cos(turn) - im[b] * Math.sin(turn);
					double y = re[b] * Math.sin(turn) + im[b] * Math.cos(turn);
					re[b] = re[a] - x;
					im[b] = im[a] - y;
					re[a] += x;
					im[a] += y;
				}
		double cycle = rpm / 120.0 * n / RATE;
		double whole = 0;
		double between = 0;
		for (int i = (int) (25.0 * n / RATE); i < n / 2; i++) {
			double power = re[i] * re[i] + im[i] * im[i];
			whole += power;
			if (Math.abs(i / cycle - Math.round(i / cycle)) * cycle > 2)
				between += power;
		}
		return between / whole;
	}

	@Test
	void nothingChangesUpToTheRedline() {
		assertEquals(0, NoteRedline.past(24 * 2048 / 120f));
		assertEquals(0, NoteRedline.past(NoteRedline.FROM));
		assertEquals(1, NoteRedline.past(NoteRedline.BY));
		float before = 0;
		for (float rate = 0; rate <= 5000; rate += 5) {
			float past = NoteRedline.past(rate);
			assertTrue(past >= before && past <= 1 && past - before < 0.05f, "at " + rate);
			before = past;
		}
	}

	/** Every speed is tried before it fails, so one miss does not hide the rest. */
	@Test
	void anEnginePastTheRedlineIsNeitherAiryNorClipped() {
		List<String> broken = new ArrayList<>();
		for (Ignition ignition : Ignition.values())
			for (int cylinders : new int[] {6, 8, 12, 24})
				for (float rpm : new float[] {12000, 19800}) {
					float[] samples = render(cylinders, rpm, ignition);
					String engine = cylinders + " cylinders at " + rpm + " RPM, " + ignition;
					double noise = noise(samples, rpm);
					if (noise > 0.1)
						broken.add(engine + ": noise " + noise);
					for (float sample : samples)
						if (Math.abs(sample) > 0.9f) {
							broken.add(engine + ": reaches " + sample);
							break;
						}
					double quieter = decibels(render(cylinders, 6000, ignition)) - decibels(samples);
					if (quieter > 6)
						broken.add(engine + ": decibels quieter than at 6000 RPM " + quieter);
				}
		assertEquals(List.of(), broken);
	}
}
