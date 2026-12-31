package com.createengines.client;

import static com.createengines.client.ShowcaseRunGalleryBrush.facing;
import static com.createengines.client.ShowcaseRunGalleryBrush.log;

import com.createengines.client.ShowcaseRunGalleryEngines.Plinth;
import com.createengines.client.ShowcaseRunGalleryGround.Plot;
import com.createengines.client.ShowcaseRunGalleryProps.Roofing;
import com.createengines.content.CasingPaint;

import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * The first engine's place: a farmyard. A red barn with a hayloft and a grain store stand behind it, and wheat, a kitchen garden and a
 * paddock round the yard. Part of {@link ShowcaseRunGallery}.
 */
final class ShowcaseRunGalleryFarm {

	private static final Plot YARD = new Plot(-8, 34, -8, 30);
	/** The barn: its ridge runs away from the yard at {@code BARN_X}, its doors are at {@code BARN_Z}. */
	private static final int BARN_X = 8;
	private static final int BARN_Z = 14;
	private static final int BARN_BACK = 27;
	private static final int BARN_HALF = 6;
	private static final int WALL = 6;
	private static final int[] GAMBREL = {15, 14, 13, 12, 11, 9, 7, 6};
	private static final Block RED = Blocks.MANGROVE_PLANKS;
	private static final Block TRIM = Blocks.MUSHROOM_STEM;

	private ShowcaseRunGalleryFarm() {
	}

	static void land(ShowcaseRunGalleryBrush brush) {
		ShowcaseRunGalleryGround.level(brush, YARD, 14, 10, (x, z, away, patch, random) -> {
			if (away > 5)
				return null;
			boolean yard = z < BARN_Z + 1 && x < 15 + 2 * patch && z > -7 + patch;
			if (!yard)
				return Blocks.GRASS_BLOCK.defaultBlockState();
			double worn = patch + 0.35 * random.nextDouble();
			return (worn > 0.62 ? Blocks.GRAVEL : worn > 0.15 ? Blocks.DIRT_PATH : worn > -0.35 ? Blocks.COARSE_DIRT
				: worn > -0.6 ? Blocks.ROOTED_DIRT : Blocks.GRASS_BLOCK).defaultBlockState();
		});
	}

	static void build(ShowcaseRunGalleryBrush brush, net.minecraft.server.level.ServerPlayer player) {
		ShowcaseRunGalleryEngines.first(brush, new Plinth(Blocks.COBBLESTONE, Blocks.SPRUCE_PLANKS, Blocks.STONE_BRICKS, Blocks.MOSSY_STONE_BRICKS,
			Blocks.COBBLESTONE_STAIRS, CasingPaint.NONE));
		ShowcaseRunGalleryProps.kit(brush, 7, 1, -1, "red");
		brush.set(-1, 1, 5, Blocks.POTTED_OXEYE_DAISY);
		ShowcaseRunGalleryProps.cans(brush, 5, 1, 5, 2, Direction.NORTH);
		barn(brush);
		silo(brush, 21, 20);
		wheat(brush);
		garden(brush);
		yard(brush);
		trees(brush);
		ShowcaseRunGalleryGround.meadow(brush, YARD, 0, 40, 1, Blocks.SHORT_GRASS, Blocks.TALL_GRASS, Blocks.POPPY, Blocks.OXEYE_DAISY,
			Blocks.CORNFLOWER, Blocks.DANDELION);
	}

