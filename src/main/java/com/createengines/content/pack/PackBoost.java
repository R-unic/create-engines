package com.createengines.content.pack;

import com.createengines.content.SavedNumbers;

import net.minecraft.nbt.CompoundTag;

/**
 * What a client is told of the forced induction in a packed engine, to hear and draw it by: nothing in a design level ticks, so the
 * blocks there say nothing themselves. A pack with several turbos or blowers is told of by the fastest.
 *
 * @param spool       the wheel's speed, a share of its design speed
 * @param boost       what that turbo makes, atmospheres
 * @param flags       which of the constants below hold
 * @param blower      the speed of the shaft of a supercharger feeding the engine, RPM; 0 with none
 * @param blowerBoost what it makes, atmospheres
 */
record PackBoost(float spool, float boost, int flags, float blower, float blowerBoost) {

	/** The wastegate stands open. */
	static final int OPEN = 1;
	/** It is redstone that holds it open. */
	static final int DUMPING = 2;
	/** The engine is off the throttle, or has no turbo to be on it with. */
	static final int LIFTED = 4;
	/** Anti-lag is burning fuel in the exhaust. */
	static final int ANTI_LAG = 8;
	/** The turbo's oil seal leaks. */
	static final int LEAKING = 16;
	/** A Nitrous Vaporiser is switched on and has something to spray. */
	static final int SPRAYING = 32;
	/** The engine is drawing on it. */
	static final int FEEDING = 64;

	/** A design with none of it, or one that stands still. */
	static final PackBoost NONE = new PackBoost(0, 0, LIFTED, 0, 0);

	/** The change in spool that is worth telling the client of. */
	private static final float NOTICED = 0.1f;
	/** The same for a gauge, atmospheres. */
	private static final float NOTICED_BOOST = 0.1f;
	/** The same for a blower's shaft, a share of its speed. */
	private static final float NOTICED_SHAFT = 0.05f;

	boolean has(int flag) {
		return (flags & flag) != 0;
	}

	/** Whether a client told {@code sent} would show or sound this plainly wrong. */
	boolean differsFrom(PackBoost sent) {
		return flags != sent.flags || differs(spool, sent.spool) || Math.abs(boost - sent.boost) >= NOTICED_BOOST
			|| Math.abs(blowerBoost - sent.blowerBoost) >= NOTICED_BOOST || (blower == 0) != (sent.blower == 0)
			|| Math.abs(blower - sent.blower) > Math.max(1, NOTICED_SHAFT * sent.blower);
	}

	private static boolean differs(float now, float sent) {
		return Math.abs(now - sent) >= NOTICED || (now < 0.02f) != (sent < 0.02f);
	}

	/** Leaves out what is as in {@link #NONE}: most packs have no forced induction, and are sent often. */
	void write(CompoundTag tag) {
		if (spool != 0)
			tag.putFloat("Spool", spool);
		if (boost != 0)
			tag.putFloat("Boost", boost);
		if (flags != LIFTED)
			tag.putInt("Blowing", flags);
		if (blower != 0)
			tag.putFloat("Blower", blower);
		if (blowerBoost != 0)
			tag.putFloat("BlowerBoost", blowerBoost);
	}

	static PackBoost read(CompoundTag tag) {
		return new PackBoost(SavedNumbers.read(tag, "Spool", 0), SavedNumbers.read(tag, "Boost", 0),
			tag.contains("Blowing") ? tag.getInt("Blowing") : LIFTED, SavedNumbers.read(tag, "Blower", 0),
			SavedNumbers.read(tag, "BlowerBoost", 0));
	}
}
