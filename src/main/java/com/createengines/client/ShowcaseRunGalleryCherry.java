package com.createengines.client;

import static com.createengines.client.ShowcaseRunGalleryBrush.facing;
import static com.createengines.client.ShowcaseRunGalleryBrush.log;
import static com.createengines.client.ShowcaseRunGalleryBrush.stair;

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
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PinkPetalsBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * The flat six's place: a garden under cherry trees, with a tea house, a red gate, a pond crossed by a bridge, and raked gravel. Part
 * of {@link ShowcaseRunGallery}.
 */
final class ShowcaseRunGalleryCherry {

	private static final Plot PLOT = new Plot(-10, 30, -9, 28);
	/** The tea house's middle, and how far its floor reaches from there. */
	private static final int HOUSE_X = 19;
	private static final int HOUSE_Z = 21;
	private static final int REACH = 6;
	private static final int POND_X = 20;
	private static final int POND_Z = 5;
	private static final Block RED = Blocks.MANGROVE_PLANKS;

	private ShowcaseRunGalleryCherry() {
	}

	private static double pond(int x, int z) {
		return Math.hypot((x - POND_X) / 1.25, (z - POND_Z) / 1.05) + 0.9 * Math.sin(x * 0.7) * Math.cos(z * 0.6);
	}

	static void land(ShowcaseRunGalleryBrush brush) {
		ShowcaseRunGalleryGround.level(brush, PLOT, 14, 0, (x, z, away, patch, random) -> {
			if (away > 6)
				return null;
			// Raked gravel round the engine, stone set in moss beyond it
			boolean raked = x > -5 && x < 13 && z > -3 && z < 13;
			if (raked)
				return (Math.floorMod(Math.max(Math.abs(x - 4) - 5, Math.abs(z - 5)), 2) == 0 ? Blocks.LIGHT_GRAY_CONCRETE_POWDER
					: Blocks.WHITE_CONCRETE_POWDER).defaultBlockState();
			boolean path = Math.abs(z - 15 - Math.sin(x * 0.4) * 1.5) < 1.3 && x < 16 || Math.abs(x + 6) < 1.4 && z < 16;
			if (path && random.nextInt(5) > 0)
				return (random.nextInt(3) == 0 ? Blocks.COBBLESTONE : random.nextInt(3) == 0 ? Blocks.ANDESITE : Blocks.STONE).defaultBlockState();
			return (patch > 0.35 ? Blocks.MOSS_BLOCK : Blocks.GRASS_BLOCK).defaultBlockState();
		});
	}

	static void build(ShowcaseRunGalleryBrush brush, ServerPlayer player) {
		ShowcaseRunGalleryEngines.banked(brush, player, Layout.FLAT, 3, Kit.plain(Fuel.GASOLINE), Direction.NORTH, false,
			new Plinth(Blocks.DARK_OAK_PLANKS, Blocks.SPRUCE_PLANKS, Blocks.POLISHED_DEEPSLATE, Blocks.DEEPSLATE_TILES, Blocks.DARK_OAK_STAIRS,
				CasingPaint.RED));
		// A lamp on a stone, and little trees in pots
		brush.set(9, 1, 2, Blocks.CHISELED_DEEPSLATE);
		brush.set(9, 2, 2, Blocks.LANTERN);
		brush.set(8, 1, 2, Blocks.POTTED_CHERRY_SAPLING);
		brush.set(9, 1, 3, Blocks.POTTED_BAMBOO);
		water(brush);
		bridge(brush);
		house(brush);
		gate(brush, 7, 17);
		for (int[] stone : new int[][] {{-3, 13}, {12, 13}, {12, -3}, {13, 24}})
			stoneLantern(brush, stone[0], stone[1]);
		trees(brush);
		petals(brush);
	}

