package com.createengines.content;

/** Which two-stroke an engine note is heard as, if either ({@link NoteTwoStroke}). */
public enum TwoStrokeVoice {
	/** A four-stroke or rotors: nothing is added. */
	NONE,
	/** Pumped by its crankcase: a slow hollow pop lit by compression, or a dirt bike's ring with a spark plug. */
	CRANKCASE,
	/** Exhaust valves and a blower: a howl over the blower. */
	BLOWN
}