	private static void barn(ShowcaseRunGalleryBrush brush) {
		int west = BARN_X - BARN_HALF;
		int east = BARN_X + BARN_HALF;
		for (int z = BARN_Z; z <= BARN_BACK; z++)
			for (int x : new int[] {west, east})
				wall(brush, x, z, (z - BARN_Z) % 4 == 1 || z == BARN_BACK, (z - BARN_Z) % 4 == 3);
		for (int x = west; x <= east; x++)
			for (int z : new int[] {BARN_Z, BARN_BACK})
				wall(brush, x, z, x == west || x == east, false);
		for (int x = west + 1; x < east; x++)
			for (int z = BARN_Z + 1; z < BARN_BACK; z++)
				brush.set(x, -1, z, Blocks.SPRUCE_PLANKS);
		int[] roof = GAMBREL;
		for (int end : new int[] {BARN_Z, BARN_BACK})
			ShowcaseRunGalleryProps.gable(brush, false, BARN_X, end, BARN_HALF, WALL, roof, RED);
		ShowcaseRunGalleryProps.roof(brush, false, BARN_X, BARN_Z - 1, BARN_BACK + 1, roof,
			new Roofing(Blocks.DEEPSLATE_TILE_STAIRS, Blocks.DEEPSLATE_TILES, Blocks.DEEPSLATE_TILE_SLAB, TRIM));
		front(brush);
		// A cupola on the ridge with a vane
		int z = (BARN_Z + BARN_BACK) / 2;
		for (int x = BARN_X - 1; x <= BARN_X + 1; x++)
			for (int dz = -1; dz <= 1; dz++) {
				brush.set(x, 14, z + dz, TRIM);
				brush.set(x, 15, z + dz, TRIM);
				brush.set(x, 16, z + dz, x == BARN_X || dz == 0 ? Blocks.SPRUCE_TRAPDOOR.defaultBlockState()
					.setValue(BlockStateProperties.OPEN, true)
					.setValue(BlockStateProperties.HORIZONTAL_FACING, dz < 0 ? Direction.NORTH : dz > 0 ? Direction.SOUTH : x < BARN_X ? Direction.WEST
						: Direction.EAST) : log(Blocks.STRIPPED_BIRCH_LOG, Axis.Y));
				brush.slab(x, 17, z + dz, Blocks.DEEPSLATE_TILE_SLAB, false);
			}
		brush.set(BARN_X, 17, z, Blocks.DEEPSLATE_TILES);
		brush.set(BARN_X, 18, z, Blocks.LIGHTNING_ROD);
	}

	/** One column of the barn's side: a stone foot, red boards, white posts, and small windows with white sills. */
	private static void wall(ShowcaseRunGalleryBrush brush, int x, int z, boolean post, boolean window) {
		for (int y = 0; y < WALL; y++)
			brush.set(x, y, z, y == 0 ? brush.pick(Blocks.COBBLESTONE, Blocks.COBBLESTONE, Blocks.MOSSY_COBBLESTONE)
				: post || y == WALL - 1 ? TRIM.defaultBlockState()
					: window && (y == 2 || y == 3) ? Blocks.GLASS_PANE.defaultBlockState() : RED.defaultBlockState());
	}

	/** The end towards the yard: braced doors, one of them open on the hay inside, a loft door over them with its hoist, and lamps. */
	private static void front(ShowcaseRunGalleryBrush brush) {
		int z = BARN_Z;
		// The frame round the doors and the band under the loft
		for (int x = BARN_X - 4; x <= BARN_X + 4; x++) {
			brush.set(x, 5, z, TRIM);
			if (Math.abs(x - BARN_X) == 4)
				for (int y = 0; y < 5; y++)
					brush.set(x, y, z, TRIM);
			else
				for (int y = 0; y < 5; y++)
					brush.set(x, y, z, Blocks.AIR);
		}
		// One leaf is shut, red boards with white rails; the other stands open against the wall
		for (int x = BARN_X - 3; x <= BARN_X - 1; x++)
			for (int y = 0; y < 5; y++) {
				brush.set(x, y, z, y == 0 || y == 4 ? log(Blocks.STRIPPED_SPRUCE_LOG, Axis.X) : log(Blocks.STRIPPED_MANGROVE_LOG, Axis.Y));
			}
		for (int y = 0; y < 4; y++) {
			brush.shutter(BARN_X + 4, y, z - 1, Blocks.MANGROVE_TRAPDOOR, Direction.NORTH);
			brush.shutter(BARN_X + 5, y, z - 1, Blocks.MANGROVE_TRAPDOOR, Direction.NORTH);
		}
		// Bales inside, and a lantern over them
		for (int x = BARN_X - 2; x <= BARN_X + 4; x++)
			for (int y = 0; y < 4; y++)
				if (y < 2 + (x & 1) + (x > BARN_X + 2 ? 1 : 0))
					brush.set(x, y, z + 5 + (y > 1 ? 1 : 0), log(Blocks.HAY_BLOCK, y % 2 == 0 ? Axis.X : Axis.Z));
		for (int x = BARN_X - 5; x <= BARN_X + 5; x++)
			for (int dz = 1; dz < BARN_BACK - BARN_Z; dz++)
				brush.set(x, 6, z + dz, Blocks.SPRUCE_PLANKS);
		brush.hang(BARN_X + 1, 4, z + 3, Blocks.LANTERN);
		brush.light(BARN_X + 1, 3, z + 2, 13);
		// The loft
		for (int x = BARN_X - 1; x <= BARN_X + 1; x++)
			for (int y = 7; y <= 9; y++)
				brush.set(x, y, z, Blocks.AIR);
		for (int y = 7; y <= 9; y++) {
			brush.set(BARN_X - 2, y, z, TRIM);
			brush.set(BARN_X + 2, y, z, TRIM);
		}
		for (int x = BARN_X - 2; x <= BARN_X + 2; x++)
			brush.set(x, 10, z, TRIM);
		for (int x = BARN_X - 1; x <= BARN_X + 1; x++) {
			brush.set(x, 7, z + 1, log(Blocks.HAY_BLOCK, Axis.X));
			if (x != BARN_X)
				brush.set(x, 8, z + 1, log(Blocks.HAY_BLOCK, Axis.Z));
		}
		brush.set(BARN_X - 1, 7, z, log(Blocks.HAY_BLOCK, Axis.Z));
		brush.beam(BARN_X, 11, z - 2, BARN_X, z, Blocks.STRIPPED_SPRUCE_LOG);
		for (int y = 8; y <= 10; y++)
			brush.set(BARN_X, y, z - 2, Blocks.CHAIN);
		brush.set(BARN_X, 7, z - 2, log(Blocks.HAY_BLOCK, Axis.X));
		for (int x : new int[] {BARN_X - 5, BARN_X + 6}) {
			brush.set(x, 4, z - 1, facing(Blocks.SPRUCE_STAIRS, Direction.SOUTH)
				.setValue(BlockStateProperties.HALF, net.minecraft.world.level.block.state.properties.Half.TOP));
			brush.hang(x, 3, z - 1, Blocks.LANTERN);
		}
	}

