package com.createengines.client;

import static com.createengines.client.ShowcaseRun.command;
import static com.createengines.client.ShowcaseRun.server;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.createengines.CreateEngines;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.content.tool.TimingToolItem;
import com.createengines.engine.topology.FiringPlanner;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEItems;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * The mod page's pictures ({@code -PshowcaseSet=gallery}, docs/SMOKE.md "The gallery pictures"): a natural world, and in it one place
 * for each engine, built round it. The places are visited one after another: the land is made, levelled and built on, the engine is
 * started and photographed from each of its views, and the camera goes on to the next.
 */
final class ShowcaseRunGallery {

	private static final boolean SET = "gallery".equals(System.getProperty(ShowcaseRun.PROPERTY + ".set"));
	/** Only these places, by name with commas between them ({@code -PgallerySites}); {@code scout} looks for new ones instead. */
	private static final String ONLY = System.getProperty(ShowcaseRun.PROPERTY + ".gallerySites", "");
	private static final long SEED = 20261228;

	/** Ticks for the land to be made, from the building to the first picture, and for each picture. */
	private static final int LOAD = 300;
	private static final int STARTED = 850;
	private static final int SHOT = 110;
	/** The stills are taken at twice the pictures' size each way and shrunk by tools/gallery.py, which smooths every edge and leaf. */
	private static final int WIDTH = 3840;
	private static final int HEIGHT = 2160;

	private static final List<ShowcaseRun.Step> STEPS = new ArrayList<>();
	private static boolean worldRequested;
	private static int serverTick = -1;
	private static int ticks;
	private static double fov = 50;
	/** The corner of the place being visited. */
	private static BlockPos corner = BlockPos.ZERO;

	private ShowcaseRunGallery() {
	}

	/** Whether this run is the gallery's; if so its own clock and camera are listening from here on. */
	static boolean takesOver() {
		if (SET)
			register();
		return SET;
	}

	private static void register() {
		NeoForge.EVENT_BUS.addListener(ShowcaseRunGallery::onClientTick);
		NeoForge.EVENT_BUS.addListener((ViewportEvent.ComputeFov event) -> event.setFOV(fov));
		step(20, () -> {
			Minecraft minecraft = Minecraft.getInstance();
			minecraft.options.hideGui = true;
			minecraft.options.renderDistance()
				.set(16);
			minecraft.options.getSoundSourceOptionInstance(SoundSource.MASTER)
				.set(0.0);
			minecraft.getWindow()
				.setWidth(WIDTH);
			minecraft.getWindow()
				.setHeight(HEIGHT);
			// Twice the size a player has it, for the goggles' read-out
			minecraft.options.guiScale()
				.set(7);
			minecraft.resizeDisplay();
			server(server -> {
				for (String rule : new String[] {"sendCommandFeedback false", "doDaylightCycle false", "doWeatherCycle false",
					"doMobSpawning false", "announceAdvancements false", "randomTickSpeed 0"})
					command(server, "gamerule " + rule);
				command(server, "weather clear");
				command(server, "gamemode spectator @a");
			});
		});
		if (ONLY.equals("scout")) {
			step(40, () -> server(server -> scouted = ShowcaseRunGalleryScout.look(server.overworld())));
			step(60, ShowcaseRunGallery::photographScouted);
			return;
		}
		int tick = 60;
		for (ShowcaseRunGallerySites.Site site : ShowcaseRunGallerySites.SITES)
			if (ONLY.isEmpty() || List.of(ONLY.split(","))
				.contains(site.name()))
				tick = visit(site, tick);
		step(tick + 20, () -> Minecraft.getInstance()
			.stop());
	}

