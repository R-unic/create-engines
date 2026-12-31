package com.createengines.client;

import static com.createengines.client.ShowcaseRunGalleryBrush.facing;
import static com.createengines.client.ShowcaseRunGalleryProps.block;

import com.createengines.client.ShowcaseRun.Fuel;
import com.createengines.client.ShowcaseRun.Kit;
import com.createengines.client.ShowcaseRunGalleryEngines.Plinth;
import com.createengines.client.ShowcaseRunGalleryGround.Plot;
import com.createengines.content.CasingPaint;
import com.createengines.content.tool.BankBuilderItem.Layout;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CECasingBlocks;

import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The V8's place: a filling station on a desert road, with a garage, a canopy over two pumps, a water tower and a pick-up. Part of
 * {@link ShowcaseRunGallery}.
 */
final class ShowcaseRunGalleryCanyon {

	private static final Plot PLOT = new Plot(-18, 30, -18, 24);
	/** The road runs north to south past the station. */
	private static final int ROAD = -14;
	/** The garage's front is at this x, and it reaches from north to south so far. */
	private static final int FRONT = 17;
	private static final int BACK = 28;
	private static final int NORTH = 0;
	private static final int SOUTH = 18;
	private static final int ROOF = 7;
	private static final Block WALL = Blocks.WHITE_TERRACOTTA;
	private static final Block STUCCO = Blocks.SMOOTH_QUARTZ;
	private static final Block STRIPE = Blocks.RED_CONCRETE;

	private ShowcaseRunGalleryCanyon() {
	}

	static void land(ShowcaseRunGalleryBrush brush) {
		ShowcaseRunGalleryGround.level(brush, PLOT, 18, 4, (x, z, away, patch, random) -> {
			int road = Math.abs(x - ROAD);
			if (road <= 3 && away < 14)
				return (road == 0 && Math.floorMod(z, 5) < 3 ? Blocks.YELLOW_CONCRETE : road == 3 ? Blocks.LIGHT_GRAY_CONCRETE
					: random.nextInt(9) == 0 ? Blocks.CYAN_TERRACOTTA : Blocks.GRAY_CONCRETE).defaultBlockState();
			if (away > 3)
				return null;
			boolean apron = x > ROAD + 3 && x < FRONT + 1 && z > -7 + 1.5 * patch && z < 23 + patch;
			if (apron && patch + 0.3 * random.nextDouble() < 0.72) {
				// Slabs of concrete with the joints between them, and sand blown over the odd corner
				boolean joint = Math.floorMod(x, 6) == 0 || Math.floorMod(z, 6) == 0;
				return (joint ? Blocks.CYAN_TERRACOTTA : random.nextInt(7) == 0 ? Blocks.ANDESITE : Blocks.TUFF).defaultBlockState();
			}
			return random.nextInt(6) == 0 ? Blocks.ORANGE_TERRACOTTA.defaultBlockState() : Blocks.RED_SAND.defaultBlockState();
		});
	}

	static void build(ShowcaseRunGalleryBrush brush, ServerPlayer player) {
		ShowcaseRunGalleryEngines.banked(brush, player, Layout.VEE, 4, Kit.plain(Fuel.GASOLINE), Direction.UP, false,
			new Plinth(Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.RED_CONCRETE, Blocks.WHITE_CONCRETE, Blocks.POLISHED_BLACKSTONE,
				Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS, CasingPaint.RED));
		garage(brush);
		canopy(brush, -4, 15);
		tower(brush, -7, -15);
		pickup(brush, 9, -8);
		signs(brush);
		desert(brush);
	}

