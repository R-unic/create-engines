package com.createengines.client;

import java.util.Locale;

import com.createengines.CreateEngines;

import net.minecraft.client.Minecraft;

/**
 * The film camera's lens: what is as far off as the focus is sharp, and what lies before and behind it softens. The shader pack
 * has one focus for a whole run, so gradle/film.gradle has the film's copy of it read the focus from the game's brightness
 * setting instead, which a shot may change on every frame; the pack's own use of that setting is held at its brightest there.
 * Also how evenly the frames of each shot came, for the log. Part of {@link ShowcaseRunFilm}.
 */
final class ShowcaseRunFilmLens {

	/** How strongly a shot's background softens when it does not say. */
	static final double BLUR = 0.1;
	/** The setting holds eighths of a block of focus in its steps, and the strength between two of them. As in gradle/film.gradle. */
	private static final double STEPS = 1024;
	private static final double EIGHTHS = 8;
	/** Sharp all through: the last step, with no strength. */
	private static final double OPEN = 1;

	private static long first;
	private static long last;
	private static long longest;
	private static int frames;

	private ShowcaseRunFilmLens() {
	}

	/** What the brightness setting has to be for a focus so many blocks off. */
	static double setting(double focus, double blur) {
		if (focus <= 0 || blur <= 0)
			return OPEN;
		double step = Math.min(STEPS - 1, Math.max(1, Math.round(focus * EIGHTHS)));
		return (step + Math.min(0.95, blur)) / STEPS;
	}

	static void set(double focus, double blur) {
		Minecraft.getInstance().options.gamma()
			.set(setting(focus, blur));
	}

	static void frame() {
		long now = System.nanoTime();
		if (frames++ == 0)
			first = now;
		else
			longest = Math.max(longest, now - last);
		last = now;
	}

	/** How many frames a second the shot had, and the longest it stood still: a take that stuttered shows here. */
	static void report(String shot) {
		if (frames > 1)
			CreateEngines.LOGGER.info("Showcase film frames {}: {} a second, the longest {} ms", shot,
				String.format(Locale.ROOT, "%.0f", (frames - 1) * 1e9 / (last - first)), longest / 1_000_000);
		frames = 0;
		longest = 0;
	}
}
