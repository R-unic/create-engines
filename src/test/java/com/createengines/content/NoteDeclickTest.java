package com.createengines.content;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;

import com.createengines.content.EngineNoteSynth.Ignition;
import com.createengines.content.EngineNoteSynth.Params;
import com.createengines.content.EngineNoteSynth.Voice;

import org.junit.jupiter.api.Test;

/** Keeping a note from crackling ({@link NoteDeclick}): one sample never jumps far from the last. */
class NoteDeclickTest {

	private static final int RATE = EngineNoteSynth.SAMPLE_RATE;

	@Test
	void anOrdinaryStepGoesThroughToTheBit() {
		NoteDeclick declick = new NoteDeclick();
		float last = 0;
		Random random = new Random(1);
		for (int i = 0; i < 10_000; i++) {
			float in = Math.clamp(last + (random.nextFloat() - 0.5f) * 2 * NoteDeclick.FREE, -1f, 1f);
			assertEquals(in, declick.next(in), 0);
			last = in;
		}
	}

	@Test
	void aJumpIsHeldAndThenCatchesUp() {
		NoteDeclick declick = new NoteDeclick();
		float previous = declick.next(-0.9f);
		for (int i = 0; i < 20; i++) {
			float out = declick.next(0.9f);
			assertTrue(Math.abs(out - previous) <= NoteDeclick.MOST + 1e-6f, "stepped " + (out - previous));
			previous = out;
		}
		assertEquals(0.9f, previous, 0);
	}

	/** The fast engines that crackled: single samples jumped up to 0.7 of full scale. */
	@Test
	void noEngineNoteJumpsFartherThanThat() {
		for (int cylinders : new int[] {1, 4, 8, 12}) {
			for (Ignition ignition : Ignition.values()) {
				float[] angles = new float[cylinders];
				for (int i = 0; i < cylinders; i++)
					angles[i] = i * 720f / cylinders;
				EngineNoteSynth synth = new EngineNoteSynth(7);
				synth.set(new Params(256, angles, 1, 1, 1, EngineNoteVoicing.size(cylinders), 1, 0,
					new Voice(new int[0], new float[0], ignition, 1)));
				float previous = 0;
				for (int i = 0; i < 4 * RATE; i++) {
					float sample = synth.next();
					if (i > RATE)
						assertTrue(Math.abs(sample - previous) <= NoteDeclick.MOST + 1e-4f,
							cylinders + " " + ignition + " stepped " + (sample - previous) + " at " + i);
					previous = sample;
				}
			}
		}
	}
}
