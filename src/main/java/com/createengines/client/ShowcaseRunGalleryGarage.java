package com.createengines.client;

import static com.createengines.client.ShowcaseRunGalleryBrush.facing;
import static com.createengines.client.ShowcaseRunGalleryBrush.stair;
import static com.createengines.client.ShowcaseRunGalleryProps.block;
import static com.createengines.client.ShowcaseRunGalleryProps.casing;

import com.createengines.client.ShowcaseRunGalleryEngines.Plinth;
import com.createengines.client.ShowcaseRunGalleryGround.Plot;
import com.createengines.content.CasingPaint;
import com.createengines.registry.CECasingBlocks;

import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * The twin-rotor's place: a tuner's garage after dark. A chequered floor, tools and cabinets, strip lights in two colours, a small
 * white car, and a roller door up on the night street. Part of {@link ShowcaseRunGallery}.
 */
final class ShowcaseRunGalleryGarage {

	private static final int WEST = -8;
	private static final int EAST = 17;
	private static final int NORTH = -8;
	private static final int SOUTH = 13;
	private static final int CEILING = 7;
	private static final Plot PLOT = new Plot(WEST - 2, EAST + 14, NORTH - 2, SOUTH + 14);

	private ShowcaseRunGalleryGarage() {
	}

	static void land(ShowcaseRunGalleryBrush brush) {
		ShowcaseRunGalleryGround.level(brush, PLOT, 10, 4, (x, z, away, patch, random) -> away > 3 ? null
			: (x > EAST + 3 && x < EAST + 9 ? x == EAST + 6 && Math.floorMod(z, 5) < 3 ? Blocks.WHITE_CONCRETE : random.nextInt(6) == 0
				? Blocks.CYAN_TERRACOTTA : Blocks.GRAY_CONCRETE : x == EAST + 3 || x == EAST + 9 ? Blocks.POLISHED_ANDESITE : Blocks.SMOOTH_STONE)
				.defaultBlockState());
	}

	static void build(ShowcaseRunGalleryBrush brush, ServerPlayer player) {
		shell(brush);
		door(brush);
		south(brush);
		east(brush);
		north(brush);
		car(brush, 10, 5);
		street(brush);
		ShowcaseRunGalleryEngines.rotary(brush, new Plinth(Blocks.POLISHED_BLACKSTONE, Blocks.RED_CONCRETE, Blocks.POLISHED_BLACKSTONE_BRICKS,
			Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS, CasingPaint.RED));
	}

	/** Floor, pale walls with a red line round them on a dark skirting, and a ceiling with girders and strip lights under it. */
	private static void shell(ShowcaseRunGalleryBrush brush) {
		Block girder = block("create:metal_girder");
		for (int x = WEST; x <= EAST; x++)
			for (int z = NORTH; z <= SOUTH; z++) {
				boolean wall = x == WEST || x == EAST || z == NORTH || z == SOUTH;
				boolean line = x == WEST + 1 || x == EAST - 1 || z == NORTH + 1 || z == SOUTH - 1;
				brush.set(x, -1, z, line ? Blocks.RED_CONCRETE : (Math.floorDiv(x, 2) + Math.floorDiv(z, 2)) % 2 == 0 ? Blocks.BLACK_CONCRETE
					: Blocks.WHITE_CONCRETE);
				brush.set(x, CEILING + 1, z, Blocks.GRAY_CONCRETE);
				for (int y = 0; y <= CEILING; y++)
					if (wall)
						brush.set(x, y, z, y == 0 ? Blocks.POLISHED_BLACKSTONE : y == 2 ? Blocks.RED_CONCRETE : y < 2 ? Blocks.GRAY_CONCRETE
							: Math.floorMod(x + z, 6) == 0 ? Blocks.POLISHED_ANDESITE : Blocks.LIGHT_GRAY_CONCRETE);
			}
		for (int x = WEST + 4; x < EAST; x += 6)
			for (int z = NORTH + 1; z < SOUTH; z++)
				brush.set(x, CEILING, z, girder.defaultBlockState()
					.setValue(com.simibubi.create.content.decoration.girder.GirderBlock.Z, true)
					.setValue(com.simibubi.create.content.decoration.girder.GirderBlock.X, false));
		for (int x = WEST + 3; x < EAST; x += 4)
			for (int z = NORTH + 3; z < SOUTH - 1; z += 4)
				brush.light(x, 4, z, 15);
		for (int x : new int[] {WEST + 7, WEST + 13, WEST + 19})
			for (int z = NORTH + 3; z < SOUTH - 2; z++)
				if (z != 2 && z != 3)
					brush.set(x, CEILING, z, Blocks.SEA_LANTERN);
	}

