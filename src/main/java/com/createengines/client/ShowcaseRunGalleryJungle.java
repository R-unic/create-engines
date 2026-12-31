package com.createengines.client;

import static com.createengines.client.ShowcaseRunGalleryBrush.leaves;
import static com.createengines.client.ShowcaseRunGalleryBrush.log;
import static com.createengines.client.ShowcaseRunGalleryBrush.stair;
import static com.createengines.client.ShowcaseRunGalleryProps.block;

import com.createengines.client.ShowcaseRun.Fuel;
import com.createengines.client.ShowcaseRun.Kit;
import com.createengines.client.ShowcaseRunGalleryEngines.Plinth;
import com.createengines.client.ShowcaseRunGalleryGround.Plot;
import com.createengines.content.CasingPaint;
import com.createengines.content.tool.BankBuilderItem.Layout;

import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The variable-turbo four's place: a camp in the jungle, in front of an overgrown stepped temple with water falling from its side into
 * a pool. Part of {@link ShowcaseRunGallery}.
 */
final class ShowcaseRunGalleryJungle {

	private static final Plot PLOT = new Plot(-9, 34, -9, 34);
	/** The temple's middle, how far its lowest step reaches, how high a step is and how many there are. */
	private static final int X = 21;
	private static final int Z = 22;
	private static final int REACH = 11;
	private static final int STEP = 3;
	private static final int STEPS = 4;
	private static final Block[] STONE = {Blocks.MOSSY_STONE_BRICKS, Blocks.MOSSY_STONE_BRICKS, Blocks.STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS,
		Blocks.MOSSY_COBBLESTONE};

	private ShowcaseRunGalleryJungle() {
	}

	static void land(ShowcaseRunGalleryBrush brush) {
		ShowcaseRunGalleryGround.level(brush, PLOT, 10, 0, (x, z, away, patch, random) -> {
			if (away > 5)
				return null;
			boolean court = x > -6 + 2 * patch && x < 16 && z > -5 + patch && z < 17;
			double worn = patch + 0.5 * random.nextDouble();
			if (court && worn < 0.6)
				return (worn < -0.35 ? Blocks.MOSS_BLOCK : random.nextInt(4) == 0 ? Blocks.STONE_BRICKS : random.nextInt(4) == 0
					? Blocks.CRACKED_STONE_BRICKS : Blocks.MOSSY_STONE_BRICKS).defaultBlockState();
			return (worn > 0.7 ? Blocks.PODZOL : worn < -0.3 ? Blocks.MOSS_BLOCK : Blocks.GRASS_BLOCK).defaultBlockState();
		});
	}

	static void build(ShowcaseRunGalleryBrush brush, ServerPlayer player) {
		ShowcaseRunGalleryEngines.banked(brush, player, Layout.INLINE, 4, new Kit(Fuel.DIESEL, 1, true, 0, false, true, false), Direction.UP, false,
			new Plinth(Blocks.MOSSY_STONE_BRICKS, Blocks.STONE_BRICKS, Blocks.STONE_BRICKS, Blocks.MOSSY_STONE_BRICKS,
				Blocks.MOSSY_STONE_BRICK_STAIRS, CasingPaint.ORANGE));
		brush.set(10, 1, 2, Blocks.DECORATED_POT);
		brush.set(10, 1, 3, brush.barrel(Direction.WEST));
		brush.set(9, 1, 2, Blocks.LANTERN);
		ShowcaseRunGalleryProps.fillLight(brush, 4, 0, 9, 10, 10);
		temple(brush);
		water(brush);
		pillars(brush);
		camp(brush);
		growth(brush);
	}