	/** Schedules one place from {@code tick} on, and says when the next can begin. */
	private static int visit(ShowcaseRunGallerySites.Site site, int tick) {
		step(tick, () -> server(server -> {
			CreateEngines.LOGGER.info("Gallery {}: on the way", site.name());
			ShowcaseRun.TANKS.clear();
			command(server, "time set " + site.time());
			look(server.overworld(), site.x() + 5, 160, site.z() + 5, -40, 60);
		}));
		int made = tick + LOAD;
		step(made, () -> server(server -> {
			ServerLevel level = server.overworld();
			corner = new BlockPos(site.x(), site.y() == 0 ? ShowcaseRunFilmYard.ground(level, site.x() + 4, site.z() + 5) : site.y(), site.z());
			ShowcaseRunGalleryBrush brush = new ShowcaseRunGalleryBrush(level, corner, site.name()
				.hashCode());
			site.land()
				.accept(brush);
			ServerPlayer player = server.getPlayerList()
				.getPlayers()
				.get(0);
			for (Block part : new Block[] {CEBlocks.CAM_LOBE.get(), CEBlocks.CAMSHAFT.get()})
				player.getInventory()
					.add(new ItemStack(part, 64));
			player.getInventory()
				.add(new ItemStack(CEItems.SPARK_PLUG.get(), 64));
			site.place()
				.build(brush, player);
			site.views()
				.forEach(view -> clearSight(level, view));
			CreateEngines.LOGGER.info("Gallery {}: built at {}", site.name(), corner.toShortString());
		}));
		// What the building shook loose
		step(made + 20, () -> server(server -> {
			command(server, "kill @e[type=item]");
			// Out of the nests of the trees that made way
			command(server, "kill @e[type=bee]");
		}));
		step(made + 190, () -> server(server -> TimingToolItem.apply(server.overworld(), corner.offset(site.crank()), FiringPlanner.Style.SMOOTH)));
		for (int fill = 30; fill < STARTED + site.views()
			.size() * SHOT; fill += 40)
			step(made + fill, ShowcaseRunBuild::fuelUp);
		step(made + 450, () -> server(server -> server.overworld()
			.removeBlock(corner.offset(site.starterPower()), false)));
		int at = made + STARTED;
		for (ShowcaseRunGallerySites.View view : site.views()) {
			picture(site, view, at);
			at += SHOT;
		}
		step(at - 5, () -> server(server -> {
			if (server.overworld()
				.getBlockEntity(corner.offset(site.crank())) instanceof CrankshaftBlockEntity crank)
				CreateEngines.LOGGER.info("Gallery {}: {}", site.name(), crank.summary());
			else
				CreateEngines.LOGGER.error("Gallery {}: no crankshaft at its corner", site.name());
		}));
		return at;
	}

	/** Where a view's camera stands. */
	private static Vec3 eye(ShowcaseRunGallerySites.View view) {
		double yaw = Math.toRadians(view.yaw());
		double pitch = Math.toRadians(view.pitch());
		return new Vec3(corner.getX() + view.x() + Math.sin(yaw) * Math.cos(pitch) * view.distance(),
			corner.getY() + view.y() + Math.sin(pitch) * view.distance(),
			corner.getZ() + view.z() - Math.cos(yaw) * Math.cos(pitch) * view.distance());
	}

	/** Takes away the branches that hang before a camera, over the first part of its way to the engine. */
	private static void clearSight(ServerLevel level, ShowcaseRunGallerySites.View view) {
		Vec3 eye = eye(view);
		Vec3 target = new Vec3(corner.getX() + view.x(), corner.getY() + view.y(), corner.getZ() + view.z());
		for (double along = 0; along < 0.6; along += 0.05) {
			BlockPos at = BlockPos.containing(eye.lerp(target, along));
			int wide = 3 + (int) (along * 6);
			for (BlockPos pos : BlockPos.betweenClosed(at.offset(-wide, -2, -wide), at.offset(wide, wide, wide))) {
				BlockState state = level.getBlockState(pos);
				if (state.is(BlockTags.LEAVES) || state.is(Blocks.VINE) || state.is(BlockTags.LOGS) && along < 0.2)
					level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
			}
		}
	}

