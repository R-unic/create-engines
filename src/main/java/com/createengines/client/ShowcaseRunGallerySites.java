package com.createengines.client;

import static com.createengines.client.ShowcaseRun.CY;
import static com.createengines.client.ShowcaseRun.CZ;

import java.util.List;
import java.util.function.Consumer;

import com.createengines.gametest.TestEngine;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;

/** Where the gallery's places are, and what is photographed at each. Part of {@link ShowcaseRunGallery}. */
final class ShowcaseRunGallerySites {

	interface Place {
		void build(ShowcaseRunGalleryBrush brush, ServerPlayer player);
	}

	/** What the camera looks at (from the corner), its heading, how far back it stands, its lens, and the time of day (-1: the place's own). */
	record View(String label, double x, double y, double z, float yaw, float pitch, double distance, double fov, int time, boolean goggles) {
		View(String label, double x, double y, double z, float yaw, float pitch, double distance, double fov, int time) {
			this(label, x, y, z, yaw, pitch, distance, fov, time, false);
		}

		View(String label, double x, double y, double z, float yaw, float pitch, double distance, double fov) {
			this(label, x, y, z, yaw, pitch, distance, fov, -1);
		}

		/** As a player sees it who wears Create's goggles, with the read-out of the block looked at. */
		static View goggles(String label, double x, double y, double z, float yaw, float pitch, double distance, double fov) {
			return new View(label, x, y, z, yaw, pitch, distance, fov, -1, true);
		}
	}

	/** A place in the world: its corner (y 0 is the ground there), the time of day, and the engine's crank and starter signal from the corner. */
	record Site(String name, int x, int y, int z, int time, BlockPos crank, BlockPos starterPower, Consumer<ShowcaseRunGalleryBrush> land,
		Place place, List<View> views) {
	}

	private static final BlockPos CRANK = new BlockPos(1, CY, CZ);
	private static final BlockPos POWER = new BlockPos(0, CY - 1, CZ);
	private static final double VZ = CZ + 0.5;