	/** Four broad steps with a stair up the front corner side, a shrine on the top with a light in it. */
	private static void temple(ShowcaseRunGalleryBrush brush) {
		for (int step = 0; step < STEPS; step++) {
			int out = REACH - step * 2 - (step > 0 ? 1 : 0);
			for (int dx = -out; dx <= out; dx++)
				for (int dz = -out; dz <= out; dz++) {
					boolean edge = Math.max(Math.abs(dx), Math.abs(dz)) == out;
					for (int up = 0; up < STEP; up++)
						brush.set(X + dx, step * STEP + up, Z + dz, edge && up == STEP - 1 ? brush.pick(Blocks.CHISELED_STONE_BRICKS, Blocks.STONE_BRICKS,
							Blocks.MOSSY_STONE_BRICKS) : brush.pick(STONE));
					// Time has had a few of the corners off
					if (edge && brush.random.nextInt(11) == 0)
						brush.set(X + dx, step * STEP + STEP - 1, Z + dz, Blocks.AIR);
				}
		}
		// The stairs, up its west face between two low walls
		int top = STEPS * STEP;
		for (int y = 0; y < top; y++) {
			int x = X - REACH - 2 + y;
			for (int dz = -1; dz <= 1; dz++) {
				for (int under = 0; under < y; under++)
					brush.set(x, under, Z + dz, STONE);
				for (int over = y + 1; over < y + 5; over++)
					brush.set(x, over, Z + dz, Blocks.AIR);
				brush.set(x, y, Z + dz, stair(brush.random.nextInt(3) == 0 ? Blocks.STONE_BRICK_STAIRS : Blocks.MOSSY_STONE_BRICK_STAIRS, Direction.EAST, false));
			}
			for (int side : new int[] {-2, 2})
				for (int under = 0; under <= y + 1; under++)
					brush.set(x, under, Z + side, under == y + 1 ? brush.pick(Blocks.STONE_BRICK_SLAB, Blocks.MOSSY_STONE_BRICK_SLAB) : brush.pick(STONE));
		}
		int reach = 3;
		for (int dx = -reach; dx <= reach; dx++)
			for (int dz = -reach; dz <= reach; dz++) {
				int out = Math.max(Math.abs(dx), Math.abs(dz));
				boolean pillar = Math.abs(dx) == Math.abs(dz) && out == reach || out == reach && (dx == 0 && dz > 0 || dz == 0 && dx > 0)
					|| out == reach && Math.min(Math.abs(dx), Math.abs(dz)) == 2;
				if (pillar)
					for (int y = 0; y < 4; y++)
						brush.set(X + dx, top + y, Z + dz, y == 0 || y == 3 ? Blocks.CHISELED_STONE_BRICKS : Blocks.STONE_BRICKS);
				brush.set(X + dx, top + 4, Z + dz, out == reach ? brush.pick(STONE) : brush.pick(Blocks.STONE_BRICKS));
				if (out < reach)
					brush.set(X + dx, top + 5, Z + dz, out == reach - 1 ? brush.pick(Blocks.MOSSY_STONE_BRICK_SLAB, Blocks.STONE_BRICK_SLAB) : brush.pick(STONE));
			}
		brush.set(X, top, Z, Blocks.GOLD_BLOCK);
		brush.set(X, top + 1, Z, Blocks.OCHRE_FROGLIGHT);
	}

	/** A spring in the temple's third step, falling to a pool at its foot. */
	private static void water(ShowcaseRunGalleryBrush brush) {
		int z = Z - REACH - 4;
		int x = X + 3;
		for (int dx = -5; dx <= 6; dx++)
			for (int dz = -3; dz <= 3; dz++) {
				double off = Math.hypot(dx / 1.6, dz) + 0.5 * Math.sin(dx);
				if (off < 2.9) {
					brush.set(x + dx, -1, z + dz, Blocks.WATER);
					brush.set(x + dx, -2, z + dz, off < 2 ? Blocks.WATER : Blocks.CLAY);
					brush.set(x + dx, -3, z + dz, Blocks.CLAY);
					if (brush.random.nextInt(8) == 0)
						brush.raw(x + dx, 0, z + dz, Blocks.LILY_PAD.defaultBlockState());
				} else if (off < 4 && brush.free(x + dx, 0, z + dz))
					brush.set(x + dx, 0, z + dz, brush.pick(Blocks.MOSSY_COBBLESTONE, Blocks.MOSSY_STONE_BRICK_SLAB, Blocks.MOSS_CARPET, Blocks.MOSS_CARPET));
			}
		// It falls down the faces of the steps; each is a source, so it keeps its shape
		int[] face = {REACH, REACH - 3, REACH - 5};
		for (int step = 0; step < face.length; step++)
			for (int dx = 0; dx <= 1; dx++) {
				int front = Z - face[step] - 1;
				int inner = step + 1 < face.length ? Z - face[step + 1] - 1 : front + 1;
				for (int y = step * STEP; y < (step + 1) * STEP; y++)
					brush.level.setBlock(brush.pos(x + dx, y, front), Blocks.WATER.defaultBlockState()
						.setValue(net.minecraft.world.level.block.LiquidBlock.LEVEL, 8), Block.UPDATE_CLIENTS);
				for (int run = front; run <= inner; run++)
					brush.level.setBlock(brush.pos(x + dx, (step + 1) * STEP, run), Blocks.WATER.defaultBlockState()
						.setValue(net.minecraft.world.level.block.LiquidBlock.LEVEL, run == front ? 1 : 0), Block.UPDATE_CLIENTS);
			}
	}