	private static void water(ShowcaseRunGalleryBrush brush) {
		for (int x = POND_X - 12; x <= POND_X + 12; x++)
			for (int z = POND_Z - 10; z <= POND_Z + 10; z++) {
				double off = pond(x, z);
				if (x < 13 || off > 7)
					continue;
				if (off < 6) {
					int deep = off < 4.5 ? 3 : 2;
					for (int y = -1; y >= -deep; y--)
						brush.set(x, y, z, y == -deep ? brush.pick(Blocks.GRAVEL, Blocks.SAND, Blocks.CLAY) : Blocks.WATER.defaultBlockState());
					if (off > 2.5 && brush.random.nextInt(9) == 0 && z < POND_Z + 1)
						brush.raw(x, 0, z, Blocks.LILY_PAD.defaultBlockState());
				} else if (brush.random.nextInt(3) == 0)
					ShowcaseRunGalleryProps.rock(brush, x, z, 0.8, Blocks.STONE, Blocks.ANDESITE, Blocks.MOSSY_COBBLESTONE);
				else if (brush.random.nextInt(3) == 0)
					brush.plant(x, 0, z, Blocks.FERN);
			}
		for (int i = 0; i < 4; i++) {
			Mob fish = i % 2 == 0 ? EntityType.TROPICAL_FISH.create(brush.level) : EntityType.SALMON.create(brush.level);
			fish.moveTo(brush.at.getX() + POND_X - 2 + i * 1.3, brush.at.getY() - 0.9, brush.at.getZ() + POND_Z - 1.5 + i % 3, i * 70, 0);
			fish.setPersistenceRequired();
			brush.level.addFreshEntity(fish);
		}
	}

	/** An arched red bridge over the pond, north to south. */
	private static void bridge(ShowcaseRunGalleryBrush brush) {
		int[] rise = {0, 1, 2, 2, 3, 3, 3, 2, 2, 1, 0};
		int z0 = POND_Z - 5;
		for (int i = 0; i < rise.length * 1; i++) {
			int z = z0 + i;
			int half = rise[i];
			for (int dx = -1; dx <= 1; dx++) {
				int x = POND_X + dx;
				brush.slab(x, half / 2, z, Blocks.MANGROVE_SLAB, half % 2 == 1);
			}
			for (int side : new int[] {-2, 2}) {
				brush.slab(POND_X + side, half / 2, z, Blocks.MANGROVE_SLAB, half % 2 == 1);
				if (i % 5 == 0) {
					brush.set(POND_X + side, half / 2 + 1, z, log(Blocks.STRIPPED_MANGROVE_LOG, Axis.Y));
					brush.slab(POND_X + side, half / 2 + 2, z, Blocks.DARK_OAK_SLAB, false);
				} else
					brush.set(POND_X + side, half / 2 + 1, z, Blocks.MANGROVE_FENCE);
			}
		}
	}

	/** A tea house on a stone foot: paper walls between dark posts, open to the garden, under two hipped roofs with turned-up corners. */
	private static void house(ShowcaseRunGalleryBrush brush) {
		for (int dx = -REACH; dx <= REACH; dx++)
			for (int dz = -REACH; dz <= REACH; dz++) {
				int x = HOUSE_X + dx;
				int z = HOUSE_Z + dz;
				int out = Math.max(Math.abs(dx), Math.abs(dz));
				brush.set(x, 0, z, out == REACH ? Blocks.STONE_BRICKS : Blocks.STRIPPED_DARK_OAK_WOOD);
				if (out != REACH - 1)
					continue;
				boolean post = Math.abs(dx) == Math.abs(dz) || Math.abs(dx) == 2 && Math.abs(dz) == out || Math.abs(dz) == 2 && Math.abs(dx) == out;
				boolean open = dz == -out && Math.abs(dx) < 2 || dx == -out && Math.abs(dz) < 2;
				for (int y = 1; y <= 4; y++)
					brush.set(x, y, z, post ? log(Blocks.STRIPPED_DARK_OAK_LOG, Axis.Y)
						: open && y < 4 ? Blocks.AIR.defaultBlockState()
							: y == 4 ? Blocks.DARK_OAK_PLANKS.defaultBlockState() : y == 1 ? Blocks.STRIPPED_BIRCH_WOOD.defaultBlockState()
								: Blocks.WHITE_STAINED_GLASS.defaultBlockState());
			}
		for (int dx = -REACH - 1; dx <= REACH + 1; dx++)
			brush.stairs(HOUSE_X + dx, 0, HOUSE_Z - REACH - 1, Blocks.STONE_BRICK_STAIRS, Direction.SOUTH);
		hipped(brush, HOUSE_X, 5, HOUSE_Z, REACH + 1, 4);
		for (int dx = -2; dx <= 2; dx++)
			for (int dz = -2; dz <= 2; dz++)
				if (Math.max(Math.abs(dx), Math.abs(dz)) == 2)
					for (int y = 8; y <= 10; y++)
						brush.set(HOUSE_X + dx, y, HOUSE_Z + dz, Math.abs(dx) == Math.abs(dz) ? log(Blocks.STRIPPED_DARK_OAK_LOG, Axis.Y)
							: y == 9 ? Blocks.WHITE_STAINED_GLASS.defaultBlockState() : RED.defaultBlockState());
		hipped(brush, HOUSE_X, 11, HOUSE_Z, 4, 4);
		brush.set(HOUSE_X, 15, HOUSE_Z, Blocks.DEEPSLATE_TILE_WALL);
		brush.set(HOUSE_X, 16, HOUSE_Z, Blocks.LIGHTNING_ROD);
		brush.set(HOUSE_X, 9, HOUSE_Z, Blocks.OCHRE_FROGLIGHT);
		brush.hang(HOUSE_X, 3, HOUSE_Z, Blocks.LANTERN);
		for (int side : new int[] {-3, 3}) {
			brush.set(HOUSE_X + side, 1, HOUSE_Z + 3, Blocks.OCHRE_FROGLIGHT);
			brush.hang(HOUSE_X + side, 3, HOUSE_Z - REACH, Blocks.LANTERN);
			brush.hang(HOUSE_X - REACH, 3, HOUSE_Z + side, Blocks.LANTERN);
		}
		// A low table with cushions
		brush.set(HOUSE_X, 1, HOUSE_Z, Blocks.DARK_OAK_SLAB);
		for (Direction side : Direction.Plane.HORIZONTAL)
			brush.set(HOUSE_X + 2 * side.getStepX(), 1, HOUSE_Z + 2 * side.getStepZ(), Blocks.RED_CARPET);
	}