	/** A round grain store with bands of iron, a shallow domed cap and a ladder. */
	private static void silo(ShowcaseRunGalleryBrush brush, int x, int z) {
		Block band = ShowcaseRunGalleryProps.block("create:industrial_iron_block");
		for (int dx = -3; dx <= 3; dx++)
			for (int dz = -3; dz <= 3; dz++) {
				double off = Math.hypot(dx, dz);
				if (off > 3.3)
					continue;
				for (int y = 0; y < 13; y++)
					if (off > 2.2)
						brush.set(x + dx, y, z + dz, y == 0 ? Blocks.STONE_BRICKS : y % 4 == 0 ? band : Blocks.LIGHT_GRAY_CONCRETE);
				for (int y = 13; y < 16; y++)
					if (off < 3.4 - (y - 13) * 1.05)
						brush.set(x + dx, y, z + dz, off < 3.4 - (y - 12) * 1.05 ? Blocks.DEEPSLATE_TILES : Blocks.DEEPSLATE_TILE_SLAB);
			}
		for (int y = 0; y < 13; y++)
			brush.set(x - 4, y, z, facing(Blocks.LADDER, Direction.WEST));
	}

	/** Ripe wheat in long rows with a furrow of water, behind a fence on the yard's east side. */
	private static void wheat(ShowcaseRunGalleryBrush brush) {
		for (int x = 17; x <= 33; x++)
			for (int z = -6; z <= 13; z++) {
				if (x == 25) {
					brush.set(x, -1, z, z == -6 || z == 13 ? Blocks.GRASS_BLOCK : Blocks.WATER);
					continue;
				}
				brush.set(x, -1, z, Blocks.FARMLAND.defaultBlockState()
					.setValue(BlockStateProperties.MOISTURE, 7));
				brush.raw(x, 0, z, Blocks.WHEAT.defaultBlockState()
					.setValue(BlockStateProperties.AGE_7, brush.random.nextInt(9) == 0 ? 6 : 7));
			}
		for (int z = -7; z <= 14; z++)
			brush.set(16, 0, z, Blocks.OAK_FENCE);
		for (int x = 16; x <= 34; x++) {
			brush.set(x, 0, -7, Blocks.OAK_FENCE);
			brush.set(x, 0, 14, Blocks.OAK_FENCE);
		}
		brush.set(16, 0, 3, Blocks.OAK_FENCE_GATE.defaultBlockState()
			.setValue(FenceGateBlock.FACING, Direction.EAST)
			.setValue(FenceGateBlock.OPEN, true));
		for (int z : new int[] {2, 4}) {
			brush.set(16, 1, z, Blocks.OAK_FENCE);
			brush.set(16, 2, z, Blocks.LANTERN);
		}
		// Somebody to keep the crows off
		brush.set(21, 1, 4, Blocks.OAK_FENCE);
		brush.set(21, 0, 4, Blocks.OAK_FENCE);
		brush.set(21, 2, 4, log(Blocks.HAY_BLOCK, Axis.Y));
		brush.set(21, 3, 4, facing(Blocks.CARVED_PUMPKIN, Direction.WEST));
		for (int z : new int[] {3, 5})
			brush.set(21, 2, z, Blocks.OAK_FENCE);
	}

