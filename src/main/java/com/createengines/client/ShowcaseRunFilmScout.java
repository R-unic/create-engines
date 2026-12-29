package com.createengines.client;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.createengines.CreateEngines;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;

/**
 * Looks for a place to film in natural terrain: ground flat enough for the works, with mountains behind it and water near. It asks
 * the generator for heights, so no chunk is made until a place is photographed. Part of {@link ShowcaseRunFilm}.
 */
final class ShowcaseRunFilmScout {

	/** A place, the way its mountains lie from it ({@code yaw}), and what made it good. */
	record Site(int x, int y, int z, float yaw, double score, int uneven, int rise, int water, String biome) {
	}

	/** Blocks between two places tried, and between two chosen ones at least. */
	private static final int GRID = 48;
	private static final int APART = 500;
	private static final int CHOSEN = 6;
	private static final int SEA = 63;

	/** The best places, best first; null until the look round is over. */
	static volatile List<Site> sites;

	private ShowcaseRunFilmScout() {
	}

	static void look(ServerLevel level, int radius) {
		ChunkGenerator generator = level.getChunkSource()
			.getGenerator();
		RandomState random = level.getChunkSource()
			.randomState();
		int side = 2 * radius / GRID + 1;
		int[][] heights = new int[side][side];
		for (int i = 0; i < side; i++)
			for (int k = 0; k < side; k++)
				heights[i][k] = generator.getBaseHeight(i * GRID - radius, k * GRID - radius, Heightmap.Types.OCEAN_FLOOR_WG, level, random);
		List<Site> found = new ArrayList<>();
		int far = 5;
		for (int i = far; i < side - far; i++)
			for (int k = far; k < side - far; k++) {
				int here = heights[i][k];
				if (here < SEA + 1 || here > 130)
					continue;
				// The mountains: the highest ground 150 to 240 blocks off. The water: cells below the sea within 150
				int top = 0;
				double yaw = 0;
				int water = 0;
				for (int di = -far; di <= far; di++)
					for (int dk = -far; dk <= far; dk++) {
						int height = heights[i + di][k + dk];
						double off = Math.hypot(di, dk);
						if (off <= 3 && height < SEA - 1)
							water++;
						if (off >= 3 && off <= far && height > top) {
							top = height;
							yaw = Math.toDegrees(Math.atan2(-di, dk));
						}
					}
				if (top - here < 45 || water > 14)
					continue;
				int x = i * GRID - radius;
				int z = k * GRID - radius;
				int low = here;
				int high = here;
				for (int dx = -24; dx <= 24 && high - low <= 6; dx += 8)
					for (int dz = -12; dz <= 12; dz += 8) {
						int height = generator.getBaseHeight(x + dx, z + dz, Heightmap.Types.OCEAN_FLOOR_WG, level, random);
						low = Math.min(low, height);
						high = Math.max(high, height);
					}
				if (high - low > 6 || low < SEA)
					continue;
				String biome = generator.getBiomeSource()
					.getNoiseBiome(x >> 2, here >> 2, z >> 2, random.sampler())
					.unwrapKey()
					.map(key -> key.location()
						.getPath())
					.orElse("?");
				double score = Math.min(110, top - here) - 8 * (high - low) + 6 * Math.min(4, water) + liking(biome);
				found.add(new Site(x, here, z, (float) yaw, score, high - low, top - here, water, biome));
			}
		found.sort(Comparator.comparingDouble(Site::score)
			.reversed());
		List<Site> chosen = new ArrayList<>();
		for (Site site : found)
			if (chosen.size() < CHOSEN && chosen.stream()
				.allMatch(other -> Math.hypot(other.x() - site.x(), other.z() - site.z()) >= APART))
				chosen.add(site);
		for (Site site : chosen)
			CreateEngines.LOGGER.info("Film scout: {}", site);
		CreateEngines.LOGGER.info("Film scout: {} places would do, {} chosen", found.size(), chosen.size());
		sites = chosen;
	}

	/** Open green country suits a mill; a swamp, a desert or a dark wood does not. */
	private static double liking(String biome) {
		return switch (biome) {
		case "meadow", "cherry_grove" -> 40;
		case "plains", "sunflower_plains", "flower_forest" -> 30;
		case "forest", "birch_forest", "taiga", "old_growth_birch_forest" -> 10;
		case "desert", "badlands", "swamp", "mangrove_swamp", "dark_forest", "jungle" -> -60;
		default -> 0;
		};
	}
}