	/** A square roof stepping in to a point, its corners turned up. */
	private static void hipped(ShowcaseRunGalleryBrush brush, int x, int y, int z, int reach, int steps) {
		for (int step = 0; step < steps; step++) {
			int out = reach - step;
			for (int dx = -out; dx <= out; dx++)
				for (int dz = -out; dz <= out; dz++) {
					if (Math.max(Math.abs(dx), Math.abs(dz)) != out) {
						if (step == steps - 1)
							brush.set(x + dx, y + step, z + dz, Blocks.DEEPSLATE_TILES);
						continue;
					}
					Direction in = Math.abs(dz) == out ? dz < 0 ? Direction.SOUTH : Direction.NORTH : dx < 0 ? Direction.EAST : Direction.WEST;
					brush.set(x + dx, y + step, z + dz, stair(Blocks.DEEPSLATE_TILE_STAIRS, in, false));
				}
		}
		for (int dx : new int[] {-reach, reach})
			for (int dz : new int[] {-reach, reach}) {
				brush.set(x + dx, y, z + dz, Blocks.DEEPSLATE_TILES);
				brush.slab(x + dx, y + 1, z + dz, Blocks.DEEPSLATE_TILE_SLAB, false);
				brush.slab(x + dx + Integer.signum(dx), y + 1, z + dz + Integer.signum(dz), Blocks.DEEPSLATE_TILE_SLAB, false);
			}
		for (int dx = -reach + 1; dx < reach; dx++)
			for (int side : new int[] {-reach + 1, reach - 1}) {
				brush.add(x + dx, y - 1, z + side, stair(Blocks.MANGROVE_STAIRS, side < 0 ? Direction.SOUTH : Direction.NORTH, true));
				brush.add(x + side, y - 1, z + dx, stair(Blocks.MANGROVE_STAIRS, side < 0 ? Direction.EAST : Direction.WEST, true));
			}
	}

