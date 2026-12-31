package com.createengines.client;

import static com.createengines.client.ShowcaseRun.command;
import static com.createengines.client.ShowcaseRun.server;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;
import java.util.function.Consumer;
import java.util.stream.Stream;

import com.createengines.CreateEngines;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * The film stage ({@code -PshowcaseSet=film}): opens the place {@code tools/trailer/film/stage.txt} names (a copy of a save, or
 * natural terrain), sets schematics into it, stands the hero engine and the works it drives in it
 * ({@link ShowcaseRunFilmWorks}) and photographs it. The scene is in {@code docs/TRAILER-SCENE.md}. Part of {@link ShowcaseRun},
 * and like it kept out of the jar.
 */
final class ShowcaseRunFilm {

	private static final String STAGE = "tools/trailer/film/stage.txt";
	/** Ticks a shot takes: the camera is there from the first, the chunks round it are drawn, the picture is taken. */
	private static final int STILL = 60;
	/** Ticks between two pictures of a burst, which shows how somebody moves. */
	private static final int BURST = 5;
	/** How long the truck drives, which takes it across the yard. */
	private static final int DRIVE = 110;

	record Place(Path file, BlockPos at, Rotation rotation) {
	}

	/**
	 * A picture, taken so many ticks after the one before. The eye of one that is taken beside something that moves is
	 * counted from that, and not from the engine's corner.
	 */
	record Still(String name, int after, int burst, Eye eye, double x, double y, double z, float yaw, float pitch, double fov, int time) {
	}

	/** Where a picture is taken from: a fixed place, beside the locomotive or the truck, or over the Benchtop Designer's open screen. */
	enum Eye {
		STILL, CHASE, FOLLOW, SCREEN
	}

	private static final List<ShowcaseRun.Step> STEPS = new ArrayList<>();
	private static final List<Place> PLACES = new ArrayList<>();
	private static final List<Still> STILLS = new ArrayList<>();
	/** What is done after the picture before the still of that number: somebody is put to a job, a cover comes off. */
	private static final Map<Integer, List<Consumer<ServerLevel>>> CUES = new HashMap<>();
	/** How many of the stills are taken before the train leaves; all of them if it never does. */
	private static int leavesAfter = Integer.MAX_VALUE;
	/** The same for the truck. */
	private static int drivesAfter = Integer.MAX_VALUE;
	/** How far the driver's lever is moved, of fifteen notches. */
	private static int trainPower;
	private static Path folder;
	private static Path save;
	private static long seed;
	private static int scout;
	private static BlockPos engine;
	private static boolean onGround;
	private static boolean footing;
	/** Whether the works get a roof, a railway and a train of the harness's own, for a place where no building stands round them. */
	static boolean hall;
	private static int time = 2500;
	static volatile double fov;
	private static boolean worldRequested;
	private static int ticks = -1;
	/** When the camera last cut to another shot. */
	private static int cut = -1;
	/** The server's tick at the film's last one. */
	private static int serverTick = -1;

	private ShowcaseRunFilm() {
	}

	/** Whether this run is the film stage, which then has the whole run to itself. */
	static boolean takesOver() {
		if (!"film".equals(System.getProperty(ShowcaseRun.PROPERTY + ".set")))
			return false;
		try {
			read();
		} catch (IOException | RuntimeException e) {
			throw new IllegalStateException("The film stage could not be read (" + STAGE + ")", e);
		}
		if (ShowcaseRunFilmTake.wanted())
			try {
				ShowcaseRunFilmTake.read(folder);
			} catch (IOException | RuntimeException e) {
				throw new IllegalStateException("The film's take could not be read", e);
			}
		schedule();
		ShowcaseRunFilmActor.register();
		NeoForge.EVENT_BUS.addListener(ShowcaseRunFilm::onClientTick);
		NeoForge.EVENT_BUS.addListener(ShowcaseRunFilm::onFov);
		return true;
	}

