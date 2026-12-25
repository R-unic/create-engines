package com.createengines.content.effects;

/**
 * When a cooling engine's metal ticks, and how loudly: pure, one per engine, asked once a game tick. As recorded
 * (docs/DESIGN.md), ticks are mostly faint with a loud one now and then, some 20 dB apart, and about a third of them are
 * answered within a few tenths of a second by a fainter one from the same joint, which did not let go all at once.
 */
final class CoolingTicks {

	/** The share of ticks that are answered, and the game ticks it takes at soonest and at most. */
	static final float ANSWERED = 0.35f;
	static final int SOONEST = 2;
	static final int LATEST = 6;
	/** The faintest tick's volume, the loudest being 1. */
	static final float FAINTEST = 0.12f;

	private int due;
	private float answer;
	private boolean answering;

	/**
	 * The volume of the tick to play now, 0 for none.
	 *
	 * @param chance of a fresh tick this game tick
	 * @param roll   0 to 1, whether it comes
	 * @param size   0 to 1, how loud it is
	 * @param again  0 to 1, whether it is answered, and when
	 */
	float next(double chance, double roll, float size, float again) {
		answering = false;
		if (due > 0 && --due == 0) {
			answering = true;
			return answer;
		}
		if (!(roll < chance))
			return 0;
		float volume = FAINTEST + (1 - FAINTEST) * size * size;
		if (due == 0 && again < ANSWERED) {
			float when = again / ANSWERED;
			due = SOONEST + Math.min(LATEST - SOONEST, (int) (when * (LATEST - SOONEST + 1)));
			answer = Math.max(0.06f, volume * (0.6f - 0.3f * when));
		}
		return volume;
	}

	/** Whether the tick just given answers the one before it, and so comes from the same place. */
	boolean answering() {
		return answering;
	}
}