	/** What is left of a colonnade along the court. */
	private static void pillars(ShowcaseRunGalleryBrush brush) {
		int[][] stand = {{4, 15, 6}, {-3, 15, 3}, {-6, 8, 5}, {15, -2, 6}, {15, 4, 2}, {8, -8, 4}};
		for (int[] pillar : stand) {
			for (int dx = -1; dx <= 1; dx++)
				for (int dz = -1; dz <= 1; dz++)
					brush.set(pillar[0] + dx, 0, pillar[1] + dz, dx == 0 && dz == 0 ? Blocks.STONE_BRICKS : Blocks.MOSSY_STONE_BRICK_SLAB);
			for (int y = 1; y < pillar[2]; y++)
				brush.set(pillar[0], y, pillar[1], y == pillar[2] - 1 && pillar[2] > 4 ? brush.pick(Blocks.CHISELED_STONE_BRICKS) : brush.pick(STONE));
			for (Direction side : Direction.Plane.HORIZONTAL)
				if (brush.random.nextInt(2) == 0)
					brush.creeper(pillar[0] + side.getStepX(), pillar[2] - 1, pillar[1] + side.getStepZ(), side.getOpposite(), 1 + brush.random.nextInt(4));
		}
		// One that fell
		for (int i = 0; i < 4; i++)
			brush.set(8 + i, 0, 14, i == 3 ? brush.pick(Blocks.CHISELED_STONE_BRICKS) : brush.pick(STONE));
	}

	/** Two tents, a table of maps, boxes and lanterns. */
	private static void camp(ShowcaseRunGalleryBrush brush) {
		tent(brush, 12, -7, Blocks.WHITE_WOOL, Blocks.ORANGE_WOOL);
		brush.set(13, 0, 9, Blocks.CARTOGRAPHY_TABLE);
		brush.set(14, 0, 9, Blocks.SPRUCE_PLANKS);
		brush.set(14, 1, 9, Blocks.LANTERN);
		ShowcaseRunGalleryProps.barrels(brush, 13, 0, 12, Direction.WEST);
		ShowcaseRunGalleryProps.cans(brush, 4, 0, 11, 3, Direction.NORTH);
		brush.set(9, 0, 12, block("create:copper_backtank"));
		ShowcaseRunGalleryProps.lamp(brush, -4, 0, 12, 4, Blocks.MOSSY_COBBLESTONE_WALL, Blocks.JUNGLE_FENCE, Blocks.LANTERN, Direction.EAST);
		ShowcaseRunGalleryProps.lamp(brush, 13, 0, 1, 4, Blocks.MOSSY_COBBLESTONE_WALL, Blocks.JUNGLE_FENCE, Blocks.LANTERN, Direction.WEST);
		ShowcaseRunGalleryProps.animal(brush, EntityType.PARROT, 13.5, 2, 12.5, 130);
		ShowcaseRunGalleryProps.animal(brush, EntityType.PARROT, 10.5, 1, 14.5, 160);
	}

	private static void tent(ShowcaseRunGalleryBrush brush, int x, int z, Block one, Block other) {
		for (int dz = 0; dz < 5; dz++)
			for (int c = -2; c <= 2; c++)
				brush.set(x + c, 3 - Math.abs(c) - (Math.abs(c) == 2 ? 1 : 0), z + dz, dz % 2 == 0 ? one : other);
		for (int dz : new int[] {0, 4})
			for (int y = 0; y < 3; y++)
				brush.set(x, y, z + dz, Blocks.JUNGLE_FENCE);
	}