	private static void read() throws IOException {
		Path root = Path.of("")
			.toAbsolutePath();
		while (root != null && !Files.isRegularFile(root.resolve(STAGE)))
			root = root.getParent();
		if (root == null)
			throw new IOException("no " + STAGE + " above the game folder");
		folder = root.resolve(STAGE)
			.getParent();
		ShowcaseRunFilmJobs.read(folder.resolve("jobs.txt"));
		int wait = 0;
		int burst = 0;
		for (String line : Files.readAllLines(root.resolve(STAGE))) {
			String text = line.split("#", 2)[0].trim();
			if (text.isEmpty())
				continue;
			String[] word = text.split("\\s+");
			switch (word[0]) {
			case "world" -> {
				if (word[1].equals("natural"))
					seed = Long.parseLong(word[2]);
				else
					// A save's name may have spaces in it
					save = folder.resolve(text.substring("world".length())
						.trim());
			}
			case "scout" -> scout = Integer.parseInt(word[1]);
			case "engine" -> {
				onGround = word[2].equals("ground");
				engine = new BlockPos(Integer.parseInt(word[1]), onGround ? 0 : Integer.parseInt(word[2]), Integer.parseInt(word[3]));
			}
			case "footing" -> footing = true;
			case "hall" -> hall = true;
			case "time" -> time = Integer.parseInt(word[1]);
			case "place" -> PLACES.add(new Place(folder.resolve(word[1]),
				new BlockPos(Integer.parseInt(word[2]), Integer.parseInt(word[3]), Integer.parseInt(word[4])),
				switch (word.length > 5 ? word[5] : "0") {
				case "0" -> Rotation.NONE;
				case "90" -> Rotation.CLOCKWISE_90;
				case "180" -> Rotation.CLOCKWISE_180;
				case "270" -> Rotation.COUNTERCLOCKWISE_90;
				default -> throw new IllegalArgumentException("a turn of " + word[5] + ": " + text);
				}));
			case "leave" -> {
				leavesAfter = STILLS.size();
				trainPower = Integer.parseInt(word[1]);
			}
			case "drive" -> drivesAfter = STILLS.size();
			case "mark", "work", "open", "shut" -> {
				Consumer<ServerLevel> cue = cueOf(word, text);
				cue(cue);
			}
			case "wait" -> wait = Integer.parseInt(word[1]);
			case "burst" -> burst = Integer.parseInt(word[1]);
			case "still", "chase", "follow", "screen" -> {
				STILLS.add(new Still(word[1], STILL + wait, burst, Eye.valueOf(word[0].toUpperCase(Locale.ROOT)), Double.parseDouble(word[2]), Double.parseDouble(word[3]),
				Double.parseDouble(word[4]), Float.parseFloat(word[5]), Float.parseFloat(word[6]),
				word.length > 7 ? Double.parseDouble(word[7]) : 60, word.length > 8 ? Integer.parseInt(word[8]) : -1));
				wait = 0;
				burst = 0;
			}
			default -> throw new IllegalArgumentException("not a line of the stage: " + text);
			}
		}
	}

	/** What a `mark`, `work`, `open` or `shut` line does, or null for a line that is none of these. */
	static Consumer<ServerLevel> cueOf(String[] word, String text) {
		switch (word[0]) {
		case "mark" -> {
			ShowcaseRunFilmCast.Mark mark = ShowcaseRunFilmCast.read(word);
			return level -> ShowcaseRunFilmCast.send(level, engine, mark);
		}
		case "work" -> {
			ShowcaseRunFilmJobs.Job job = ShowcaseRunFilmJobs.job(word[2]);
			int done = word.length > 3 ? Integer.parseInt(word[3]) : 0;
			return level -> ShowcaseRunFilmCast.work(level, engine, word[1], job, done);
		}
		case "open", "shut" -> {
			boolean on = word[0].equals("shut");
			return switch (word[1]) {
			case "truck" -> level -> {
				if (hall && ShowcaseRunFilmTruck.present())
					ShowcaseRunFilmTruckDriver.bonnet(level, on);
			};
			case "locomotive" -> level -> {
				if (hall && ShowcaseRunFilmTrain.present())
					ShowcaseRunFilmTrainDriver.hatches(level, on);
			};
			default -> throw new IllegalArgumentException("nothing that opens: " + text);
			};
		}
		default -> {
			return null;
		}
		}
	}

	static BlockPos corner() {
		return engine;
	}

	static int ticks() {
		return ticks;
	}

	static int time() {
		return time;
	}

	static void cutNow() {
		cut = ticks;
	}

	/** Whether the camera cuts just now, which is when somebody may be moved without being seen to be. */
	static boolean cutting() {
		return ticks - cut <= 3;
	}

	/** Where the stage is read from. */
	static Path folder() {
		return folder;
	}

