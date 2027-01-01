package com.createengines.content;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;

import org.junit.jupiter.api.Test;

import com.createengines.content.EngineNoteSynth.Ignition;
import com.createengines.content.EngineNoteSynth.Params;
import com.createengines.content.EngineNoteSynth.Voice;
import com.createengines.engine.EngineSound;

/** The two-strokes' voices: which engine gets which, that they ring and die away, and that no other engine changes. */
class NoteTwoStrokeTest {

	@Test
	void eachTwoStrokeHasItsOwnRing() {
		assertEquals(NoteTwoStroke.Kind.NONE, NoteTwoStroke.kind(TwoStrokeVoice.NONE, true));
		assertEquals(NoteTwoStroke.Kind.POP, NoteTwoStroke.kind(TwoStrokeVoice.CRANKCASE, true));
		assertEquals(NoteTwoStroke.Kind.RING, NoteTwoStroke.kind(TwoStrokeVoice.CRANKCASE, false));
		assertEquals(NoteTwoStroke.Kind.HOWL, NoteTwoStroke.kind(TwoStrokeVoice.BLOWN, true));
	}

	@Test
	void aFiringRingsFromSilenceAndDiesAway() {
		for (TwoStrokeVoice voice : new TwoStrokeVoice[] {TwoStrokeVoice.CRANKCASE, TwoStrokeVoice.BLOWN}) {
			NoteTwoStroke ring = new NoteTwoStroke();
			ring.follow(voice, false, 0.5f, 0.5f, 4);
			assertEquals(0, ring.next(), "silent until it is struck");
			ring.fired(1, 0);
			float first = Math.abs(ring.next());
			float loudest = 0;
			for (int i = 0; i < EngineNoteSynth.SAMPLE_RATE / 20; i++)
				loudest = Math.max(loudest, Math.abs(ring.next()));
			assertTrue(loudest > 0.01f && loudest < 0.4f, voice + " rang at " + loudest);
			assertTrue(first < 0.4f * loudest, voice + " starts at " + first + " of " + loudest + ": a strike does not click");
			float left = 1;
			for (int i = 0; i < EngineNoteSynth.SAMPLE_RATE; i++)
				left = ring.next();
			assertEquals(0, left, "it dies away to nothing");
		}
	}

	@Test
	void everyFiringRingsAsHardAsTheLast() {
		NoteTwoStroke ring = new NoteTwoStroke();
		ring.follow(TwoStrokeVoice.CRANKCASE, false, 0.5f, 0.5f, 4);
		float least = 1, most = 0;
		for (int firing = 0; firing < 200; firing++) {
			ring.clear();
			ring.fired(1, 0);
			float loudest = 0;
			for (int i = 0; i < 100; i++)
				loudest = Math.max(loudest, Math.abs(ring.next()));
			least = Math.min(least, loudest);
			most = Math.max(most, loudest);
		}
		// Chance scatters them a little, and none drops out to sound like a cylinder that did not fire
		assertTrue(least > 0.6f * most, least + " of " + most);
	}

	@Test
	void aFourStrokeIsNeverRung() {
		NoteTwoStroke ring = new NoteTwoStroke();
		ring.follow(TwoStrokeVoice.NONE, true, 0.5f, 0.5f, 4);
		ring.fired(1, 0);
		for (int i = 0; i < 100; i++)
			assertEquals(0, ring.next());
		assertEquals(1, ring.knockShare());
	}

	@Test
	void aMufflerTakesMostOfTheRing() {
		NoteTwoStroke open = new NoteTwoStroke();
		NoteTwoStroke muffled = new NoteTwoStroke();
		float loud = 0, quiet = 0;
		for (NoteTwoStroke ring : new NoteTwoStroke[] {open, muffled})
			ring.follow(TwoStrokeVoice.BLOWN, true, 0.5f, 0.5f, 10);
		open.fired(1, 0);
		muffled.fired(1, 1);
		for (int i = 0; i < 400; i++) {
			loud = Math.max(loud, Math.abs(open.next()));
			quiet = Math.max(quiet, Math.abs(muffled.next()));
		}
		assertTrue(quiet < 0.2f * loud, quiet + " of " + loud);
	}

	@Test
	void theVoiceIsTheTwoStrokesOnlyWhereTheyLead() {
		assertEquals(TwoStrokeVoice.NONE, voiceOf(8, new EngineSound.TwoStrokes(0, 0)));
		assertEquals(TwoStrokeVoice.CRANKCASE, voiceOf(8, new EngineSound.TwoStrokes(4, 0)));
		assertEquals(TwoStrokeVoice.BLOWN, voiceOf(8, new EngineSound.TwoStrokes(0, 4)));
		// Two two-strokes beside two four-strokes: six firings, four of them two-stroke
		assertEquals(TwoStrokeVoice.CRANKCASE, voiceOf(6, new EngineSound.TwoStrokes(2, 0)));
		// One beside three: five firings, and it is heard as the four-strokes
		assertEquals(TwoStrokeVoice.NONE, voiceOf(5, new EngineSound.TwoStrokes(1, 0)));
	}

	private static TwoStrokeVoice voiceOf(int listed, EngineSound.TwoStrokes two) {
		return Voice.of(new EngineSound(new int[listed], new float[] {0.5f}, false, 1, 0).stroked(two))
			.stroke();
	}

	@Test
	void firingsThatComeRoundEachTurnAreSeenToDoSo() {
		assertTrue(NoteInput.eachTurn(new float[] {0, 360}));
		assertTrue(NoteInput.eachTurn(new float[] {10, 100, 370, 460}));
		assertFalse(NoteInput.eachTurn(new float[] {0, 100}));
		assertFalse(NoteInput.eachTurn(new float[] {0, 240, 480}));
		assertFalse(NoteInput.eachTurn(new float[0]));
	}

	@Test
	void aTwoStrokeSoundsUnlikeAFourStrokeFiringAlike() {
		short[] four = render(TwoStrokeVoice.NONE, Ignition.SPARK);
		short[] ringding = render(TwoStrokeVoice.CRANKCASE, Ignition.SPARK);
		assertFalse(Arrays.equals(four, ringding));
		assertArrayEquals(ringding, render(TwoStrokeVoice.CRANKCASE, Ignition.SPARK), "and the same way each time");
		assertFalse(Arrays.equals(render(TwoStrokeVoice.NONE, Ignition.COMPRESSION),
			render(TwoStrokeVoice.BLOWN, Ignition.COMPRESSION)));
	}

	private static short[] render(TwoStrokeVoice stroke, Ignition ignition) {
		Voice voice = new Voice(new int[] {0, 0}, new float[] {0.5f}, ignition, 0.5f, 0, new float[0], false, 0,
			new float[0], stroke);
		EngineNoteSynth synth = new EngineNoteSynth(3);
		synth.set(new Params(120, new float[] {0, 360}, 1, 0.8f, 1, 0.5f, 0.5f, 0, voice));
		short[] out = new short[EngineNoteSynth.SAMPLE_RATE];
		synth.render(out, 0, out.length);
		return out;
	}
}
