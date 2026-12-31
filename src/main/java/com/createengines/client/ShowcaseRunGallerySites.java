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
		new Site("first", -4016, 0, -816, 9500, TestEngine.PRIMARY, TestEngine.STARTER_POWER, ShowcaseRunGalleryFarm::land, ShowcaseRunGalleryFarm::build,
			List.of(new View("hero", 3.3, 3.1, 2.5, -37, 4, 9, 45, 10800),
				View.goggles("goggles", 2.5, 3.5, 2.5, -28, 6, 3.9, 60))),
		new Site("inline6", -4208, 64, -5424, 10800, CRANK, POWER, ShowcaseRunGalleryHarbour::land, ShowcaseRunGalleryHarbour::build,
			List.of(new View("turbo", 6.8, 3.7, CZ, 42, 5, 12, 45, 11200),
				new View("hero", 6.6, 3.5, CZ, -42, 5, 12.6, 44, 11200))),
		new Site("v8", 5200, 0, -1072, 10500, CRANK, POWER, ShowcaseRunGalleryCanyon::land, ShowcaseRunGalleryCanyon::build,
			List.of(new View("hero", 5.4, 3.6, VZ, -42, 4, 12, 45, 10900),
				new View("exhaust", 5, 4, VZ, 40, 5, 10.6, 45, 2500),
				new View("top", 5, 3.5, VZ, -28, 36, 12, 45, 9800))),
		new Site("flat6", -3376, 0, 2960, 4000, CRANK, POWER, ShowcaseRunGalleryCherry::land, ShowcaseRunGalleryCherry::build,
			List.of(new View("hero", 5, 3.2, VZ, -42, 5, 12, 44, 10500))),
		new Site("rotary", -4976, 0, 1744, 13100, TestEngine.PRIMARY, TestEngine.STARTER_POWER, ShowcaseRunGalleryGarage::land,
			ShowcaseRunGalleryGarage::build,
			List.of(new View("hero", 3.5, 2.6, 2.5, -42, 5, 7.8, 48))),
		new Site("twinturbo_v8", 976, 0, 2832, 9500, CRANK, POWER, ShowcaseRunGalleryAlpine::land, ShowcaseRunGalleryAlpine::build,
			List.of(new View("hero", 5.5, 4, VZ, -42, 5, 13.5, 45, 11300),
				new View("turbos", 6.5, 4.4, VZ, 45, 8, 9.5, 48, 2200))),
		new Site("blown_flat6", 656, 0, -4464, 9500, CRANK, POWER, ShowcaseRunGalleryAirfield::land, ShowcaseRunGalleryAirfield::build,
			List.of(new View("hero", 4.5, 4, VZ, -46, 5, 13, 48, 10600),
				new View("blowers", 2.5, 4.6, VZ, -62, 7, 9.5, 48, 10600))),
		new Site("blown_i6", -3312, -30, 528, 6000, CRANK, POWER, ShowcaseRunGalleryMine::land, ShowcaseRunGalleryMine::build,
			List.of(new View("hero", 6, 3.7, CZ, -42, 6, 12, 48),
				new View("blower", 2, 4.2, CZ - 1, -60, 8, 8.5, 48))),
		new Site("vgt_i4", -2352, 0, 2768, 4000, CRANK, POWER, ShowcaseRunGalleryJungle::land, ShowcaseRunGalleryJungle::build,
			List.of(new View("hero", 5, 3.8, CZ, -42, 5, 12, 45, 10000),
				new View("turbo", 6, 4, CZ, 150, 7, 8.6, 46, 2600))),
		new Site("instruments_i4", 2640, 0, 1424, 7500, CRANK, POWER, ShowcaseRunGalleryTestCell::land, ShowcaseRunGalleryTestCell::build,
			List.of(new View("hero", 5, 3.5, CZ, -40, 5, 11.5, 46, 9000),
				new View("dyno", 2, 3.6, CZ, -55, 8, 8, 46, 9000),
				new View("governor", 6.5, 3.6, CZ, 130, 8, 7.5, 48, 3500))),
		new Site("coupled", -4464, 0, -4592, 7500, TestEngine.PRIMARY, TestEngine.STARTER_POWER, ShowcaseRunGalleryFoundry::land,
			ShowcaseRunGalleryFoundry::build,
			List.of(new View("cogs", 2.6, 2.9, 3.6, -64, 11, 7, 50, 8000))),
		new Site("management", 3216, 0, 2704, 7700, TestEngine.PRIMARY, TestEngine.STARTER_POWER, ShowcaseRunGalleryWorkshop::land,
			ShowcaseRunGalleryWorkshop::management,
			List.of(new View("hero", 2.8, 3, 2.5, -40, 6, 7.4, 46, 9000),
				new View("parts", 11.6, 1.6, 0.3, -18, 14, 5, 46, 9000))),
		new Site("precision", -5616, 0, 336, 7700, TestEngine.PRIMARY, TestEngine.STARTER_POWER, ShowcaseRunGalleryWorkshop::land,
			ShowcaseRunGalleryWorkshop::precision,
			List.of(new View("hero", 2.8, 2.8, 2.5, -40, 6, 7.6, 46, 9000))));

	private ShowcaseRunGallerySites() {
	}
}
