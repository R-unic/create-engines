package com.createengines.client;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

/**
 * The land under one of the gallery's places: levelled under what is built, eased into the country round it with no straight edge, and
 * cleared of the trees that stand on it. Part of {@link ShowcaseRunGallery}.
 */
final class ShowcaseRunGalleryGround {

	/** What covers a column of the levelled ground, {@code away} blocks (roughly, it wanders) out from what is built; null keeps the land's own. */
	interface Cover {
		BlockState at(int x, int z, double away, double patch, RandomSource random);
	}

	private ShowcaseRunGalleryGround() {
	}

	/** A rectangle the ground is level in. */
	record Plot(int west, int east, int north, int south) {
		double away(int x, int z) {
			return Math.hypot(Math.max(0, Math.max(west - x, x - east)), Math.max(0, Math.max(north - z, z - south)));
		}
	}

	/**
	 * Levels the plot, eases it out over {@code blend} blocks and covers it. {@code clear} blocks further out the trees go too, so
	 * that none stands between the camera and the engine.
	 */
	static void level(ShowcaseRunGalleryBrush brush, Plot plot, int blend, int clear, Cover cover) {
		RandomSource random = RandomSource.create(6);
		SimplexNoise noise = new SimplexNoise(RandomSource.create(7));
		var level = brush.level;
		BlockPos at = brush.at;
		int out = blend + clear;
		for (int x = plot.west() - out; x <= plot.east() + out; x++)
			for (int z = plot.north() - out; z <= plot.south() + out; z++) {
				double away = plot.away(x, z);
				if (away > out)
					continue;
				int natural = ShowcaseRunFilmYard.ground(level, at.getX() + x, at.getZ() + z) - at.getY();
				double bank = away + 3 * noise.getValue(x * 0.07, z * 0.07);
				double ease = away >= blend - 1 ? 1 : Mth.clamp((bank - 2) / (blend - 3), 0, 1);
				ease = ease * ease * (3 - 2 * ease);
				int top = (int) Math.round(natural * ease);
				BlockState own = level.getBlockState(at.offset(x, natural - 1, z));
				if (!own.isSolid() || own.is(BlockTags.LOGS) || own.is(BlockTags.LEAVES))
					own = Blocks.GRASS_BLOCK.defaultBlockState();
				BlockState under = level.getBlockState(at.offset(x, natural - 3, z));
				if (!under.isSolid())
					under = Blocks.DIRT.defaultBlockState();
				if (ease < 1)
					for (int y = Math.max(40, natural + 2); y >= top; y--)
						wipe(brush, x, y, z);
				else
					for (int y = natural + 40; y >= natural; y--)
						if (level.getBlockState(at.offset(x, y, z))
							.is(BlockTags.LOGS)
							|| level.getBlockState(at.offset(x, y, z))
								.is(BlockTags.LEAVES))
							wipe(brush, x, y, z);
				double wander = away + 2.4 * noise.getValue(x * 0.09 + 40, z * 0.09) + 0.3 * random.nextDouble();
				BlockState covered = away < blend ? cover.at(x, z, wander, noise.getValue(x * 0.16 + 90, z * 0.16), random) : null;
				if (covered == null && ease >= 1)
					continue;
				level.setBlock(at.offset(x, top - 1, z), covered == null ? own : covered, Block.UPDATE_CLIENTS);
				for (int y = top - 2; y >= top - 14 && (y >= top - 4 || !level.getBlockState(at.offset(x, y, z))
					.isSolid()); y--)
					level.setBlock(at.offset(x, y, z), under.is(Blocks.GRASS_BLOCK) ? Blocks.DIRT.defaultBlockState() : under, Block.UPDATE_CLIENTS);
			}
		hanging(brush, plot, out);
	}

	/** Snow, water and plants go as well as earth and trees. */
	private static void wipe(ShowcaseRunGalleryBrush brush, int x, int y, int z) {
		if (!brush.state(x, y, z)
			.isAir())
			brush.level.setBlock(brush.pos(x, y, z), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
	}

	/** The crowns of felled trees that hung out past the cleared ground, and the snow that lay on them. */
	private static void hanging(ShowcaseRunGalleryBrush brush, Plot plot, int out) {
		for (int x = plot.west() - out - 5; x <= plot.east() + out + 5; x++)
			for (int z = plot.north() - out - 5; z <= plot.south() + out + 5; z++) {
				double away = plot.away(x, z);
				if (away <= out - 1 || away > out + 5)
					continue;
				for (int y = -20; y <= 50; y++) {
					if (!brush.state(x, y, z)
						.is(BlockTags.LEAVES) || trunkNear(brush, x, y, z))
						continue;
					wipe(brush, x, y, z);
					if (brush.state(x, y + 1, z)
						.is(Blocks.SNOW))
						wipe(brush, x, y + 1, z);
				}
			}
	}

	private static boolean trunkNear(ShowcaseRunGalleryBrush brush, int x, int y, int z) {
		for (BlockPos pos : BlockPos.betweenClosed(x - 3, y - 3, z - 3, x + 3, y + 3, z + 3))
			if (brush.state(pos.getX(), pos.getY(), pos.getZ())
				.is(BlockTags.LOGS))
				return true;
		return false;
	}

	/** Plants over the open ground between two distances from the plot: one flower to a drift, grass between, by {@code dense} of 1. */
	static void meadow(ShowcaseRunGalleryBrush brush, Plot plot, double from, double to, double dense, Block grass, Block tall, Block... flowers) {
		SimplexNoise drift = new SimplexNoise(RandomSource.create(62));
		SimplexNoise kind = new SimplexNoise(RandomSource.create(63));
		int out = (int) Math.ceil(to);
		for (int x = plot.west() - out; x <= plot.east() + out; x++)
			for (int z = plot.north() - out; z <= plot.south() + out; z++) {
				double away = plot.away(x, z);
				if (away < from || away > to)
					continue;
				int y = brush.top(x, z);
				double roll = brush.random.nextDouble() / dense;
				if (flowers.length > 0 && drift.getValue(x * 0.11, z * 0.11) > 0.3 && roll < 0.5) {
					double which = (kind.getValue(x * 0.05, z * 0.05) + 1) / 2;
					brush.plant(x, y, z, flowers[Mth.clamp((int) (which * flowers.length), 0, flowers.length - 1)]);
				} else if (roll < 0.42)
					brush.plant(x, y, z, grass);
				else if (roll < 0.47)
					brush.plant(x, y, z, tall);
			}
	}
}
