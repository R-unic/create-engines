package com.createengines.content.pack;

import com.createengines.engine.Diagnosis;
import com.createengines.engine.EngineState;

/**
 * When a packed engine that has stopped is turned over again. A pack has no starter outside it and no crank a player could turn, so
 * one that ran dry would stand for good once it had fuel again: it starts itself, as it does when it is put down. It waits longer
 * after each try that comes to nothing, and stops trying while something keeps the engine from running that only a change could
 * mend (a closed throttle, a cut fuel rack, a missing part), until its fuel or a redstone signal does change. Pure Java.
 */
public final class PackStarter {

	/** Ticks from one look to the next: a stopped engine is in no hurry. */
	public static final int LOOK_EVERY = 10;
	/** Ticks a stopped engine rests before the first try, and between tries while its fuel trickles in. */
	static final int FIRST_REST = 40;
	/** The longest it rests between tries. */
	static final int LONGEST_REST = 1200;

	private int rest;
	private int tries;
	/** It was running when last looked at. */
	private boolean ran = true;
	private int fuel;
	private long signals;

	/**
	 * One look at the engine, every {@link #LOOK_EVERY} ticks.
	 *
	 * @param state   what the engine reports of itself
	 * @param cause   what it says is most at fault
	 * @param turning whether its crank turns
	 * @param fuel    fuel in the engine and its stores, mB
	 * @param signals the redstone signals the pack receives, as one number
	 * @return whether to turn the engine over now
	 */
	public boolean look(EngineState state, Diagnosis.Cause cause, boolean turning, int fuel, long signals) {
		boolean changed = fuel > this.fuel || signals != this.signals;
		this.fuel = fuel;
		this.signals = signals;
		if (state == EngineState.RUNNING || state == EngineState.OVERLOADED) {
			tries = 0;
			ran = true;
			return false;
		}
		if (turning || state == EngineState.BROKEN || state == EngineState.INCOMPLETE)
			return false;
		if (ran || changed && tries > 0) {
			rest = FIRST_REST;
			tries = 0;
			ran = false;
		}
		rest -= LOOK_EVERY;
		if (rest > 0 || fuel <= 0 || tries > 0 && !changed && needsChange(cause))
			return false;
		tries++;
		rest = Math.min(LONGEST_REST, FIRST_REST * 3 << Math.min(tries, 5));
		return true;
	}

	/** Whether trying again as it is could only come to the same. */
	private static boolean needsChange(Diagnosis.Cause cause) {
		return switch (cause) {
			case BUILD, WATER, NO_AIR, NO_CAM, NO_FUEL, NO_PLUG, NO_EXHAUST -> true;
			default -> false;
		};
	}
}
