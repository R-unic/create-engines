package com.createengines.client;

import static com.createengines.client.ShowcaseRun.command;
import static com.createengines.client.ShowcaseRun.server;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

import com.createengines.CreateEngines;
import com.createengines.compat.sable.SableCompat;
import com.createengines.content.EngineNoteSound;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * A take of the film stage ({@code -PshowcaseSet=film -PfilmTake}): the set of {@link ShowcaseRunFilm} shot in motion with the
 * game's sound, by the list in {@code tools/trailer/film/take.txt}, for {@code tools/trailer/film_take.py} to record. What has
 * to happen on camera (the starter, the clutch, the train leaving) is left out of the set's own timetable and done by the shot
 * that shows it. Part of {@link ShowcaseRun}, and like it kept out of the jar.
 *
 * <p>{@code -PfilmTake=proof} plays the same take without a recording: the window is left as it is, nothing is heard, and a
 * picture is taken every {@link #PROOF_EVERY} seconds of each shot, to check the take before the screen is given up to it.
 */
final class ShowcaseRunFilmTake {

	private static final String LIST = "take.txt";
	/** Seconds the camera is already on its way before a shot's usable part, while the chunks round it are drawn. */
	private static final double LEAD = 1.5;
	/** Seconds it goes on after it, so a cut has something to take. */
	private static final double TAIL = 1.0;
	/** The film's tick at which the recorder is told to start, and seconds from then to the sync flash and to the first shot. */
	private static final int READY = 500;
	private static final double FLASH = 4;
	private static final double FIRST = 8;
	/** How far off an engine is still heard, in blocks. The shared engine voice has no fall-off of its own. */
	private static final double EARSHOT = 30;
	private static final double PROOF_EVERY = 1.5;

	/** Something done {@code at} seconds into a shot's usable part. */
	private record Action(double at, String what, Runnable run) {
	}

	/** A shot: the camera in the middle of it, and how far it moves and turns from its start to its end. */
	private static final class Take {
		String name;
		double seconds;
		ShowcaseRunFilm.Eye eye = ShowcaseRunFilm.Eye.STILL;
		double x, y, z, yaw, pitch, fov;
		double push, slide, rise, turn, tilt, lens, orbit;
		/** How far off the picture is sharp at the shot's start and end, in blocks; 0 for a shot that is sharp all through. */
		double focus, focusTo;
		double blur = ShowcaseRunFilmLens.BLUR;
		double from = -1, to = -1;
		final List<Consumer<ServerLevel>> cues = new ArrayList<>();
		final List<Action> actions = new ArrayList<>();
	}

	private static final List<Take> TAKES = new ArrayList<>();
	private static BlockPos engine;
	private static long ready;
	private static long shotStart;
	private static int shot = -1;
	private static int done;
	private static int pictured;
	private static boolean flashed;
	private static boolean over;
	private static long firstMillis;
	private static final List<String> LISTED = new ArrayList<>();
	private static volatile double[] camera;
	/** Where the vehicle a shot goes with is, as the server last had it. */
	private static volatile double[] vehicle;
	private static double[] followed;
	private static long followedAt;

	private ShowcaseRunFilmTake() {
	}

	static boolean wanted() {
		return Boolean.getBoolean(ShowcaseRun.PROPERTY + ".filmTake") || proof();
	}

	/** Whether the take is only being tried out: pictures, no recording. */
	static boolean proof() {
		return "proof".equals(System.getProperty(ShowcaseRun.PROPERTY + ".filmTake"));
	}

	static void read(Path folder) throws IOException {
		List<Consumer<ServerLevel>> cues = new ArrayList<>();
		for (String line : Files.readAllLines(folder.resolve(LIST))) {
			String text = line.split("#", 2)[0].trim();
			if (text.isEmpty())
				continue;
			String[] word = text.split("\\s+");
			switch (word[0]) {
			case "shot" -> {
				Take take = shot(word, text);
				take.cues.addAll(cues);
				cues.clear();
				TAKES.add(take);
			}
			case "at" -> {
				if (TAKES.isEmpty() || word.length < 3)
					throw new IllegalArgumentException("`at` follows its shot and names what is done: " + text);
				String what = text.split("\\s+", 3)[2];
				TAKES.get(TAKES.size() - 1).actions.add(new Action(Double.parseDouble(word[1]), what, action(what)));
			}
			default -> {
				Consumer<ServerLevel> cue = ShowcaseRunFilm.cueOf(word, text);
				if (cue == null)
					throw new IllegalArgumentException("not a line of the take: " + text);
				cues.add(cue);
			}
			}
		}
		if (TAKES.isEmpty())
			throw new IllegalStateException("the take has no shots");
	}

	private static Take shot(String[] word, String text) {
		if (word.length < 9)
			throw new IllegalArgumentException("shot <name> <seconds> <x> <y> <z> <yaw> <pitch> <fov> [option=value]: " + text);
		Take take = new Take();
		take.name = word[1];
		take.seconds = Double.parseDouble(word[2]);
		take.x = Double.parseDouble(word[3]);
		take.y = Double.parseDouble(word[4]);
		take.z = Double.parseDouble(word[5]);
		take.yaw = Double.parseDouble(word[6]);
		take.pitch = Double.parseDouble(word[7]);
		take.fov = Double.parseDouble(word[8]);
		for (int i = 9; i < word.length; i++) {
			String[] option = word[i].split("=", 2);
			String value = option.length > 1 ? option[1] : "";
			switch (option[0]) {
			case "eye" -> take.eye = ShowcaseRunFilm.Eye.valueOf(value.toUpperCase(Locale.ROOT));
			case "push" -> take.push = Double.parseDouble(value);
			case "slide" -> take.slide = Double.parseDouble(value);
			case "rise" -> take.rise = Double.parseDouble(value);
			case "turn" -> take.turn = Double.parseDouble(value);
			case "tilt" -> take.tilt = Double.parseDouble(value);
			case "lens" -> take.lens = Double.parseDouble(value);
			case "orbit" -> take.orbit = Double.parseDouble(value);
			case "blur" -> take.blur = Double.parseDouble(value);
			case "focus" -> {
				String[] pull = value.split(">");
				take.focus = Double.parseDouble(pull[0]);
				take.focusTo = pull.length > 1 ? Double.parseDouble(pull[1]) : take.focus;
			}
			case "time" -> {
				String[] sweep = value.split(">");
				take.from = Double.parseDouble(sweep[0]);
				take.to = sweep.length > 1 ? Double.parseDouble(sweep[1]) : take.from;
			}
			default -> throw new IllegalArgumentException("unknown option " + word[i] + ": " + text);
			}
		}
		if (take.orbit != 0 && take.focus <= 0)
			throw new IllegalArgumentException("an orbit goes round what is in focus, so it needs a focus=: " + text);
		return take;
	}

	/** What an `at` line does; the server does it. */
	private static Runnable action(String what) {
		String[] word = what.split("\\s+");
		String on = word.length > 1 ? word[1] : "";
		return switch (word[0]) {
		case "starter" -> () -> server(server -> ShowcaseRunFilmWater.starter(server.overworld(), engine, on.equals("on")));
		case "clutch" -> () -> server(server -> ShowcaseRunFilmWorks.engageClutch(server.overworld(), engine));
		case "gate" -> () -> server(server -> ShowcaseRunFilmWing.openGate(server.overworld(), engine));
		// The packed engines and the sleeper mill's are set down and cranked by hand, which takes some twenty seconds
		case "packs" -> () -> ShowcaseRunFilm.small(ShowcaseRunFilm.ticks() + 1);
		case "governor" -> () -> server(server -> ShowcaseRunFilmHero.turn(server.overworld(), engine, Integer.parseInt(on)));
		case "blow" -> () -> server(server -> ShowcaseRunFilmHero.blow(server.overworld(), engine, Integer.parseInt(on)));
		case "pack" -> () -> server(server -> ShowcaseRunFilmShop.slow(server.overworld(), engine, on.equals("slow")));
		case "blank" -> () -> server(server -> ShowcaseRunFilmShop.blank(server.overworld(), server.getPlayerList()
			.getPlayers()
			.get(0), engine));
		case "design" -> () -> ShowcaseRunFilmDesigner.design(engine);
		case "screen" -> () -> ShowcaseRunFilmDesigner.tab(Integer.parseInt(on));
		case "throttle" -> () -> ShowcaseRunFilmDesigner.slide(0, Integer.parseInt(on));
		case "load" -> () -> ShowcaseRunFilmDesigner.slide(1, Integer.parseInt(on));
		case "cat" -> () -> server(server -> ShowcaseRunFilmCast.watch(server.getPlayerList()
			.getPlayers()
			.get(0)));
		case "lift" -> () -> server(server -> ShowcaseRunFilmTruckDriver.lift(server.overworld(), engine));
		case "drive" -> () -> server(server -> ShowcaseRunFilmTruckDriver.drive(server.overworld(), on.equals("on")));
		case "donkey" -> on.equals("on")
			? () -> server(server -> ShowcaseRunFilmDonkey.engage(server.overworld(), engine, true))
			: ShowcaseRunFilmTake::assemble;
		case "leave" -> () -> server(server -> {
			ShowcaseRunFilmTrainDriver.obstacles(server.overworld(), engine);
			ShowcaseRunFilmTrainDriver.drive(Integer.parseInt(on));
		});
		default -> throw new IllegalArgumentException("nothing to do called " + what);
		};
	}

	/** The donkey's shaft is taken out, and the train is put together at its station, as the set's timetable does it. */
	private static void assemble() {
		int now = ShowcaseRunFilm.ticks();
		server(server -> ShowcaseRunFilmDonkey.engage(server.overworld(), engine, false));
		ShowcaseRunFilm.step(now + 20, () -> server(server -> {
			ShowcaseRunFilmDonkey.uncouple(server.overworld(), engine);
			ShowcaseRunFilmTrain.glue(server.overworld(), engine);
		}));
		ShowcaseRunFilm.step(now + 30, () -> server(server -> ShowcaseRunFilmTrainDriver.station(server.overworld(), engine)));
		ShowcaseRunFilm.step(now + 90, () -> server(server -> ShowcaseRunFilmTrainDriver.assemble(server.overworld(),
			server.getPlayerList()
				.getPlayers()
				.get(0),
			engine)));
	}

	/** Sets the take going once the set is built. */
	static void schedule(BlockPos corner) {
		engine = corner;
		ShowcaseRunFilm.step(READY - 60, () -> {
			// The corner may have been lowered to the ground since
			engine = ShowcaseRunFilm.corner();
			server(server -> look(server, pose(TAKES.get(0), -LEAD)));
		});
		ShowcaseRunFilm.step(READY, () -> {
			// tools/trailer/film_take.py starts its recording on this line
			CreateEngines.LOGGER.info("Showcase film ready");
			ready = System.nanoTime();
		});
		EngineNoteSound.hearOnly(ShowcaseRunFilmTake::inEarshot);
		NeoForge.EVENT_BUS.addListener(ShowcaseRunFilmTake::onRenderFrame);
		NeoForge.EVENT_BUS.addListener(ShowcaseRunFilmDesigner::draw);
		// Create draws a block's value box when the crosshair is on it, and a flying camera's crosshair lands on many
		NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, ClientTickEvent.Pre.class, event -> lookAtNothing());
		NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, ClientTickEvent.Post.class, event -> lookAtNothing());
	}

	private static void lookAtNothing() {
		if (ready != 0)
			Minecraft.getInstance().hitResult = BlockHitResult.miss(Vec3.ZERO, Direction.UP, BlockPos.ZERO);
	}

	private static boolean inEarshot(BlockPos at) {
		double[] eye = camera;
		Minecraft minecraft = Minecraft.getInstance();
		if (eye == null || minecraft.level == null)
			return true;
		// An engine of a vehicle stands in Sable's plot, far off: where its structure is now is what counts
		Vec3 world = SableCompat.worldPosition(minecraft.level, at);
		return world.distanceToSqr(eye[0], eye[1], eye[2]) < EARSHOT * EARSHOT;
	}

	/** Once a tick of the film: the server is kept by the camera, and told what time of day it is in a shot that sweeps it. */
	static void tick() {
		if (shot < 0 || over)
			return;
		Take take = TAKES.get(shot);
		double[] pose = camera;
		if (take.eye == ShowcaseRunFilm.Eye.CHASE || take.eye == ShowcaseRunFilm.Eye.FOLLOW)
			server(server -> vehicle = take.eye == ShowcaseRunFilm.Eye.CHASE ? ShowcaseRunFilmTrainDriver.position()
				: ShowcaseRunFilmTruckDriver.position());
		if (ShowcaseRunFilm.ticks() % 5 == 0) {
			if (pose != null)
				server(server -> look(server, pose));
			server(server -> ShowcaseRunFilmTrainDriver.watch(engine));
		}
		if (take.from >= 0 && take.from != take.to) {
			long time = timeOf(take, seconds(shotStart) - LEAD);
			server(server -> command(server, "time set " + time));
		}
	}

	/** The time of day {@code t} seconds into a shot's usable part. Past 24000 it is the next day's: the clouds drift by it, and would jump back. */
	private static long timeOf(Take take, double t) {
		if (take.from < 0)
			return ShowcaseRunFilm.time();
		return Math.round(take.from + (take.to - take.from) * Math.min(1, Math.max(0, t / take.seconds)));
	}

	private static void look(MinecraftServer server, double[] pose) {
		command(server, String.format(Locale.ROOT, "tp @a %.2f %.2f %.2f %.1f %.1f", pose[0], pose[1] - 1.62, pose[2], pose[3],
			pose[4]));
	}

	private static double seconds(long since) {
		return (System.nanoTime() - since) / 1e9;
	}

	/** Where the camera is {@code t} seconds into a shot's usable part, as {x, eyeY, z, yaw, pitch, fov}. */
	private static double[] pose(Take take, double t) {
		double k = t / take.seconds - 0.5;
		double[] from = {engine.getX(), engine.getY(), engine.getZ()};
		double[] moving = take.eye == ShowcaseRunFilm.Eye.CHASE || take.eye == ShowcaseRunFilm.Eye.FOLLOW ? follow() : null;
		if (moving != null)
			from = moving;
		double yaw = Math.toRadians(take.yaw + take.orbit * k);
		double pitch = Math.toRadians(take.pitch);
		double push = take.push * k;
		double slide = take.slide * k;
		// Round the point in focus: back along the new line of sight as far as the old one went to it
		double round = take.focus * Math.cos(pitch);
		double swingX = round * (Math.sin(yaw) - Math.sin(Math.toRadians(take.yaw)));
		double swingZ = round * (Math.cos(Math.toRadians(take.yaw)) - Math.cos(yaw));
		return new double[] {from[0] + take.x + swingX - Math.sin(yaw) * Math.cos(pitch) * push - Math.cos(yaw) * slide,
			from[1] + take.y - Math.sin(pitch) * push + take.rise * k,
			from[2] + take.z + swingZ + Math.cos(yaw) * Math.cos(pitch) * push - Math.sin(yaw) * slide,
			take.yaw + (take.turn + take.orbit) * k,
			take.pitch + take.tilt * k, take.fov + take.lens * k};
	}

	/** The vehicle's place eased from tick to tick, so a camera going with it does not step. */
	private static double[] follow() {
		double[] now = vehicle;
		if (now == null)
			return null;
		long time = System.nanoTime();
		if (followed == null)
			followed = now.clone();
		double ease = 1 - Math.exp(-(time - followedAt) / 1e9 / 0.12);
		followedAt = time;
		for (int i = 0; i < 3; i++)
			followed[i] += (now[i] - followed[i]) * Math.min(1, ease);
		return followed;
	}

	private static void onRenderFrame(RenderFrameEvent.Pre event) {
		Minecraft minecraft = Minecraft.getInstance();
		LocalPlayer player = minecraft.player;
		if (ready == 0 || over || player == null)
			return;
		minecraft.getToasts()
			.clear();
		minecraft.gui.getChat()
			.clearMessages(false);
		double since = seconds(ready);
		if (!proof() && !flashed && since >= FLASH && minecraft.screen == null) {
			flashed = true;
			minecraft.setScreen(new ShowcaseRunCamera.SyncFlash());
		}
		if (since < FIRST)
			return;
		if (shot < 0 || seconds(shotStart) >= LEAD + TAKES.get(shot).seconds + TAIL) {
			if (!next(minecraft))
				return;
		}
		Take take = TAKES.get(shot);
		double t = seconds(shotStart) - LEAD;
		while (done < take.actions.size() && t >= take.actions.get(done).at()) {
			Action action = take.actions.get(done++);
			CreateEngines.LOGGER.info("Showcase film {}: {}", take.name, action.what());
			action.run()
				.run();
		}
		if (take.eye == ShowcaseRunFilm.Eye.SCREEN)
			ShowcaseRunFilmDesigner.frame();
		if (proof() && pictured * PROOF_EVERY < take.seconds && t >= pictured * PROOF_EVERY)
			ShowcaseRun.shot(String.format(Locale.ROOT, "film_proof_%02d_%s_%02d", shot + 1, take.name, pictured++));
		double[] pose = pose(take, t);
		camera = pose;
		// The server tells the time only once a second, and the sun would jump along with it
		minecraft.level.setDayTime(timeOf(take, t));
		ShowcaseRunFilm.fov = pose[5];
		double along = Math.min(1, Math.max(0, t / take.seconds));
		ShowcaseRunFilmLens.set(take.focus + (take.focusTo - take.focus) * along, take.blur);
		if (t >= 0 && t <= take.seconds)
			ShowcaseRunFilmLens.frame();
		double feet = pose[1] - 1.62;
		player.setPos(pose[0], feet, pose[2]);
		player.xo = player.xOld = pose[0];
		player.yo = player.yOld = feet;
		player.zo = player.zOld = pose[2];
		player.setDeltaMovement(0, 0, 0);
		player.setYRot((float) pose[3]);
		player.setXRot((float) pose[4]);
		player.yRotO = (float) pose[3];
		player.xRotO = (float) pose[4];
	}

	/** Cuts to the next shot, or ends the take after the last. */
	private static boolean next(Minecraft minecraft) {
		if (shot >= 0)
			ShowcaseRunFilmLens.report(TAKES.get(shot).name);
		if (shot >= 0 && TAKES.get(shot).eye == ShowcaseRunFilm.Eye.SCREEN) {
			ShowcaseRunFilmDesigner.away();
			minecraft.player.closeContainer();
			server(server -> ShowcaseRunFilmShop.restore(server.overworld(), server.getPlayerList()
				.getPlayers()
				.get(0), engine));
		}
		if (++shot >= TAKES.size()) {
			over = true;
			finish(minecraft);
			return false;
		}
		Take take = TAKES.get(shot);
		TAKES.get(shot).actions.sort((a, b) -> Double.compare(a.at(), b.at()));
		done = 0;
		pictured = 0;
		shotStart = System.nanoTime();
		long usable = System.currentTimeMillis() + Math.round(LEAD * 1000);
		if (shot == 0)
			firstMillis = usable;
		double start = (usable - firstMillis) / 1000.0;
		LISTED.add(String.format(Locale.ROOT, "  {\"name\": \"%s\", \"start\": %.2f, \"end\": %.2f}", take.name, start,
			start + take.seconds));
		vehicle = null;
		followed = null;
		ShowcaseRunFilm.cutNow();
		CreateEngines.LOGGER.info("Showcase film shot {} {}", shot + 1, take.name);
		server(server -> {
			for (Consumer<ServerLevel> cue : take.cues)
				cue.accept(server.overworld());
			command(server, "time set " + timeOf(take, 0));
			if (take.eye == ShowcaseRunFilm.Eye.CHASE)
				vehicle = ShowcaseRunFilmTrainDriver.position();
			else if (take.eye == ShowcaseRunFilm.Eye.FOLLOW)
				vehicle = ShowcaseRunFilmTruckDriver.position();
			look(server, pose(take, -LEAD));
			if (take.eye == ShowcaseRunFilm.Eye.SCREEN)
				ShowcaseRunFilmShop.open(server.overworld(), server.getPlayerList()
					.getPlayers()
					.get(0), engine);
			ShowcaseRunFilm.report(server.overworld());
		});
		return true;
	}

	private static void finish(Minecraft minecraft) {
		double total = (System.currentTimeMillis() - firstMillis) / 1000.0;
		String json = String.format(Locale.ROOT, "{\"startEpochMs\": %d, \"shots\": [%n%s%n], \"total\": %.2f}%n", firstMillis,
			String.join(",\n", LISTED), total);
		try {
			Files.writeString(minecraft.gameDirectory.toPath()
				.resolve("film_shots.json"), json);
		} catch (IOException e) {
			CreateEngines.LOGGER.warn("Showcase: could not write the film's shot list", e);
		}
		CreateEngines.LOGGER.info("Showcase after the film");
		ShowcaseRunFilm.step(ShowcaseRunFilm.ticks() + 60, minecraft::stop);
	}
}
