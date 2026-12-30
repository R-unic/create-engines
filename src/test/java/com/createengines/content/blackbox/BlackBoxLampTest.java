package com.createengines.content.blackbox;

import static com.createengines.content.blackbox.BlackBoxLamp.Colour.DARK;
import static com.createengines.content.blackbox.BlackBoxLamp.Colour.RECORDING;
import static com.createengines.content.blackbox.BlackBoxLamp.Colour.STALLED;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.createengines.engine.EngineState;
import com.createengines.engine.FlightRecorder;
import com.createengines.engine.FlightRecorder.Event;

class BlackBoxLampTest {

	private static Event change(EngineState from, EngineState to) {
		return new Event(1, from, to, FlightRecorder.Cause.NONE);
	}

	private static final Event STARTED = change(EngineState.CRANKING, EngineState.RUNNING);
	private static final Event LET_GO = change(EngineState.RUNNING, EngineState.COASTING);
	private static final Event DIED = change(EngineState.COASTING, EngineState.STALLED);

	@Test
	void recordsOrIsDark() {
		assertEquals(RECORDING, BlackBoxLamp.of(true, List.of()));
		assertEquals(DARK, BlackBoxLamp.of(false, List.of()));
		assertEquals(RECORDING, BlackBoxLamp.of(true, List.of(STARTED)));
	}

	@Test
	void turnsRedFromAStallUntilItRunsAgain() {
		assertEquals(STALLED, BlackBoxLamp.of(true, List.of(STARTED, LET_GO, DIED)));
		assertEquals(STALLED, BlackBoxLamp.of(true, List.of(change(EngineState.OVERLOADED, EngineState.STALLED))));
		// Trying to start it again, and failing, leaves it red
		assertEquals(STALLED, BlackBoxLamp.of(true, List.of(DIED, change(EngineState.STALLED, EngineState.CRANKING),
			change(EngineState.CRANKING, EngineState.STALLED))));
		assertEquals(RECORDING, BlackBoxLamp.of(true, List.of(DIED, change(EngineState.STALLED, EngineState.CRANKING), STARTED)));
		// A part failing after it has stalled is not a restart
		assertEquals(STALLED, BlackBoxLamp.of(true, List.of(DIED,
			new Event(0, EngineState.STALLED, EngineState.STALLED, FlightRecorder.Cause.NONE))));
	}

	@Test
	void aFailedStartIsNoStall() {
		assertEquals(RECORDING, BlackBoxLamp.of(true, List.of(change(EngineState.CRANKING, EngineState.STALLED))));
	}

	@Test
	void aMiniaturesLampFollowsTheState() {
		BlackBoxLamp.Watch watch = new BlackBoxLamp.Watch();
		assertEquals(RECORDING, watch.see(EngineState.STALLED), "found stopped, not seen to stall");
		assertEquals(RECORDING, watch.see(EngineState.RUNNING));
		assertEquals(RECORDING, watch.see(EngineState.COASTING));
		assertEquals(STALLED, watch.see(EngineState.STALLED));
		assertEquals(STALLED, watch.see(EngineState.CRANKING));
		assertEquals(RECORDING, watch.see(EngineState.RUNNING));
	}

	@Test
	void blinksWhileRecordingAndHoldsAfterAStall() {
		assertTrue(BlackBoxLamp.lit(RECORDING, 0));
		assertFalse(BlackBoxLamp.lit(RECORDING, 15));
		assertTrue(BlackBoxLamp.lit(RECORDING, 30));
		assertTrue(BlackBoxLamp.lit(STALLED, 15));
		assertFalse(BlackBoxLamp.lit(DARK, 0));
	}
}
