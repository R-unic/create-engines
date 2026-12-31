package com.createengines.client;

import static com.createengines.client.ShowcaseRunGalleryBrush.facing;
import static com.createengines.client.ShowcaseRunGalleryBrush.log;
import static com.createengines.client.ShowcaseRunGalleryBrush.stair;
import static com.createengines.client.ShowcaseRunGalleryProps.block;
import static com.createengines.client.ShowcaseRunGalleryProps.casing;

import com.createengines.client.ShowcaseRunGalleryEngines.Plinth;
import com.createengines.client.ShowcaseRunGalleryGround.Plot;
import com.createengines.content.CasingPaint;
import com.createengines.registry.CECasingBlocks;

import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * The twin-rotor's place: a tuner's garage after dark. Brick and timber, tools and cabinets, strips of light in two colours, an engine
 * bed lit from under its glass, a small white car, and a roller door up on the night street. Part of {@link ShowcaseRunGallery}.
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
		// The plinth's glass course is lit from under it; the shafts that come up through it are put in afterwards
		for (int x = 0; x <= 6; x++)
			for (int z = 0; z <= 4; z++)
				if (x == 0 || x == 6 || z == 0 || z == 4)
					brush.set(x, -1, z, Blocks.SEA_LANTERN);
		ShowcaseRunGalleryEngines.rotary(brush, new Plinth(Blocks.POLISHED_BLACKSTONE, Blocks.LIGHT_BLUE_STAINED_GLASS, Blocks.POLISHED_ANDESITE,
			Blocks.POLISHED_ANDESITE, Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS, CasingPaint.RED));
		brush.set(7, 1, -1, casing(CECasingBlocks.ENGINE_LOUVRED_CASING.get(), CasingPaint.RED));
		brush.set(6, 1, -1, facing(block("create:red_toolbox"), Direction.WEST));
		ShowcaseRunGalleryProps.keyLights(brush, CEILING, new int[] {-6, -2, 1, 5}, new int[] {-6, -4, -1});
		ShowcaseRunGalleryProps.fillLight(brush, 3, -1, 7, -2, -2);
		ShowcaseRunGalleryProps.fillLight(brush, 3, -2, -2, 0, 5);
	}

	/** A pale floor, brick walls on a darker foot between timber columns, and boards overhead on girders with lamps hung from them. */
	private static void shell(ShowcaseRunGalleryBrush brush) {
		Block girder = block("create:metal_girder");
		for (int x = WEST; x <= EAST; x++)
			for (int z = NORTH; z <= SOUTH; z++) {
				boolean wall = x == WEST || x == EAST || z == NORTH || z == SOUTH;
				brush.set(x, -1, z, (Math.floorDiv(x, 2) + Math.floorDiv(z, 2)) % 2 == 0 ? Blocks.SMOOTH_STONE : Blocks.POLISHED_ANDESITE);
				brush.set(x, CEILING + 1, z, Blocks.DARK_OAK_PLANKS);
				for (int y = 0; y <= CEILING; y++)
					if (wall)
						brush.set(x, y, z, y == 0 ? Blocks.POLISHED_BLACKSTONE_BRICKS : y == 1 ? Blocks.DEEPSLATE_BRICKS
							: brush.random.nextInt(14) == 0 ? Blocks.GRANITE : Blocks.BRICKS);
			}
		for (int x = WEST + 4; x < EAST; x += 6)
			for (int z = NORTH + 1; z < SOUTH; z++)
				brush.set(x, CEILING, z, girder.defaultBlockState()
					.setValue(com.simibubi.create.content.decoration.girder.GirderBlock.Z, true)
					.setValue(com.simibubi.create.content.decoration.girder.GirderBlock.X, false));
		for (int x : new int[] {-4, 10, EAST - 1})
			column(brush, x, SOUTH - 1, Direction.NORTH);
		for (int z : new int[] {-6, 0, 10})
			column(brush, EAST - 1, z, Direction.WEST);
		for (int x = WEST + 3; x < EAST; x += 4)
			for (int z = NORTH + 3; z < SOUTH - 1; z += 4)
				brush.light(x, 4, z, 11);
		for (int x : new int[] {WEST + 4, WEST + 10, WEST + 16})
			for (int z : new int[] {6, 10})
				if (x != WEST + 10 || z > 6)
					brush.hang(x, CEILING - 2, z, Blocks.LANTERN);
	}

	private static void column(ShowcaseRunGalleryBrush brush, int x, int z, Direction out) {
		brush.set(x, 0, z, Blocks.POLISHED_BLACKSTONE);
		brush.post(x, 1, CEILING, z, Blocks.STRIPPED_DARK_OAK_LOG);
		brush.bracket(x + out.getStepX(), CEILING, z + out.getStepZ(), Blocks.DARK_OAK_STAIRS, out.getOpposite());
	}

	/** The way out to the street, its shutter rolled up. */
	private static void door(ShowcaseRunGalleryBrush brush) {
		for (int z = 1; z <= 9; z++) {
			for (int y = 0; y <= 4; y++)
				brush.set(EAST, y, z, Blocks.AIR);
			brush.set(EAST, 5, z, log(Blocks.STRIPPED_DARK_OAK_LOG, Axis.Z));
			brush.set(EAST - 1, 5, z, Blocks.IRON_TRAPDOOR);
			brush.set(EAST, -1, z, Blocks.POLISHED_ANDESITE);
		}
	}

	/** The south wall, that the engine is seen against: a bench under a board of tools, cabinets, and a strip of pink light over them. */
	private static void south(ShowcaseRunGalleryBrush brush) {
		int z = SOUTH - 1;
		for (int x = 0; x <= 9; x++) {
			brush.set(x, 0, z, x % 5 == 0 ? Blocks.DARK_OAK_PLANKS.defaultBlockState() : casing(CECasingBlocks.ENGINE_LOUVRED_CASING.get(),
				CasingPaint.RED));
			brush.slab(x, 1, z, Blocks.SPRUCE_SLAB, false);
			for (int y = 3; y <= 5; y++)
				brush.set(x, y, SOUTH, y == 4 && x > 0 && x < 9 ? Blocks.SPRUCE_PLANKS.defaultBlockState() : log(Blocks.STRIPPED_DARK_OAK_LOG, Axis.X));
		}
		for (int x = 1; x <= 8; x++)
			brush.set(x, 6, SOUTH, Blocks.PEARLESCENT_FROGLIGHT);
		String[] tools = {"create:wrench", "create_engines:timing_tool", "create_engines:spark_plug", "create:goggles", "create_engines:bank_builder",
			"minecraft:shears", "create_engines:piston", "minecraft:spyglass"};
		for (int i = 0; i < tools.length; i++)
			ShowcaseRunGalleryProps.tool(brush, 1 + i, 4, z, Direction.NORTH, tools[i]);
		// On the bench: a toolbox, a part being worked on, a plant that lives on neglect
		brush.set(1, 2, z, facing(block("create:red_toolbox"), Direction.NORTH));
		brush.set(8, 2, z, Blocks.POTTED_FERN);
		// Tall cabinets on the near side, a pile of tyres and a shelf of cans on the far one
		for (int y = 0; y < 3; y++)
			for (int x = -3; x <= -2; x++)
				brush.set(x, y, z, casing(CECasingBlocks.ENGINE_LOUVRED_CASING.get(), CasingPaint.RED));
		for (int[] tyre : new int[][] {{11, 3}, {12, 2}, {13, 3}})
			for (int y = 0; y < tyre[1]; y++)
				brush.set(tyre[0], y, z, y % 2 == 0 ? Blocks.BLACK_WOOL : Blocks.COAL_BLOCK);
		for (int x = 11; x <= 15; x++)
			brush.slab(x, 4, z, Blocks.SPRUCE_SLAB, true);
		brush.set(11, 5, z, Blocks.BARREL);
		brush.set(12, 5, z, Blocks.LANTERN);
		brush.set(13, 5, z, block("create_engines:jerry_can"));
		brush.set(14, 5, z, block("create_engines:jerry_can"));
		brush.set(15, 5, z, Blocks.BARREL);
	}

	/** The wall by the door: a strip of cold light over it, and a drinks machine. */
	private static void east(ShowcaseRunGalleryBrush brush) {
		int x = EAST - 1;
		for (int z = 2; z <= 8; z++)
			brush.set(EAST, 6, z, Blocks.SEA_LANTERN);
		brush.set(x, 0, 11, Blocks.WARPED_PLANKS);
		brush.set(x, 1, 11, Blocks.WARPED_PLANKS);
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