	/** A red gate across the path: two posts, a tie, and a dark lintel wider than both. */
	private static void gate(ShowcaseRunGalleryBrush brush, int x, int z) {
		for (int side : new int[] {-3, 3}) {
			brush.set(x + side, 0, z, Blocks.POLISHED_BLACKSTONE);
			for (int y = 1; y <= 7; y++)
				brush.set(x + side, y, z, log(Blocks.STRIPPED_MANGROVE_LOG, Axis.Y));
		}
		for (int dx = -4; dx <= 4; dx++)
			brush.set(x + dx, 6, z, log(Blocks.STRIPPED_MANGROVE_LOG, Axis.X));
		for (int dx = -5; dx <= 5; dx++) {
			brush.set(x + dx, 8, z, RED);
			brush.slab(x + dx, 9, z, Blocks.DEEPSLATE_TILE_SLAB, false);
		}
		for (int side : new int[] {-6, 6}) {
			brush.slab(x + side, 8, z, Blocks.MANGROVE_SLAB, true);
			brush.slab(x + side, 9, z, Blocks.DEEPSLATE_TILE_SLAB, false);
			brush.set(x + side, 9, z, stair(Blocks.DEEPSLATE_TILE_STAIRS, side < 0 ? Direction.WEST : Direction.EAST, false));
		}
		brush.set(x, 7, z, Blocks.DARK_OAK_PLANKS);
		for (int side : new int[] {-1, 1})
			brush.hang(x + side, 5, z, Blocks.LANTERN);
	}

	private static void stoneLantern(ShowcaseRunGalleryBrush brush, int x, int z) {
		brush.set(x, 0, z, Blocks.CHISELED_STONE_BRICKS);
		brush.set(x, 1, z, Blocks.STONE_BRICK_WALL);
		brush.set(x, 2, z, Blocks.OCHRE_FROGLIGHT);
		for (Direction side : Direction.Plane.HORIZONTAL)
			brush.shutter(x + side.getStepX(), 2, z + side.getStepZ(), Blocks.SPRUCE_TRAPDOOR, side);
		brush.slab(x, 3, z, Blocks.STONE_BRICK_SLAB, false);
	}

	private static void trees(ShowcaseRunGalleryBrush brush) {
		int[][] trees = {{-4, 20, 7}, {2, 25, 8}, {28, 13, 8}, {29, 25, 9}, {30, 0, 7}, {-11, 9, 7}, {-10, -8, 8}, {14, -10, 7}, {11, 28, 8}};
		for (int[] tree : trees)
			brush.tree(tree[0], brush.top(tree[0], tree[1]), tree[1], tree[2], Blocks.CHERRY_LOG, Blocks.CHERRY_LEAVES, 3.9);
		int[][] bushes = {{14, 14}, {25, 13}, {-6, 16}, {12, 16}, {-8, 2}};
		for (int[] bush : bushes)
			ShowcaseRunGalleryProps.bush(brush, bush[0], bush[1], 1.5, Blocks.AZALEA_LEAVES, Blocks.FLOWERING_AZALEA_LEAVES, Blocks.AZALEA_LEAVES);
		for (int z = 14; z <= 27; z++)
			if (brush.random.nextInt(3) > 0)
				for (int y = 0; y < 7 + brush.random.nextInt(4); y++)
					brush.raw(-9 + z % 2, y, z, Blocks.BAMBOO.defaultBlockState()
						.setValue(BlockStateProperties.BAMBOO_LEAVES, y > 3 ? net.minecraft.world.level.block.state.properties.BambooLeaves.LARGE
							: net.minecraft.world.level.block.state.properties.BambooLeaves.NONE));
	}

	/** Fallen blossom, thickest on the grass, a few on the stones. */
	private static void petals(ShowcaseRunGalleryBrush brush) {
		for (int x = PLOT.west() - 12; x <= PLOT.east() + 12; x++)
			for (int z = PLOT.north() - 12; z <= PLOT.south() + 12; z++) {
				int y = brush.top(x, z);
				Block under = brush.state(x, y - 1, z)
					.getBlock();
				boolean turf = under == Blocks.GRASS_BLOCK || under == Blocks.MOSS_BLOCK;
				if (!turf || !brush.free(x, y, z))
					continue;
				int roll = brush.random.nextInt(10);
				if (roll < 4)
					brush.raw(x, y, z, facing(Blocks.PINK_PETALS, Direction.from2DDataValue(brush.random.nextInt(4))).setValue(PinkPetalsBlock.AMOUNT,
						1 + brush.random.nextInt(4)));
				else if (roll < 6)
					brush.plant(x, y, z, Blocks.SHORT_GRASS);
				else if (roll == 6)
					brush.plant(x, y, z, Blocks.FERN);
			}
	}
}