	/** Stands the camera back from what the view looks at, and takes two pictures once the land behind it has been drawn. */
	private static void picture(ShowcaseRunGallerySites.Site site, ShowcaseRunGallerySites.View view, int tick) {
		step(tick, () -> {
			fov = view.fov();
			ShowcaseRunGalleryLens.set(view);
			Minecraft minecraft = Minecraft.getInstance();
			minecraft.options.hideGui = !view.goggles();
			server(server -> {
				// Create's overlay is not drawn for a spectator, whose flight a creative player keeps
				command(server, "gamemode " + (view.goggles() ? "creative" : "spectator") + " @a");
				command(server, "clear @a");
				if (view.goggles())
					command(server, "item replace entity @a armor.head with create:goggles");
				command(server, "time set " + (view.time() < 0 ? site.time() : view.time()));
				Vec3 eye = eye(view);
				look(server.overworld(), eye.x, eye.y, eye.z, view.yaw(), view.pitch());
			});
		});
		String name = "showcase_" + site.name() + "_" + view.label();
		step(tick + SHOT - 24, () -> Minecraft.getInstance()
			.getToasts()
			.clear());
		step(tick + SHOT - 14, () -> ShowcaseRun.shot(name + "_a"));
		step(tick + SHOT - 4, () -> ShowcaseRun.shot(name + "_b"));
	}

	private static void step(int tick, Runnable action) {
		STEPS.add(new ShowcaseRun.Step(tick, action));
	}

	private static volatile List<ShowcaseRunGalleryScout.Site> scouted;

	/** Each place found, the way its camera would look and the other way; then the run ends. */
	private static void photographScouted() {
		if (scouted == null) {
			step(ticks + 20, ShowcaseRunGallery::photographScouted);
			return;
		}
		int tick = ticks + 20;
		int index = 0;
		for (ShowcaseRunGalleryScout.Site site : scouted) {
			String name = String.format(Locale.ROOT, "scout_%s_%d", site.name(), index++ % 4 + 1);
			float[] yaws = {-40, 150};
			for (int i = 0; i < yaws.length; i++) {
				float yaw = yaws[i];
				step(tick, () -> {
					fov = 60;
					server(server -> {
						command(server, "time set " + (yaw < 0 ? 9000 : 2500));
						look(server.overworld(), site.x() + 4 + Math.sin(Math.toRadians(yaw)) * 14, site.y() + 7,
							site.z() + 5 - Math.cos(Math.toRadians(yaw)) * 14, yaw, 8);
					});
				});
				tick += i == 0 ? 260 : 60;
				step(tick - 5, () -> ShowcaseRun.shot(name + (yaw < 0 ? "_hero" : "_back")));
			}
		}
		step(tick + 20, () -> Minecraft.getInstance()
			.stop());
	}

	private static void look(ServerLevel level, double x, double eyeY, double z, float yaw, float pitch) {
		command(level.getServer(), String.format(Locale.ROOT, "tp @a %.2f %.2f %.2f %.1f %.1f", x, eyeY - 1.62, z, yaw, pitch));
	}

	private static void onClientTick(ClientTickEvent.Post event) {
		Minecraft minecraft = Minecraft.getInstance();
		if (!worldRequested) {
			if (minecraft.screen instanceof TitleScreen || minecraft.screen instanceof AccessibilityOnboardingScreen) {
				worldRequested = true;
				minecraft.options.pauseOnLostFocus = false;
				ShowcaseRunFilm.createNatural(minecraft, "engine_gallery_", SEED);
			}
			return;
		}
		if (minecraft.player == null || minecraft.level == null || minecraft.getSingleplayerServer() == null)
			return;
		// The clock waits for the server, as the film's does: making land takes it many seconds
		int now = minecraft.getSingleplayerServer()
			.getTickCount();
		if (now == serverTick)
			return;
		serverTick = now;
		ticks++;
		for (ShowcaseRun.Step step : List.copyOf(STEPS))
			if (step.tick() == ticks)
				try {
					step.action()
						.run();
				} catch (RuntimeException e) {
					CreateEngines.LOGGER.error("Gallery: the step at {} failed", ticks, e);
				}
	}
}