	/** Something for the server to do before the still that is read next. */
	private static void cue(Consumer<ServerLevel> action) {
		CUES.computeIfAbsent(STILLS.size(), still -> new ArrayList<>())
			.add(action);
	}

	static void step(int tick, Runnable action) {
		STEPS.add(new ShowcaseRun.Step(tick, action));
	}

	private static void schedule() {
		step(20, () -> {
			Minecraft.getInstance().options.hideGui = true;
			if (ShowcaseRunFilmTake.wanted() && !ShowcaseRunFilmTake.proof()) {
				// The take is recorded off the whole screen, and a window of 1920x1080 does not fit on one
				if (!Minecraft.getInstance()
					.getWindow()
					.isFullscreen())
					Minecraft.getInstance()
						.getWindow()
						.toggleFullScreen();
			} else
				// Pictures only, so the machine it runs on is left quiet
				Minecraft.getInstance().options.getSoundSourceOptionInstance(SoundSource.MASTER)
					.set(0.0);
			server(server -> {
				for (String rule : new String[] {"sendCommandFeedback false", "doDaylightCycle false", "doWeatherCycle false",
					"doMobSpawning false", "announceAdvancements false", "randomTickSpeed 0"})
					command(server, "gamerule " + rule);
				command(server, "weather clear");
				command(server, "time set " + time);
				command(server, "gamemode spectator @a");
			});
		});
		if (scout > 0) {
			step(40, () -> server(server -> ShowcaseRunFilmScout.look(server.overworld(), scout)));
			step(60, ShowcaseRunFilm::photographScouted);
			return;
		}
		if (engine == null)
			throw new IllegalStateException("the stage has no `engine` line");
		step(30, () -> server(server -> {
			ServerLevel level = server.overworld();
			command(server, String.format(Locale.ROOT, "tp @a %d %d %d", engine.getX(), onGround ? 200 : engine.getY() + 20,
				engine.getZ()));
			if (onGround)
				engine = engine.atY(ShowcaseRunFilmYard.ground(level, engine.getX(), engine.getZ()));
			CreateEngines.LOGGER.info("Film: the engine's corner is at {}", engine);
		}));
		step(160, () -> server(server -> {
			// First, or it would level what the schematics put there
			if (footing)
				ShowcaseRunFilmYard.ground(server.overworld(), engine);
			for (Place place : PLACES)
				place(server.overworld(), place);
		}));
		step(200, () -> server(server -> ShowcaseRunFilmWorks.build(server.overworld(), server.getPlayerList()
			.getPlayers()
			.get(0), engine)));
		// What the building shook loose: flowers and cane, which would lie about on the water
		step(260, () -> server(server -> command(server, "kill @e[type=item]")));
		step(300, () -> server(server -> {
			ShowcaseRunFilmWorks.time(server.overworld(), engine);
			ShowcaseRunFilmTrain.ready(server.overworld(), engine);
			if (hall)
				ShowcaseRunFilmPacks.time(server.overworld(), engine);
		}));
		if (ShowcaseRunFilmTake.wanted()) {
			// What starts on camera is left to the shot that shows it
			if (hall)
				step(340, () -> server(server -> ShowcaseRunFilmAnimals.release(server.overworld(), engine)));
			ShowcaseRunFilmTake.schedule(engine);
			return;
		}
		if (hall)
			small(310);
		// The wheel cranks the hero on its own diesel; the works are let in when it runs
		step(420, () -> server(server -> ShowcaseRunFilmWater.starter(server.overworld(), engine, true)));
		step(680, () -> server(server -> ShowcaseRunFilmWater.starter(server.overworld(), engine, false)));
		step(740, () -> server(server -> ShowcaseRunFilmWorks.engageClutch(server.overworld(), engine)));
		step(800, () -> server(server -> ShowcaseRunFilmWing.openGate(server.overworld(), engine)));
		int first = 1600;
		int leave = first + ticksOf(leavesAfter);
		int end = first + 60 + ticksOf(STILLS.size());
		if (hall && ShowcaseRunFilmTruck.present())
			truck(first + ticksOf(drivesAfter), end);
		if (hall && ShowcaseRunFilmTrain.present())
			train(leave, end);
		for (int tick : new int[] {410, 500, 560, 620, 670, 730, 790, 900, 1000, 1200, 1500, 1900, leave - 1, end - 20})
			step(tick, () -> server(server -> report(server.overworld())));
		if (hall)
			step(1200, () -> server(server -> ShowcaseRunFilmAnimals.release(server.overworld(), engine)));
		int tick = first;
		for (int i = 0; i < STILLS.size(); i++) {
			still(STILLS.get(i), CUES.getOrDefault(i, List.of()), tick);
			tick += STILLS.get(i)
				.after();
		}
		step(end, () -> Minecraft.getInstance()
			.stop());
	}

