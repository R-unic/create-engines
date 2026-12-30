package com.createengines.content.blackbox;

import java.util.List;

import com.createengines.engine.EngineState;
import com.createengines.engine.FlightRecorder.Event;

/**
 * The lamp on a Black Box's lid: dark off an engine, blinking green while it records one, and red from a stall until the
 * engine is running again.
 */
public final class BlackBoxLamp {

	public enum Colour {
		DARK, RECORDING, STALLED
	}

	/** Ticks from one blink to the next, and how many of them the lamp is lit for. */
	private static final int PERIOD = 30;
	private static final int LIT = 8;

	private BlackBoxLamp() {
	}

	/**
	 * @param engineFound the box is against an engine now
	 * @param events      the tape's changes of state, oldest first
	 */
	public static Colour of(boolean engineFound, List<Event> events) {
		for (int i = events.size() - 1; i >= 0; i--) {
			Event event = events.get(i);
			// A part failing is written down with the state unchanged
			if (event.from() == event.to())
				continue;
			if (running(event.to()))
				break;
			if (stall(event.from(), event.to()))
				return Colour.STALLED;
		}
		return engineFound ? Colour.RECORDING : Colour.DARK;
	}

	/** Whether the lamp is alight at {@code ticks}: a stall holds it on, recording blinks it. */
	public static boolean lit(Colour colour, int ticks) {
		return colour == Colour.STALLED || colour == Colour.RECORDING && Math.floorMod(ticks, PERIOD) < LIT;
	}

	private static boolean running(EngineState state) {
		return state == EngineState.RUNNING || state == EngineState.OVERLOADED;
	}

	/** An engine that was turning under its own power has stopped; a failed start is no stall. */
	private static boolean stall(EngineState from, EngineState to) {
		return to == EngineState.STALLED && (running(from) || from == EngineState.COASTING);
	}

	/**
	 * The same lamp for a box nothing keeps a tape for on this side: one in a Packed Engine's miniature, told only what the
	 * pack is doing now.
	 */
	public static final class Watch {

		private EngineState last;
		private boolean stalled;

		public Colour see(EngineState state) {
			if (running(state))
				stalled = false;
			else if (last != null && stall(last, state))
				stalled = true;
			last = state;
			return stalled ? Colour.STALLED : Colour.RECORDING;
		}
	}
}