	static final List<Site> SITES = List.of(
		new Site("first", -4016, 0, -816, 8500, TestEngine.PRIMARY, TestEngine.STARTER_POWER, ShowcaseRunGalleryFarm::land, ShowcaseRunGalleryFarm::build,
			List.of(new View("hero", 4.2, 3.1, 3.2, -37, 11, 12.5, 52),
				new View("wide", 6, 4, 6, -35, 12, 17, 55),
				new View("exhaust", 3, 2.8, 2.5, 40, 12, 9, 50, 3000),
				View.goggles("goggles", 2.5, 3.5, 2.5, -28, 6, 3.9, 60))),
		new Site("inline6", -4208, 64, -5424, 10800, CRANK, POWER, ShowcaseRunGalleryHarbour::land, ShowcaseRunGalleryHarbour::build,
			List.of(new View("hero", 7, 3.8, CZ, -40, 11, 16, 50),
				new View("wide", 9, 4, CZ, -35, 11, 22, 55),
				new View("turbo", 8, 4.5, CZ, 45, 13, 10, 50, 3000))),
		new Site("v8", 5200, 0, -1072, 10500, CRANK, POWER, ShowcaseRunGalleryCanyon::land, ShowcaseRunGalleryCanyon::build,
			List.of(new View("hero", 5, 3.4, VZ, -42, 11, 13, 50),
				new View("exhaust", 5.8, 3.7, VZ, 42, 11, 11.5, 50, 3000),
				new View("top", 5, 3.5, VZ, -25, 50, 13, 50),
				new View("wide", 7, 4, VZ, -45, 12, 20, 55))),
		new Site("flat6", -3376, 0, 2960, 4000, CRANK, POWER, ShowcaseRunGalleryCherry::land, ShowcaseRunGalleryCherry::build,
			List.of(new View("hero", 5, 3.4, VZ, -42, 12, 13, 50),
				new View("wide", 7, 4, VZ, -45, 12, 17, 55),
				new View("exhaust", 4.5, 3, VZ, 40, 12, 12, 50, 3000))),
		new Site("rotary", -4976, 0, 1744, 13100, TestEngine.PRIMARY, TestEngine.STARTER_POWER, ShowcaseRunGalleryGarage::land,
			ShowcaseRunGalleryGarage::build,
			List.of(new View("hero", 3.5, 2.6, 2.5, -40, 9, 8.5, 55),
				new View("door", 4, 2.8, 2.5, -75, 9, 10, 55),
				new View("close", 3, 2.8, 2.5, -20, 24, 5.5, 50))),
		new Site("twinturbo_v8", 976, 0, 2832, 9500, CRANK, POWER, ShowcaseRunGalleryAlpine::land, ShowcaseRunGalleryAlpine::build,
			List.of(new View("hero", 5.5, 4, VZ, -42, 11, 15.5, 50),
				new View("evening", 5.5, 4, VZ, -42, 11, 15.5, 50, 11800),
				new View("turbos", 6.5, 5, VZ, 45, 16, 8.5, 50, 3000),
				new View("wide", 8, 4, VZ, -40, 12, 19, 55, 11800))),
		new Site("blown_flat6", 656, 0, -4464, 9500, CRANK, POWER, ShowcaseRunGalleryAirfield::land, ShowcaseRunGalleryAirfield::build,
			List.of(new View("hero", 4.5, 3.8, VZ, -52, 12, 12.5, 50),
				new View("blowers", 1.5, 4.8, VZ, -62, 14, 8, 50),
				new View("wide", 9, 4, 9, -55, 11, 22, 55))),
		new Site("blown_i6", -3312, -30, 528, 6000, CRANK, POWER, ShowcaseRunGalleryMine::land, ShowcaseRunGalleryMine::build,
			List.of(new View("hero", 6, 3.8, CZ, -45, 11, 12, 54),
				new View("wide", 8, 4.6, 7.5, -48, 9, 15, 62),
				new View("blower", 1, 4.5, CZ - 2, -60, 14, 7, 50))),
		new Site("vgt_i4", -2352, 0, 2768, 4000, CRANK, POWER, ShowcaseRunGalleryJungle::land, ShowcaseRunGalleryJungle::build,
			List.of(new View("hero", 5, 3.8, CZ, -42, 11, 12.5, 50),
				new View("wide", 9, 5, 9, -45, 11, 22, 55),
				new View("turbo", 6.5, 5, CZ, 160, 20, 8, 50))),
		new Site("instruments_i4", 2640, 0, 1424, 7500, CRANK, POWER, ShowcaseRunGalleryTestCell::land, ShowcaseRunGalleryTestCell::build,
			List.of(new View("hero", 5, 3.6, CZ, -40, 11, 12, 52),
				new View("dyno", 1, 3.8, CZ, -55, 16, 6.5, 50),
				new View("governor", 6.5, 3.8, CZ, 130, 16, 7, 50))),
		new Site("coupled", -4464, 0, -4592, 7500, TestEngine.PRIMARY, TestEngine.STARTER_POWER, ShowcaseRunGalleryFoundry::land,
			ShowcaseRunGalleryFoundry::build,
			List.of(new View("hero", 3.5, 2.8, 3.5, -40, 13, 9, 52),
				new View("wide", 6, 4, 7, -42, 11, 15, 60),
				new View("cogs", 2, 3, 3.8, -68, 16, 7.4, 54))),
		new Site("management", 3216, 0, 2704, 7700, TestEngine.PRIMARY, TestEngine.STARTER_POWER, ShowcaseRunGalleryWorkshop::land,
			ShowcaseRunGalleryWorkshop::management,
			List.of(new View("hero", 3.2, 3.2, 2.5, -40, 14, 7.5, 50),
				new View("parts", 11.6, 1.6, 0.3, -18, 20, 5.4, 50),
				new View("wide", 5, 3.4, 3, -35, 10, 11.5, 60))),
		new Site("precision", -5616, 0, 336, 7700, TestEngine.PRIMARY, TestEngine.STARTER_POWER, ShowcaseRunGalleryWorkshop::land,
			ShowcaseRunGalleryWorkshop::precision,
			List.of(new View("hero", 3.2, 3, 2.5, -40, 13, 7.5, 50),
				new View("governor", 3, 3.2, 2.5, 35, 16, 6, 50))));

	private ShowcaseRunGallerySites() {
	}
}