	/** Each machine's line in the log, so one that has stopped working shows without looking at a picture. */
	static void report(ServerLevel level) {
		ShowcaseRunFilmWorks.report(level, engine);
		ShowcaseRunFilmCast.report(engine);
		ShowcaseRunFilmAnimals.report();
		if (!hall)
			return;
		ShowcaseRunFilmTrainEngine.report(level, engine);
		ShowcaseRunFilmDonkey.report(level);
		ShowcaseRunFilmShop.report(level, engine);
		ShowcaseRunFilmSawmill.report(level, engine);
		if (ShowcaseRunFilmTruck.present())
			ShowcaseRunFilmTruckDriver.report(engine);
	}

	private static int ticksOf(int stills) {
		return STILLS.stream()
			.limit(stills)
			.mapToInt(Still::after)
			.sum();
	}

	/** The packed engines are set down where they work, and they and the sleeper mill's are cranked by hand until they catch. */
	static void small(int from) {
		step(from, () -> server(server -> {
			ShowcaseRunFilmPacks.take(server.overworld(), engine);
			ShowcaseRunFilmShop.fit(server.overworld(), engine);
			ShowcaseRunFilmTruck.build(server.overworld(), engine);
			ShowcaseRunFilmDonkey.build(server.overworld(), engine);
		}));
		// Pistons and pipes shaken out of the full-size engines as they were cleared away
		step(from + 10, () -> server(server -> command(server, "kill @e[type=item]")));
		step(from + 20, () -> server(server -> {
			ShowcaseRunFilmShop.prime(server.overworld());
			ShowcaseRunFilmTruck.prime(server.overworld(), engine);
			ShowcaseRunFilmDonkey.prime(server.overworld());
		}));
		for (int tick = from + 30; tick < from + 390; tick += 5)
			step(tick, () -> server(server -> {
				ShowcaseRunFilmShop.crank(server.overworld(), engine);
				ShowcaseRunFilmSawmill.crank(server.overworld(), engine);
				ShowcaseRunFilmTruck.crank(server.overworld(), engine);
				ShowcaseRunFilmDonkey.crank(server.overworld(), engine);
			}));
	}

	/** The truck is lifted on to its wheels with its engine running, and drives off when its clutch is let in. */
	private static void truck(int drive, int end) {
		step(760, () -> server(server -> ShowcaseRunFilmTruckDriver.lift(server.overworld(), engine)));
		step(drive, () -> server(server -> ShowcaseRunFilmTruckDriver.drive(server.overworld(), true)));
		// Out again before the levelled ground ends
		step(drive + DRIVE, () -> server(server -> ShowcaseRunFilmTruckDriver.drive(server.overworld(), false)));
		for (int tick = 770; tick < end; tick += tick < drive - 200 ? 200 : 20)
			step(tick, () -> server(server -> ShowcaseRunFilmTruckDriver.report(engine)));
	}

	/**
	 * The dock's donkey engine turns the locomotive's until it fires, and its shaft is taken away; the train is put together at its
	 * station, fills at the dock, and leaves between two stills.
	 */
	private static void train(int leave, int end) {
		step(820, () -> server(server -> ShowcaseRunFilmDonkey.engage(server.overworld(), engine, true)));
		step(1080, () -> server(server -> ShowcaseRunFilmDonkey.engage(server.overworld(), engine, false)));
		step(1100, () -> server(server -> {
			ShowcaseRunFilmDonkey.uncouple(server.overworld(), engine);
			ShowcaseRunFilmTrain.glue(server.overworld(), engine);
		}));
		step(1110, () -> server(server -> ShowcaseRunFilmTrainDriver.station(server.overworld(), engine)));
		step(1170, () -> server(server -> ShowcaseRunFilmTrainDriver.assemble(server.overworld(), server.getPlayerList()
			.getPlayers()
			.get(0), engine)));
		step(leave, () -> server(server -> {
			ShowcaseRunFilmTrainDriver.obstacles(server.overworld(), engine);
			ShowcaseRunFilmTrainDriver.drive(trainPower);
		}));
		for (int tick = 1190; tick < end; tick += tick < leave ? 200 : 20)
			step(tick, () -> server(server -> ShowcaseRunFilmTrainDriver.report(server.overworld(), engine)));
		for (int tick = leave; tick < end; tick += 5)
			step(tick, () -> server(server -> ShowcaseRunFilmTrainDriver.watch(engine)));
	}

