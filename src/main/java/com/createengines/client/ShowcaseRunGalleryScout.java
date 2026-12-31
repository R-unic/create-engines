package com.createengines.client;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.function.Predicate;

import com.createengines.CreateEngines;

import net.minecraft.server.level.ServerLevel;

/**
 * Looks for the ground the gallery's pictures are taken on: a level spot in a given biome with high ground where the camera looks. It
 * asks the generator, so no chunk is made until a place is photographed. What it finds is picked over by eye and written into
 * {@link ShowcaseRunGallerySites}. Part of {@link ShowcaseRunGallery}, run by {@code -PgallerySites=scout}.
 */
final class ShowcaseRunGalleryScout {

	/** What a backdrop wants: its biomes, how high above the sea it may lie, the way the camera looks, and whether that is out over water. */
	record Wish(String name, List<String> biomes, int lowest, int highest, float yaw, boolean water) {
	}

	record Site(String name, int x, int y, int z, double score, int uneven, int rise, String biome) {
	}

	static final List<Wish> WISHES = List.of(
		new Wish("farm", List.of("plains", "sunflower_plains", "meadow"), 64, 110, -40, false),
		new Wish("canyon", List.of("badlands", "eroded_badlands", "wooded_badlands"), 64, 120, -40, false),
		new Wish("cherry", List.of("cherry_grove"), 64, 150, -40, false),
		new Wish("alpine", List.of("grove", "snowy_taiga", "snowy_slopes", "snowy_plains"), 64, 170, -40, false),
		new Wish("jungle", List.of("jungle", "sparse_jungle", "bamboo_jungle"), 64, 110, -40, false),
		new Wish("harbour", List.of("beach", "stony_shore"), 62, 68, -40, true),
		new Wish("airfield", List.of("savanna", "plains", "savanna_plateau"), 64, 120, -40, false),
		new Wish("forest", List.of("old_growth_birch_forest", "birch_forest", "flower_forest", "old_growth_spruce_taiga",
			"old_growth_pine_taiga"), 64, 120, -40, false));

	private static final int RADIUS = 6000;
	private static final int GRID = 64;
	private static final int APART = 400;
	private static final int CHOSEN = 4;
	private static final int SEA = 63;
	/** So many spots of a wish's biomes are measured, picked at random over the whole square. */
	private static final int TRIED = 700;

	private ShowcaseRunGalleryScout() {
	}

	static List<Site> look(ServerLevel level) {
		var chunks = level.getChunkSource();
		var biomes = chunks.getGenerator()
			.getBiomeSource();
		var sampler = chunks.randomState()
			.sampler();
		List<List<Site>> tried = new ArrayList<>();
		WISHES.forEach(wish -> tried.add(new ArrayList<>()));
		for (int x = -RADIUS; x <= RADIUS; x += GRID)
			for (int z = -RADIUS; z <= RADIUS; z += GRID) {
				String biome = biomes.getNoiseBiome(x >> 2, 80 >> 2, z >> 2, sampler)
					.unwrapKey()
					.map(key -> key.location()
						.getPath())
					.orElse("?");
				for (int i = 0; i < WISHES.size(); i++)
					if (WISHES.get(i)
						.biomes()
						.contains(biome))
						tried.get(i)
							.add(new Site(WISHES.get(i)
								.name(), x, 0, z, 0, 0, 0, biome));
			}
		List<List<Site>> found = new ArrayList<>();
		for (int i = 0; i < WISHES.size(); i++) {
			Wish wish = WISHES.get(i);
			List<Site> spots = tried.get(i);
			Collections.shuffle(spots, new Random(i));
			// The generator's heights are asked for from many threads when structures are placed, so they may be here
			found.add(new ArrayList<>(spots.subList(0, Math.min(TRIED, spots.size()))
				.parallelStream()
				.map(spot -> judge(level, wish, spot.x(), spot.z(), spot.biome()))
				.filter(Objects::nonNull)
				.toList()));
			CreateEngines.LOGGER.info("Gallery scout: {} spots for {}, {} of them level", spots.size(), wish.name(), found.get(i)
				.size());
		}
		List<Site> chosen = new ArrayList<>();
		for (List<Site> sites : found) {
			sites.sort(Comparator.comparingDouble(Site::score)
				.reversed());
			int first = chosen.size();
			for (Site site : sites) {
				Predicate<Site> near = other -> Math.hypot(other.x() - site.x(), other.z() - site.z()) < APART;
				if (chosen.size() - first < CHOSEN && chosen.stream()
					.noneMatch(near))
					chosen.add(site);
			}
		}
		for (Site site : chosen)
			CreateEngines.LOGGER.info("Gallery scout: {}", site);
		return chosen;
	}

	private static int height(ServerLevel level, int x, int z) {
		return ShowcaseRunFilmYard.ground(level, x, z);
	}

	private static Site judge(ServerLevel level, Wish wish, int x, int z, String biome) {
		int here = height(level, x, z);
		if (here < wish.lowest() || here > wish.highest())
			return null;
		int low = here;
		int high = here;
		for (int dx = -12; dx <= 24; dx += 9)
			for (int dz = -12; dz <= 20; dz += 8) {
				int height = height(level, x + dx, z + dz);
				low = Math.min(low, height);
				high = Math.max(high, height);
				if (high - low > 9)
					return null;
			}
		// What stands in the picture: the highest ground 60 to 170 blocks off, over a fan as wide as the lens
		int top = here;
		int wet = 0;
		int dry = 0;
		for (int turn = -30; turn <= 30; turn += 15)
			for (int off = 40; off <= 170; off += 26) {
				double yaw = Math.toRadians(wish.yaw() + turn);
				int height = height(level, x - (int) (Math.sin(yaw) * off), z + (int) (Math.cos(yaw) * off));
				if (height < SEA - 1)
					wet++;
				else
					dry++;
				if (off >= 60)
					top = Math.max(top, height);
			}
		int rise = top - here;
		double score = -7 * (high - low) + (wish.water() ? 4 * Math.min(wet, 22) + Math.min(rise, 30) : Math.min(rise, 70) - 2 * wet);
		return new Site(wish.name(), x, here, z, score, high - low, rise, biome);
	}
}
