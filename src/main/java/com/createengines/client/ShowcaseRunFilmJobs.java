package com.createengines.client;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/**
 * The jobs the film's people do, read from {@code tools/trailer/film/jobs.txt}, which says what each word means. Part of
 * {@link ShowcaseRunFilm}.
 */
final class ShowcaseRunFilmJobs {

	enum Kind {
		SET, HOLD, GO, LOOK, SNEAK, HOP, WAIT, WATCH, DIG, PUT, USE, TEND, TOSS, FILL, TAKE, CLIMB, DESCEND, LOAD, PRESS
	}

	/** One thing done. {@code y} is NaN for the top of the ground, {@code text} an item, a block or a creature, {@code count} times or ticks. */
	record Step(Kind kind, double x, double y, double z, String text, String side, int count) {

		/** The block it is done to: the topmost one of a column, or the free place on it for something that is put there. */
		BlockPos cell(ServerLevel level, BlockPos corner) {
			int up = Double.isNaN(y) ? ShowcaseRunFilmYard.top(level, corner, (int) Math.floor(x), (int) Math.floor(z)) - (kind == Kind.PUT || kind == Kind.SET ? 0 : 1)
				: (int) Math.floor(y);
			return corner.offset((int) Math.floor(x), up, (int) Math.floor(z));
		}

		/** Whether a block is put down, on the ground or on the truck. */
		boolean puts() {
			return kind == Kind.PUT || kind == Kind.LOAD;
		}

		/** What is in hand for it: a thing for the truck is named as a block, with its state. */
		String item() {
			return kind == Kind.LOAD ? text.split("\\[", 2)[0] : text;
		}

		/** Whether that is a sheet, which carries on from the next one when it is clicked on that. */
		boolean panel() {
			return kind == Kind.LOAD && item().equals("create:copycat_panel");
		}

		/** The side of the place that it is put against, or null for any. */
		Direction against() {
			return side == null ? null : Direction.byName(side);
		}

		Vec3 point(BlockPos corner) {
			return new Vec3(corner.getX() + x, corner.getY() + y, corner.getZ() + z);
		}
	}

	/** Where somebody stands to begin with, and what they do from there. */
	record Job(String name, double x, double y, double z, float yaw, List<Step> steps) {
	}

	private static final Map<String, Job> JOBS = new HashMap<>();

	private ShowcaseRunFilmJobs() {
	}

	static void read(Path file) throws IOException {
		List<Step> steps = null;
		for (String line : Files.readAllLines(file)) {
			String text = line.split("#", 2)[0].trim();
			if (text.isEmpty())
				continue;
			String[] word = text.split("\\s+");
			try {
				if (word[0].equals("job")) {
					steps = new ArrayList<>();
					JOBS.put(word[1], new Job(word[1], number(word[2]), number(word[3]), number(word[4]), (float) number(word[5]), steps));
				} else
					steps.add(step(Kind.valueOf(word[0].toUpperCase(Locale.ROOT)), word));
			} catch (RuntimeException e) {
				throw new IllegalArgumentException("not a line of the jobs: " + text, e);
			}
		}
	}

	static Job job(String name) {
		Job job = JOBS.get(name);
		if (job == null)
			throw new IllegalArgumentException("there is no job " + name);
		return job;
	}

	private static double number(String word) {
		return word.equals("~") ? Double.NaN : Double.parseDouble(word);
	}

	private static Step step(Kind kind, String[] word) {
		return switch (kind) {
		case HOLD, TEND -> new Step(kind, 0, 0, 0, word[1], null, count(word, 2, 1));
		case HOP -> new Step(kind, 0, 0, 0, null, null, 1);
		case WAIT, WATCH -> new Step(kind, 0, 0, 0, null, null, count(word, 1, 40));
		case GO -> new Step(kind, number(word[1]), 0, number(word[2]), null, null, 1);
		case LOOK, SNEAK, DIG, USE -> at(kind, word, null, null, count(word, 4, kind == Kind.DIG || kind == Kind.USE ? 1 : 30));
		case SET, TOSS, PRESS -> at(kind, word, word[4], null, 1);
		case PUT, LOAD -> at(kind, word, word[4], word.length > 5 ? word[5] : null, 1);
		case FILL, TAKE, CLIMB -> at(kind, word, word[4], null, count(word, 5, 1));
		case DESCEND -> at(kind, word, null, null, count(word, 4, 1));
		};
	}

	private static Step at(Kind kind, String[] word, String text, String side, int count) {
		return new Step(kind, number(word[1]), number(word[2]), number(word[3]), text, side, count);
	}

	private static int count(String[] word, int at, int otherwise) {
		return word.length > at ? Integer.parseInt(word[at]) : otherwise;
	}
}