	/** The way out to the street, its shutter rolled up. */
	private static void door(ShowcaseRunGalleryBrush brush) {
		for (int z = 1; z <= 9; z++) {
			for (int y = 0; y <= 4; y++)
				brush.set(EAST, y, z, Blocks.AIR);
			brush.set(EAST, 5, z, block("create:industrial_iron_block"));
			brush.set(EAST - 1, 5, z, Blocks.IRON_TRAPDOOR);
			brush.set(EAST, -1, z, z % 2 == 0 ? Blocks.YELLOW_CONCRETE : Blocks.BLACK_CONCRETE);
		}
		for (int z : new int[] {0, 10})
			for (int y = 0; y <= 5; y++)
				brush.set(EAST - 1, y, z, y % 2 == 0 ? Blocks.YELLOW_CONCRETE : Blocks.BLACK_CONCRETE);
	}

	/** The south wall, that the engine is seen against: a bench under a board of tools, cabinets, and light behind both. */
	private static void south(ShowcaseRunGalleryBrush brush) {
		int z = SOUTH - 1;
		for (int x = 0; x <= 9; x++) {
			brush.set(x, 0, z, x % 5 == 0 ? Blocks.POLISHED_BLACKSTONE.defaultBlockState() : casing(CECasingBlocks.ENGINE_LOUVRED_CASING.get(),
				CasingPaint.RED));
			brush.slab(x, 1, z, Blocks.SPRUCE_SLAB, false);
			for (int y = 3; y <= 5; y++)
				brush.set(x, y, SOUTH, y == 3 || y == 5 || x == 0 || x == 9 ? Blocks.STRIPPED_SPRUCE_WOOD : Blocks.LIGHT_GRAY_CONCRETE);
			brush.set(x, 6, SOUTH, Blocks.PEARLESCENT_FROGLIGHT);
		}
		String[] tools = {"create:wrench", "create_engines:timing_tool", "create_engines:spark_plug", "create:goggles", "create_engines:bank_builder",
			"minecraft:shears", "create_engines:piston", "minecraft:spyglass"};
		for (int i = 0; i < tools.length; i++)
			ShowcaseRunGalleryProps.tool(brush, 1 + i, 4, z, Direction.NORTH, tools[i]);
		// Tall cabinets either side, a pile of tyres, drums
		for (int y = 0; y < 4; y++)
			for (int x = -3; x <= -2; x++)
				brush.set(x, y, z, casing(y == 3 ? CECasingBlocks.ENGINE_CASING.get() : CECasingBlocks.ENGINE_LOUVRED_CASING.get(), CasingPaint.RED));
		for (int[] tyre : new int[][] {{11, 3}, {12, 2}, {13, 3}})
			for (int y = 0; y < tyre[1]; y++)
				brush.set(tyre[0], y, z, y % 2 == 0 ? Blocks.BLACK_WOOL : Blocks.BLACK_CONCRETE_POWDER);
		for (int x = 11; x <= 15; x++)
			brush.slab(x, 5, z, Blocks.SPRUCE_SLAB, true);
		brush.set(11, 6, z, Blocks.BARREL);
		brush.set(13, 6, z, block("create_engines:jerry_can"));
		brush.set(14, 6, z, block("create_engines:jerry_can"));
		brush.set(15, 6, z, Blocks.BARREL);
	}

	/** The wall by the door: a neon sign, and a drinks machine. */
	private static void east(ShowcaseRunGalleryBrush brush) {
		int x = EAST - 1;
		for (int z = 2; z <= 8; z++)
			brush.set(EAST, 6, z, Blocks.OCHRE_FROGLIGHT);
		brush.set(x, 0, 11, Blocks.LIGHT_BLUE_CONCRETE);
		brush.set(x, 1, 11, Blocks.LIGHT_BLUE_CONCRETE);
		brush.set(x, 2, 11, Blocks.SEA_LANTERN);
		brush.sign(x - 1, 1, 11, facing(Blocks.CHERRY_WALL_SIGN, Direction.WEST), true, DyeColor.WHITE, "", "COLD", "DRINKS");
	}