	private static void garage(ShowcaseRunGalleryBrush brush) {
		Block window = block("create:industrial_iron_window");
		for (int x = FRONT; x <= BACK; x++)
			for (int z = NORTH; z <= SOUTH; z++) {
				boolean edge = x == FRONT || x == BACK || z == NORTH || z == SOUTH;
				brush.set(x, -1, z, (x + z) % 2 == 0 ? Blocks.POLISHED_ANDESITE : Blocks.LIGHT_GRAY_CONCRETE);
				brush.set(x, ROOF, z, edge ? STRIPE : Blocks.LIGHT_GRAY_CONCRETE);
				if (!edge)
					continue;
				for (int y = 0; y < ROOF; y++)
					brush.set(x, y, z, y == 0 ? Blocks.GRAY_CONCRETE : y == 1 ? STRIPE : WALL);
				brush.set(x, ROOF + 1, z, STUCCO);
				brush.slab(x, ROOF + 2, z, Blocks.SMOOTH_QUARTZ_SLAB, false);
			}
		// Two bays with roller doors, one down and one half up, and the office beside them
		bay(brush, NORTH + 2, 5);
		bay(brush, NORTH + 8, 2);
		for (int z = SOUTH - 4; z <= SOUTH - 1; z++)
			for (int y = 1; y <= 4; y++)
				brush.set(FRONT, y, z, z == SOUTH - 4 ? y < 3 ? Blocks.AIR : window : y == 1 ? STRIPE : window);
		door(brush, SOUTH - 4);
		// Pillars between the bays, up past the roof
		for (int z : new int[] {NORTH, NORTH + 6 + 1, NORTH + 13, SOUTH})
			for (int y = 0; y <= ROOF + 2; y++)
				brush.set(FRONT - 1, y, z, y == ROOF + 2 ? Blocks.SMOOTH_QUARTZ_SLAB : y == 0 ? Blocks.GRAY_CONCRETE : STUCCO);
		// A striped awning over the office
		for (int z = SOUTH - 5; z <= SOUTH; z++)
			for (int out = 1; out <= 2; out++)
				if (z != SOUTH || out == 2)
					brush.slab(FRONT - out, out == 1 ? 5 : 4, z, z % 2 == 0 ? Blocks.MANGROVE_SLAB : Blocks.BIRCH_SLAB, out == 2);
		inside(brush);
		// On the roof: a cooler, a mast, a vent
		for (int x = 21; x <= 23; x++)
			for (int z = 3; z <= 4; z++)
				brush.set(x, ROOF + 1, z, ShowcaseRunGalleryProps.casing(CECasingBlocks.ENGINE_LOUVRED_CASING.get(), CasingPaint.LIGHT_GRAY));
		for (int y = 1; y <= 5; y++)
			brush.set(25, ROOF + y, 15, y < 5 ? Blocks.IRON_BARS : Blocks.LIGHTNING_ROD);
		// Tyres stacked by the wall
		for (int y = 0; y < 3; y++) {
			brush.set(FRONT - 1, y, NORTH + 6, Blocks.BLACK_WOOL);
			if (y < 2)
				brush.set(FRONT - 2, y, NORTH + 7, Blocks.BLACK_WOOL);
		}
	}