	/** Big trees with hanging vines behind and beside, broad leaves, bamboo, melons, and creepers over the stone. */
	private static void growth(ShowcaseRunGalleryBrush brush) {
		int[][] trees = {{3, 25, 17}, {36, 8, 19}, {35, 33, 20}, {-10, 18, 16}, {6, 36, 18}, {-12, -4, 17}, {30, -10, 18}};
		for (int[] tree : trees)
			kapok(brush, tree[0], tree[1], tree[2]);
		BlockState leaf = leaves(Blocks.JUNGLE_LEAVES);
		for (int i = 0; i < 60; i++) {
			int x = brush.random.nextInt(PLOT.west() - 4, PLOT.east() + 5);
			int z = brush.random.nextInt(PLOT.north() - 4, PLOT.south() + 5);
			boolean court = x > -7 && x < 17 && z > -8 && z < 18;
			if (court || Math.abs(x - X) < REACH + 3 && Math.abs(z - Z) < REACH + 5)
				continue;
			brush.lump(x, brush.top(x, z), z, 1.2 + brush.random.nextDouble(), 1 + brush.random.nextDouble(), 1.2 + brush.random.nextDouble(), leaf);
		}
		// Creepers down the temple's faces and moss on its steps
		for (int step = 0; step < STEPS; step++) {
			int out = REACH - step * 2 - (step > 0 ? 1 : 0);
			for (int c = -out; c <= out; c++) {
				int y = step * STEP + STEP - 1;
				if (brush.random.nextInt(3) == 0)
					brush.creeper(X + c, y, Z - out - 1, Direction.SOUTH, 1 + brush.random.nextInt(3));
				if (brush.random.nextInt(3) == 0)
					brush.creeper(X - out - 1, y, Z + c, Direction.EAST, 1 + brush.random.nextInt(3));
				for (int side : new int[] {-out, out - 1})
					if (brush.random.nextInt(4) == 0) {
						brush.add(X + c, y + 1, Z + side, Blocks.MOSS_CARPET);
						brush.add(X + side, y + 1, Z + c, brush.random.nextInt(3) == 0 ? leaf : Blocks.MOSS_CARPET.defaultBlockState());
					}
			}
		}
		for (int[] foot : new int[][] {{16, 13}, {17, 13}, {-7, 12}, {14, 15}, {-8, 3}})
			for (int y = 0; y < 5 + brush.random.nextInt(4); y++)
				if (brush.free(foot[0], y, foot[1]))
					brush.raw(foot[0], y, foot[1], Blocks.BAMBOO.defaultBlockState()
						.setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.BAMBOO_LEAVES,
							y > 2 ? net.minecraft.world.level.block.state.properties.BambooLeaves.LARGE
								: net.minecraft.world.level.block.state.properties.BambooLeaves.SMALL));
		ShowcaseRunGalleryGround.meadow(brush, PLOT, 0, 20, 1.3, Blocks.FERN, Blocks.LARGE_FERN, Blocks.BLUE_ORCHID, Blocks.SHORT_GRASS);
	}

	/** A trunk two thick on spreading roots, with a flat crown high up. */
	private static void kapok(ShowcaseRunGalleryBrush brush, int x, int z, int tall) {
		int y = brush.top(x, z);
		for (int dx = 0; dx <= 1; dx++)
			for (int dz = 0; dz <= 1; dz++)
				brush.post(x + dx, y - 1, y + tall, z + dz, Blocks.JUNGLE_LOG);
		for (int[] root : new int[][] {{-1, 0}, {2, 1}, {0, 2}, {1, -1}})
			brush.post(x + root[0], y - 1, y + brush.random.nextInt(3), z + root[1], Blocks.JUNGLE_WOOD);
		BlockState leaf = leaves(Blocks.JUNGLE_LEAVES);
		brush.lump(x + 0.5, y + tall + 1, z + 0.5, 6.2, 2, 6.2, leaf);
		brush.lump(x + 0.5, y + tall + 2.6, z + 0.5, 3.8, 1.4, 3.8, leaf);
		for (int i = 0; i < 3; i++) {
			double turn = brush.random.nextDouble() * Math.PI * 2;
			int high = tall - 5 - i;
			for (int out = 1; out <= 3; out++)
				brush.raw(x + (int) Math.round(Math.cos(turn) * out), y + high, z + (int) Math.round(Math.sin(turn) * out), log(Blocks.JUNGLE_WOOD, Axis.Y));
			brush.lump(x + Math.cos(turn) * 4, y + high + 1, z + Math.sin(turn) * 4, 2.6, 1.3, 2.6, leaf);
		}
		for (int up = 2; up < tall; up++)
			for (Direction side : Direction.Plane.HORIZONTAL)
				if (brush.random.nextInt(4) == 0)
					brush.creeper(x + (side == Direction.EAST ? 2 : side == Direction.WEST ? -1 : 0), y + up,
						z + (side == Direction.SOUTH ? 2 : side == Direction.NORTH ? -1 : 0), side.getOpposite(), 2);
	}
}