	/** Pumpkins and greens in beds along the barn's west side. */
	private static void garden(ShowcaseRunGalleryBrush brush) {
		Block[] rows = {Blocks.CARROTS, Blocks.BEETROOTS, Blocks.POTATOES};
		for (int z = 16; z <= 25; z++)
			for (int x = -6; x <= -1; x++) {
				boolean bed = (x + 6) % 3 != 2;
				brush.set(x, -1, z, bed ? Blocks.FARMLAND.defaultBlockState()
					.setValue(BlockStateProperties.MOISTURE, 7) : Blocks.DIRT_PATH.defaultBlockState());
				if (!bed)
					continue;
				Block crop = rows[Math.floorMod(z / 3, 3)];
				brush.raw(x, 0, z, crop == Blocks.BEETROOTS ? crop.defaultBlockState()
					.setValue(BlockStateProperties.AGE_3, 3) : crop.defaultBlockState()
						.setValue(BlockStateProperties.AGE_7, 7));
			}
	}

	private static void yard(ShowcaseRunGalleryBrush brush) {
		// Bales thrown down by the doors
		int[][] bales = {{12, 0, 9}, {13, 0, 9}, {12, 0, 10}, {13, 1, 9}, {14, 0, 11}};
		for (int[] bale : bales)
			brush.set(bale[0], bale[1], bale[2], log(Blocks.HAY_BLOCK, bale[2] % 2 == 0 ? Axis.X : Axis.Z));
		brush.set(12, 1, 10, Blocks.HAY_BLOCK);
		// Oil and fuel to hand
		ShowcaseRunGalleryProps.barrels(brush, 10, 0, 1, Direction.WEST);
		ShowcaseRunGalleryProps.cans(brush, 10, 0, 4, 2, Direction.NORTH);
		brush.set(12, 0, 3, Blocks.CRAFTING_TABLE);
		// A trough, and a cart of pumpkins on its way to the barn
		for (int x = 0; x <= 2; x++)
			brush.set(x, 0, 11, Blocks.WATER_CAULDRON.defaultBlockState()
				.setValue(BlockStateProperties.LEVEL_CAULDRON, 3));
		cart(brush, 11, 6);
		for (int[] churn : new int[][] {{0, 12}, {-1, 12}, {-1, 13}})
			brush.set(churn[0], 0, churn[1], Blocks.DECORATED_POT);
		ShowcaseRunGalleryProps.woodpile(brush, 1, 0, 14, 4, 3, Blocks.OAK_LOG, Axis.X);
		ShowcaseRunGalleryProps.lamp(brush, -5, 0, 10, 4, Blocks.COBBLESTONE_WALL, Blocks.OAK_FENCE, Blocks.LANTERN, Direction.EAST);
		ShowcaseRunGalleryProps.animal(brush, EntityType.CHICKEN, 9.5, 0, 8.6, 130);
		ShowcaseRunGalleryProps.animal(brush, EntityType.CHICKEN, 8.2, 0, 9.8, 40);
		ShowcaseRunGalleryProps.animal(brush, EntityType.CHICKEN, 11.3, 0, -1.4, 200);
		ShowcaseRunGalleryProps.animal(brush, EntityType.COW, 1.5, 0, 12.8, 170);
	}

	private static void cart(ShowcaseRunGalleryBrush brush, int x, int z) {
		for (int dx = 0; dx < 3; dx++)
			brush.slab(x + dx, 0, z, Blocks.SPRUCE_SLAB, true);
		for (int dx = 0; dx < 3; dx++)
			brush.set(x + dx, 1, z, dx == 1 ? Blocks.PUMPKIN : Blocks.MELON);
		for (int dx : new int[] {0, 2})
			for (int side : new int[] {-1, 1})
				brush.shutter(x + dx, 0, z + side, Blocks.DARK_OAK_TRAPDOOR, side < 0 ? Direction.NORTH : Direction.SOUTH);
		brush.set(x - 1, 0, z, Blocks.OAK_FENCE);
	}

	private static void trees(ShowcaseRunGalleryBrush brush) {
		brush.tree(-3, 0, 29, 7, Blocks.OAK_LOG, Blocks.OAK_LEAVES, 4.2);
		brush.tree(29, 0, 22, 8, Blocks.OAK_LOG, Blocks.OAK_LEAVES, 4.6);
		brush.tree(36, brush.top(36, 8), 8, 6, Blocks.OAK_LOG, Blocks.OAK_LEAVES, 3.6);
		ShowcaseRunGalleryProps.bush(brush, 15, 16, 1.6, Blocks.OAK_LEAVES);
		ShowcaseRunGalleryProps.bush(brush, 26, 16, 1.9, Blocks.OAK_LEAVES, Blocks.OAK_LEAVES, Blocks.AZALEA_LEAVES);
	}
}