	private static void look(MinecraftServer server, Still still) {
		double[] from = {engine.getX(), engine.getY(), engine.getZ()};
		double[] moving = still.eye() == Eye.CHASE && ShowcaseRunFilmTrain.present() ? ShowcaseRunFilmTrainDriver.position()
			: still.eye() == Eye.FOLLOW && ShowcaseRunFilmTruck.present() ? ShowcaseRunFilmTruckDriver.position() : null;
		if (moving != null)
			from = moving;
		command(server, String.format(Locale.ROOT, "tp @a %.2f %.2f %.2f %.1f %.1f", from[0] + still.x(), from[1] + still.y() - 1.62,
			from[2] + still.z(), still.yaw(), still.pitch()));
	}

	/**
	 * A shot. It begins with a cut, in which everybody is put in their place and then the camera, all in one go: whoever is not on foot
	 * is never seen on the way. The picture is its last.
	 */
	private static void still(Still still, List<Consumer<ServerLevel>> cues, int tick) {
		int picture = tick + still.after() - 10;
		step(tick, () -> {
			cut = tick;
			fov = still.fov();
			server(server -> {
				for (Consumer<ServerLevel> cue : cues)
					cue.accept(server.overworld());
				command(server, "time set " + (still.time() < 0 ? time : still.time()));
				look(server, still);
			});
		});
		// The last look is a few ticks before the picture, so the client has drawn it from there
		if (still.eye() == Eye.SCREEN) {
			step(tick + 5, () -> server(server -> ShowcaseRunFilmShop.open(server.overworld(), server.getPlayerList()
				.getPlayers()
				.get(0), engine)));
			step(picture + 5, () -> Minecraft.getInstance().player.closeContainer());
		}
		if (still.eye() == Eye.CHASE || still.eye() == Eye.FOLLOW)
			for (int again = tick + 2; again < picture; again += 2)
				step(again, () -> server(server -> look(server, still)));
		step(picture, () -> ShowcaseRun.shot("film_" + still.name()));
		for (int i = 1; i <= still.burst(); i++) {
			String frame = String.format(Locale.ROOT, "film_%s_%02d", still.name(), still.burst() - i);
			step(picture - i * BURST, () -> ShowcaseRun.shot(frame));
		}
	}

	/** Two pictures of each place the scout chose, from the air and from where a camera would stand; then the run ends. */
	private static void photographScouted() {
		int tick = ticks + 20;
		int index = 0;
		// The run may still be looking on the server's thread: its list is only read once it is whole
		if (ShowcaseRunFilmScout.sites == null) {
			step(ticks + 20, ShowcaseRunFilm::photographScouted);
			return;
		}
		for (ShowcaseRunFilmScout.Site site : ShowcaseRunFilmScout.sites) {
			String name = String.format(Locale.ROOT, "film_scout_%d", ++index);
			double[][] eyes = {{site.x(), site.y() + 26, site.z(), site.yaw(), 14}, {site.x(), site.y() + 4, site.z(), site.yaw() + 180, 2}};
			for (int i = 0; i < eyes.length; i++) {
				double[] eye = eyes[i];
				String label = name + (i == 0 ? "_view" : "_back");
				step(tick, () -> {
					fov = 70;
					server(server -> command(server, String.format(Locale.ROOT, "tp @a %.1f %.1f %.1f %.1f %.1f", eye[0], eye[1], eye[2],
						eye[3], eye[4])));
				});
				tick += i == 0 ? 260 : 60;
				step(tick - 5, () -> ShowcaseRun.shot(label));
			}
		}
		step(tick + 20, () -> Minecraft.getInstance()
			.stop());
	}