	/** An opening five wide and five high, its shutter down as far as {@code shut}. */
	private static void bay(ShowcaseRunGalleryBrush brush, int north, int shut) {
		Block slats = block("create:cut_calcite_brick_slab");
		for (int z = north; z < north + 5; z++)
			for (int y = 0; y < 5; y++)
				brush.set(FRONT, y, z, 4 - y < shut ? slats.defaultBlockState()
					.setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.SLAB_TYPE,
						net.minecraft.world.level.block.state.properties.SlabType.DOUBLE) : Blocks.AIR.defaultBlockState());
		for (int z = north; z < north + 5; z++)
			brush.set(FRONT, 5, z, z % 2 == 0 ? Blocks.BLACK_CONCRETE : Blocks.YELLOW_CONCRETE);
	}

	private static void door(ShowcaseRunGalleryBrush brush, int z) {
		BlockState door = facing(Blocks.IRON_DOOR, Direction.EAST);
		brush.raw(FRONT, 0, z, door);
		brush.raw(FRONT, 1, z, door.setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.DOUBLE_BLOCK_HALF,
			net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER));
		brush.set(FRONT, 2, z, STUCCO);
	}

	/** What is seen past the open shutter and the office window: a bench, cabinets, a lift, light. */
	private static void inside(ShowcaseRunGalleryBrush brush) {
		for (int z = NORTH + 1; z < SOUTH; z++)
			for (int y = 0; y < ROOF; y++)
				if (z == NORTH + 7 || z == NORTH + 13)
					for (int x = FRONT + 1; x < BACK; x++)
						brush.set(x, y, z, STUCCO);
		for (int z = NORTH + 8; z <= NORTH + 12; z++) {
			brush.set(BACK - 1, 0, z, ShowcaseRunGalleryProps.casing(CECasingBlocks.ENGINE_LOUVRED_CASING.get(), CasingPaint.RED));
			brush.slab(BACK - 1, 1, z, Blocks.SPRUCE_SLAB, false);
		}
		brush.set(FRONT + 4, 0, NORTH + 10, CEBlocks.CYLINDER.get());
		brush.set(FRONT + 4, 0, NORTH + 11, Blocks.ANVIL);
		for (int z : new int[] {NORTH + 9, NORTH + 11, SOUTH - 2}) {
			brush.set(FRONT + 3, ROOF - 1, z, Blocks.SEA_LANTERN);
			brush.light(FRONT + 2, 3, z, 13);
		}
		brush.set(FRONT + 3, 0, SOUTH - 3, Blocks.BARREL);
		brush.set(FRONT + 3, 0, SOUTH - 2, Blocks.BARREL);
		brush.set(FRONT + 3, 1, SOUTH - 2, Blocks.POTTED_CACTUS);
	}

	/** Two pumps on an island under a flat roof on two pillars. */
	private static void canopy(ShowcaseRunGalleryBrush brush, int x0, int z0) {
		for (int x = x0; x <= x0 + 11; x++)
			for (int z = z0; z <= z0 + 6; z++) {
				boolean edge = x == x0 || x == x0 + 11 || z == z0 || z == z0 + 6;
				brush.set(x, 6, z, edge ? STRIPE : STUCCO);
				brush.slab(x, 7, z, Blocks.SMOOTH_QUARTZ_SLAB, false);
				if (!edge && (x - x0) % 3 == 1 && z == z0 + 3)
					brush.set(x, 6, z, Blocks.SEA_LANTERN);
			}
		for (int x = x0 + 1; x <= x0 + 10; x++) {
			brush.slab(x, 0, z0 + 3, Blocks.SMOOTH_STONE_SLAB, false);
			brush.set(x, -1, z0 + 2, x % 2 == 0 ? Blocks.YELLOW_CONCRETE : Blocks.BLACK_CONCRETE);
			brush.set(x, -1, z0 + 4, x % 2 == 0 ? Blocks.YELLOW_CONCRETE : Blocks.BLACK_CONCRETE);
		}
		for (int x : new int[] {x0 + 2, x0 + 9})
			for (int y = 0; y < 6; y++)
				brush.set(x, y, z0 + 3, y == 0 ? Blocks.GRAY_CONCRETE : y == 3 ? STRIPE : STUCCO);
		for (int x : new int[] {x0 + 4, x0 + 7}) {
			brush.set(x, 0, z0 + 3, Blocks.GRAY_CONCRETE);
			brush.set(x, 1, z0 + 3, ShowcaseRunGalleryProps.casing(CECasingBlocks.ENGINE_LOUVRED_CASING.get(), CasingPaint.RED));
			brush.set(x, 2, z0 + 3, ShowcaseRunGalleryProps.casing(CECasingBlocks.ENGINE_WINDOW_CASING.get(), CasingPaint.WHITE));
			brush.set(x, 3, z0 + 3, Blocks.SEA_LANTERN);
			brush.set(x, 1, z0 + 2, facing(Blocks.TRIPWIRE_HOOK, Direction.NORTH));
			brush.light(x, 3, z0 + 1, 12);
		}
		ShowcaseRunGalleryProps.cans(brush, x0 + 5, 1, z0 + 3, 1, Direction.NORTH);
	}

	/** A wooden tank on four braced legs, with a pointed roof. */
	private static void tower(ShowcaseRunGalleryBrush brush, int x, int z) {
		for (int dx : new int[] {-2, 2})
			for (int dz : new int[] {-2, 2})
				brush.post(x + dx, 0, 9, z + dz, Blocks.STRIPPED_ACACIA_LOG);
		for (int y : new int[] {4, 9})
			for (int i = -1; i <= 1; i++) {
				for (int side : new int[] {-2, 2}) {
					brush.set(x + i, y, z + side, Blocks.ACACIA_FENCE);
					brush.set(x + side, y, z + i, Blocks.ACACIA_FENCE);
				}
			}
		for (int dx = -3; dx <= 3; dx++)
			for (int dz = -3; dz <= 3; dz++) {
				double off = Math.hypot(dx, dz);
				if (off > 3.7)
					continue;
				brush.set(x + dx, 10, z + dz, Blocks.SPRUCE_PLANKS);
				if (off < 3.3)
					for (int y = 11; y <= 15; y++)
						brush.set(x + dx, y, z + dz, y == 12 || y == 14 ? block("create:industrial_iron_block") : Blocks.STRIPPED_SPRUCE_WOOD);
				for (int up = 0; up < 3; up++)
					if (off < 3.8 - 1.3 * up)
						brush.set(x + dx, 16 + up, z + dz, off < 2.5 - 1.3 * up ? Blocks.DARK_OAK_PLANKS : Blocks.DARK_OAK_SLAB);
			}
		for (int y = 0; y < 10; y++)
			brush.set(x, y, z, block("create:fluid_pipe"));
	}

	/** An old pick-up in sea green, nose to the west. */
	private static void pickup(ShowcaseRunGalleryBrush brush, int x, int z) {
		Block body = block("minecraft:dark_prismarine");
		Block stairs = block("minecraft:dark_prismarine_stairs");
		Block slab = block("minecraft:dark_prismarine_slab");
		for (int wheel : new int[] {x + 1, x + 6})
			for (int side : new int[] {z, z + 2})
				brush.set(wheel, 0, side, Blocks.BLACK_CONCRETE);
		for (int dx = 0; dx <= 8; dx++)
			for (int dz = 0; dz <= 2; dz++) {
				boolean wheel = (dx == 1 || dx == 6) && dz != 1;
				if (!wheel)
					brush.slab(x + dx, 0, z + dz, dx == 0 || dx == 8 ? block("create:cut_calcite_slab") : slab, true);
				if (dx <= 1)
					brush.slab(x + dx, 1, z + dz, slab, false);
				else if (dx <= 4)
					brush.set(x + dx, 1, z + dz, body);
				else if (dz != 1 || dx == 8)
					brush.set(x + dx, 1, z + dz, dz == 1 ? Blocks.ACACIA_TRAPDOOR.defaultBlockState() : slab.defaultBlockState());
			}
		for (int dz = 0; dz <= 2; dz++) {
			brush.set(x + 2, 1, z + dz, ShowcaseRunGalleryBrush.stair(stairs, Direction.EAST, false));
			brush.set(x + 3, 2, z + dz, Blocks.LIGHT_GRAY_STAINED_GLASS);
			brush.slab(x + 3, 3, z + dz, slab, false);
			brush.set(x + 4, 2, z + dz, dz == 1 ? Blocks.LIGHT_GRAY_STAINED_GLASS.defaultBlockState() : body.defaultBlockState());
			brush.slab(x + 4, 3, z + dz, slab, false);
		}
		brush.set(x + 6, 1, z + 1, Blocks.BARREL);
		brush.set(x + 7, 1, z + 1, Blocks.HAY_BLOCK);
	}

	private static void signs(ShowcaseRunGalleryBrush brush) {
		// The station's own, on a mast by the road, lit from below
		int x = -9;
		int z = 10;
		brush.set(x, 0, z, Blocks.GRAY_CONCRETE);
		for (int y = 1; y <= 8; y++)
			brush.set(x, y, z, Blocks.IRON_BARS);
		for (int y = 9; y <= 12; y++)
			for (int dz = -2; dz <= 2; dz++)
				brush.set(x, y, z + dz, y == 9 || y == 12 ? STRIPE : STUCCO);
		for (int side : new int[] {-1, 1}) {
			BlockState board = facing(Blocks.BIRCH_WALL_SIGN, side < 0 ? Direction.WEST : Direction.EAST);
			brush.sign(x + side, 11, z, board, true, DyeColor.RED, "", "V8", "FUEL");
			brush.sign(x + side, 10, z, board, true, DyeColor.BLACK, "", "OPEN", "ALL NIGHT");
		}
	}

	private static void desert(ShowcaseRunGalleryBrush brush) {
		int[][] cacti = {{-20, -6, 4}, {-20, 9, 3}, {13, 25, 4}, {-6, -10, 3}, {2, -17, 4}, {33, 21, 5}, {8, 27, 3}, {-21, -16, 5}};
		for (int[] cactus : cacti) {
			int y = brush.top(cactus[0], cactus[1]);
			brush.set(cactus[0], y - 1, cactus[1], Blocks.RED_SAND);
			for (int up = 0; up < cactus[2]; up++)
				if (brush.free(cactus[0], y + up, cactus[1]))
					brush.raw(cactus[0], y + up, cactus[1], Blocks.CACTUS.defaultBlockState());
		}
		for (int[] rock : new int[][] {{-20, 2}, {12, -14}, {15, 24}, {31, -6}, {-3, 26}, {-19, 18}})
			ShowcaseRunGalleryProps.rock(brush, rock[0], rock[1], 1.6, Blocks.TERRACOTTA, Blocks.ORANGE_TERRACOTTA, Blocks.RED_SANDSTONE);
		ShowcaseRunGalleryGround.meadow(brush, PLOT, 0, 30, 0.22, Blocks.DEAD_BUSH, Blocks.DEAD_BUSH);
	}
}