	/** The wall behind the camera's back, seen from the other side: a window, posters, a sofa. */
	private static void north(ShowcaseRunGalleryBrush brush) {
		Block window = block("create:industrial_iron_window");
		for (int x = -4; x <= 10; x++)
			for (int y = 2; y <= 5; y++)
				if (Math.floorMod(x, 5) != 0)
					brush.set(x, y, NORTH, window);
		for (int x = 11; x <= 14; x++)
			brush.set(x, 0, NORTH + 1, facing(Blocks.CRIMSON_STAIRS, Direction.NORTH));
		for (int z = NORTH + 2; z <= -2; z += 3) {
			brush.set(WEST, 4, z, Blocks.VERDANT_FROGLIGHT);
			brush.set(WEST, 3, z, Blocks.VERDANT_FROGLIGHT);
		}
	}

	/** A low white coupe with a red stripe with its lamps lit, nose to the north. */
	private static void car(ShowcaseRunGalleryBrush brush, int x, int z) {
		Block body = Blocks.SMOOTH_QUARTZ;
		for (int dx = 0; dx <= 3; dx++)
			for (int dz = -5; dz <= 3; dz++) {
				boolean side = dx == 0 || dx == 3;
				boolean wheel = side && (dz == -3 || dz == 2);
				brush.set(x + dx, 0, z + dz, wheel ? Blocks.BLACK_CONCRETE.defaultBlockState() : dz == -5 ? stair(Blocks.SMOOTH_QUARTZ_STAIRS,
					Direction.SOUTH, false) : body.defaultBlockState());
				if (dz >= -4 && dz <= 3)
					brush.slab(x + dx, 1, z + dz, side ? Blocks.SMOOTH_QUARTZ_SLAB : Blocks.MANGROVE_SLAB, false);
			}
		for (int dx = 0; dx <= 3; dx++) {
			boolean side = dx == 0 || dx == 3;
			for (int dz = -1; dz <= 2; dz++) {
				brush.set(x + dx, 1, z + dz, dz == -1 ? stair(Blocks.POLISHED_BLACKSTONE_STAIRS, Direction.SOUTH, false)
					: dz == 2 ? stair(Blocks.POLISHED_BLACKSTONE_STAIRS, Direction.NORTH, false)
						: side ? Blocks.BLACK_STAINED_GLASS.defaultBlockState() : Blocks.BLACK_CONCRETE.defaultBlockState());
				if (dz == 0 || dz == 1)
					brush.slab(x + dx, 2, z + dz, Blocks.SMOOTH_QUARTZ_SLAB, false);
			}
			brush.set(x + dx, 1, z + 3, side ? Blocks.QUARTZ_BLOCK.defaultBlockState() : Blocks.AIR.defaultBlockState());
			brush.slab(x + dx, 2, z + 3, Blocks.POLISHED_BLACKSTONE_SLAB, false);
		}
		for (int dx : new int[] {0, 3})
			brush.set(x + dx, 0, z - 5, Blocks.OCHRE_FROGLIGHT);
	}

	/** Lamps, a vending glow and dark blocks of flats across the road, so there is a night outside the door. */
	private static void street(ShowcaseRunGalleryBrush brush) {
		for (int z : new int[] {-4, 7, 18})
			ShowcaseRunGalleryProps.lamp(brush, EAST + 11, 0, z, 6, Blocks.POLISHED_DEEPSLATE, Blocks.IRON_BARS, Blocks.LANTERN, Direction.WEST);
		int from = EAST + 13;
		for (int block = 0; block < 4; block++) {
			int z0 = -16 + block * 11;
			int high = 12 + block * 5 % 9;
			Block wall = block % 2 == 0 ? Blocks.BRICKS : Blocks.GRAY_TERRACOTTA;
			for (int x = from; x <= from + 6; x++)
				for (int z = z0; z < z0 + 10; z++)
					for (int y = 0; y <= high; y++) {
						boolean face = x == from || z == z0 || z == z0 + 9;
						if (!face && y < high)
							continue;
						boolean pane = y % 4 > 1 && y < high - 1 && Math.floorMod(z - z0, 3) != 0;
						brush.set(x, y, z, !pane ? wall : brush.random.nextInt(3) == 0 ? Blocks.OCHRE_FROGLIGHT : Blocks.BLACK_STAINED_GLASS);
					}
		}
	}
}