	/** Sets a schematic into the world, and names the blocks it has that this game does not (they are left out). */
	private static void place(ServerLevel level, Place place) {
		try {
			CompoundTag tag = NbtIo.readCompressed(place.file(), NbtAccounter.unlimitedHeap());
			TreeSet<String> missing = new TreeSet<>();
			for (Tag entry : tag.getList("palette", Tag.TAG_COMPOUND)) {
				String name = ((CompoundTag) entry).getString("Name");
				if (!BuiltInRegistries.BLOCK.containsKey(ResourceLocation.parse(name)))
					missing.add(name);
			}
			if (!missing.isEmpty())
				CreateEngines.LOGGER.warn("Film: {} uses blocks of mods this run does not have: {}", place.file()
					.getFileName(), missing);
			StructureTemplate template = new StructureTemplate();
			template.load(level.holderLookup(Registries.BLOCK), tag);
			BlockPos at = engine.offset(place.at());
			template.placeInWorld(level, at, at, new StructurePlaceSettings().setRotation(place.rotation()), level.getRandom(),
				Block.UPDATE_CLIENTS);
			CreateEngines.LOGGER.info("Film: {} is set at {}, {} blocks across, tall and deep", place.file()
				.getFileName(), at, template.getSize(place.rotation()));
		} catch (IOException e) {
			CreateEngines.LOGGER.error("Film: {} could not be read", place.file(), e);
		}
	}

	private static void onFov(ViewportEvent.ComputeFov event) {
		if (fov > 0)
			event.setFOV(fov);
	}

	private static void onClientTick(ClientTickEvent.Post event) {
		Minecraft minecraft = Minecraft.getInstance();
		if (!worldRequested) {
			if (minecraft.screen instanceof TitleScreen || minecraft.screen instanceof AccessibilityOnboardingScreen) {
				worldRequested = true;
				minecraft.options.pauseOnLostFocus = false;
				if (save != null)
					openCopy(minecraft);
				else
					createNatural(minecraft, "engine_film_", seed);
			}
			return;
		}
		if (minecraft.player == null || minecraft.level == null || minecraft.getSingleplayerServer() == null)
			return;
		// The film's clock waits for the server: on a busy machine the building takes it many seconds, and the steps after it would all
		// be done at once, before an engine had run a single tick
		int now = minecraft.getSingleplayerServer()
			.getTickCount();
		if (now == serverTick)
			return;
		serverTick = now;
		ticks++;
		server(server -> {
			ShowcaseRunFilmCast.tick(server.overworld(), engine);
			ShowcaseRunFilmAnimals.tick(server.overworld(), engine);
		});
		ShowcaseRunFilmTake.tick();
		// A step may add later ones (the scout's pictures), so this walks a copy
		for (ShowcaseRun.Step step : List.copyOf(STEPS))
			if (step.tick() == ticks)
				step.action()
					.run();
	}

	/** A fresh world of the game's own terrain, opened in creative mode. */
	static void createNatural(Minecraft minecraft, String name, long seed) {
		LevelSettings settings = new LevelSettings(name + System.currentTimeMillis(), GameType.CREATIVE, false,
			Difficulty.PEACEFUL, true, new GameRules(), WorldDataConfiguration.DEFAULT);
		minecraft.createWorldOpenFlows()
			.createFreshLevel(settings.levelName(), settings, new WorldOptions(seed, false, false), registries -> registries
				.registryOrThrow(Registries.WORLD_PRESET)
				.getHolderOrThrow(WorldPresets.NORMAL)
				.value()
				.createWorldDimensions(), minecraft.screen);
	}

	/** Copies the stage's save into this run's own saves folder and opens the copy, so the original is never written to. */
	private static void openCopy(Minecraft minecraft) {
		String name = "film_set_" + System.currentTimeMillis();
		Path to = minecraft.getLevelSource()
			.getBaseDir()
			.resolve(name);
		if (!Files.isRegularFile(save.resolve("level.dat")))
			throw new IllegalStateException("The stage's world is not a save: " + save);
		try (Stream<Path> files = Files.walk(save)) {
			for (Path from : (Iterable<Path>) files::iterator) {
				Path target = to.resolve(save.relativize(from)
					.toString());
				if (Files.isDirectory(from))
					Files.createDirectories(target);
				else if (!from.endsWith("session.lock"))
					Files.copy(from, target);
			}
		} catch (IOException e) {
			throw new IllegalStateException("The stage's world could not be copied: " + save, e);
		}
		minecraft.createWorldOpenFlows()
			.openWorld(name, () -> CreateEngines.LOGGER.error("Film: the copy of {} did not open", save));
	}
}
