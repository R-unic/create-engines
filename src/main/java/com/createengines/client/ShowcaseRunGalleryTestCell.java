package com.createengines.client;

import static com.createengines.client.ShowcaseRunGalleryBrush.facing;
import static com.createengines.client.ShowcaseRunGalleryBrush.leaves;
import static com.createengines.client.ShowcaseRunGalleryProps.block;
import static com.createengines.client.ShowcaseRunGalleryProps.casing;

import com.createengines.client.ShowcaseRun.Fuel;
import com.createengines.client.ShowcaseRun.Kit;
import com.createengines.client.ShowcaseRunGalleryEngines.Plinth;
import com.createengines.client.ShowcaseRunGalleryGround.Plot;
import com.createengines.content.CasingPaint;
import com.createengines.content.tool.BankBuilderItem.Layout;
import com.createengines.registry.CECasingBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.decoration.girder.GirderBlock;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;

import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * The test-bed four's place: an engine laboratory in white brick over sea-green tiles, under a glass roof, with tall windows, a control
 * room behind glass framed in brass, pipes and ferns in pots. Part of {@link ShowcaseRunGallery}.
 */
final class ShowcaseRunGalleryTestCell {

	private static final int WEST = -10;
	private static final int EAST = 19;
	private static final int NORTH = -10;
	private static final int SOUTH = 15;
	private static final int CEILING = 10;
	private static final Plot PLOT = new Plot(WEST - 1, EAST + 1, NORTH - 1, SOUTH + 6);

	private ShowcaseRunGalleryTestCell() {
	}

	static void land(ShowcaseRunGalleryBrush brush) {
		ShowcaseRunGalleryGround.level(brush, PLOT, 8, 0, (x, z, away, patch, random) -> away > 1 ? null : Blocks.STONE.defaultBlockState());
	}

	static void build(ShowcaseRunGalleryBrush brush, ServerPlayer player) {
		shell(brush);
		controlRoom(brush);
		eastWall(brush);
		otherWalls(brush);
		trolleys(brush);
		ShowcaseRunGalleryEngines.banked(brush, player, Layout.INLINE, 4, new Kit(Fuel.DIESEL, 0, false, 0, false, false, true), Direction.UP, false,
			new Plinth(Blocks.STONE_BRICKS, Blocks.POLISHED_ANDESITE, Blocks.SMOOTH_STONE, Blocks.POLISHED_ANDESITE,
				Blocks.STONE_BRICK_STAIRS, CasingPaint.CYAN));
		brush.set(10, 1, 2, facing(block("create:cyan_toolbox"), Direction.WEST));
		brush.set(10, 1, 3, Blocks.POTTED_FERN);
		for (int x : new int[] {2, 6})
			if (brush.free(x, 1, 8))
				brush.set(x, 1, 8, Blocks.LANTERN);
		ShowcaseRunGalleryProps.keyLights(brush, CEILING - 1, new int[] {-7, -3, 1, 5}, new int[] {-7, -4, -1});
		ShowcaseRunGalleryProps.fillLight(brush, 4, -1, 10, 0, 0);
		ShowcaseRunGalleryProps.fillLight(brush, 4, -1, 10, 10, 10);
	}

	private static void shell(ShowcaseRunGalleryBrush brush) {
		Block girder = block("create:metal_girder");
		Block brick = block("create:small_calcite_bricks");
		for (int x = WEST; x <= EAST; x++)
			for (int z = NORTH; z <= SOUTH; z++) {
				boolean wall = x == WEST || x == EAST || z == NORTH || z == SOUTH;
				// A course of tiles round the bed, big flags outside it
				boolean bay = (x == -4 || x == 13) && z >= -1 && z <= 12 || (z == -1 || z == 12) && x >= -4 && x <= 13;
				brush.set(x, -1, z, bay ? Blocks.DARK_PRISMARINE : (Math.floorDiv(x, 2) + Math.floorDiv(z, 2)) % 2 == 0 ? Blocks.POLISHED_ANDESITE
					: Blocks.SMOOTH_STONE);
				brush.set(x, CEILING + 1, z, wall ? Blocks.POLISHED_DEEPSLATE : Math.floorMod(x - WEST, 6) == 4 || Math.floorMod(z - NORTH, 8) == 0
					? Blocks.DARK_OAK_PLANKS : Blocks.GLASS);
				if (!wall)
					continue;
				for (int y = 0; y <= CEILING; y++)
					brush.set(x, y, z, y == 0 || y == CEILING ? Blocks.POLISHED_DEEPSLATE : y < 3 ? Blocks.DARK_PRISMARINE
						: y == 3 ? block("create:brass_casing") : brick);
			}
		// Trusses over the hall, lamps hung from them
		for (int x = WEST + 4; x < EAST; x += 6)
			for (int z = NORTH + 1; z < SOUTH; z++) {
				brush.set(x, CEILING - 1, z, girder.defaultBlockState()
					.setValue(GirderBlock.Z, true)
					.setValue(GirderBlock.X, false));
				if (Math.floorMod(z, 6) == 1)
					brush.hang(x, CEILING - 3, z, Blocks.LANTERN);
			}
		for (int x = WEST + 3; x < EAST; x += 5)
			for (int z = NORTH + 3; z < SOUTH; z += 5)
				brush.light(x, 6, z, 15);
	}

	/** A window four wide with a round head, in a wall that runs along x or along z. */
	private static void window(ShowcaseRunGalleryBrush brush, boolean alongX, int line, int from) {
		Block glass = block("create:ornate_iron_window");
		for (int i = 0; i < 4; i++)
			for (int y = 4; y <= 8; y++)
				brush.set(alongX ? from + i : line, y, alongX ? line : from + i, glass);
		Block arch = block("create:cut_calcite_brick_stairs");
		for (int i : new int[] {0, 3})
			brush.bracket(alongX ? from + i : line, 8, alongX ? line : from + i, arch, alongX ? i == 0 ? Direction.WEST : Direction.EAST
				: i == 0 ? Direction.NORTH : Direction.SOUTH);
		for (int i = 0; i < 4; i++)
			brush.set(alongX ? from + i : line, 9, alongX ? line : from + i, block("create:polished_cut_calcite"));
	}

	/** Behind a long window in the south wall: a desk of levers, chairs, shelves and lamps. */
	private static void controlRoom(ShowcaseRunGalleryBrush brush) {
		Block brass = block("create:brass_casing");
		for (int x = 1; x <= 15; x++) {
			for (int z = SOUTH + 1; z <= SOUTH + 5; z++) {
				brush.set(x, 1, z, Blocks.DARK_OAK_PLANKS);
				for (int y = 2; y <= 6; y++)
					brush.set(x, y, z, x == 1 || x == 15 ? Blocks.DARK_OAK_PLANKS : z < SOUTH + 5 ? Blocks.AIR : y > 4 ? Blocks.SPRUCE_PLANKS
						: x % 4 == 0 ? Blocks.DARK_OAK_PLANKS : Blocks.BOOKSHELF);
				brush.set(x, 7, z, Blocks.DARK_OAK_PLANKS);
			}
			for (int y = 3; y <= 6; y++)
				if (x > 1 && x < 15)
					brush.set(x, y, SOUTH, x % 4 == 0 ? brass : Blocks.GLASS);
			brush.set(x, 7, SOUTH, brass);
			brush.set(x, 2, SOUTH, brass);
			if (x > 1 && x < 15) {
				brush.set(x, 2, SOUTH + 1, casing(CECasingBlocks.ENGINE_CASING.get(), CasingPaint.CYAN));
				if (x % 3 == 0)
					brush.set(x, 3, SOUTH + 1, AllBlocks.ANALOG_LEVER.getDefaultState());
				else if (x % 3 == 1)
					brush.set(x, 3, SOUTH + 1, x % 2 == 0 ? Blocks.POTTED_FERN : Blocks.REDSTONE_LAMP);
				if (x % 4 == 2)
					brush.hang(x, 5, SOUTH + 3, Blocks.LANTERN);
				brush.light(x, 4, SOUTH + 2, 13);
			}
		}
		for (int x : new int[] {4, 7, 11})
			brush.set(x, 2, SOUTH + 2, facing(Blocks.DARK_OAK_STAIRS, Direction.NORTH));
		brush.sign(8, 7, SOUTH - 1, facing(Blocks.DARK_OAK_WALL_SIGN, Direction.NORTH), true, DyeColor.YELLOW, "", "TEST CELL 4", "ENGINE RUNNING");
		// Wall lamps either side of the glass
		for (int x : new int[] {0, 16}) {
			brush.bracket(x, 6, SOUTH - 1, Blocks.DARK_OAK_STAIRS, Direction.SOUTH);
			brush.hang(x, 5, SOUTH - 1, Blocks.LANTERN);
		}
	}

	/** Tall windows over a run of copper pipe, panels between them, and a pair of fans. */
	private static void eastWall(ShowcaseRunGalleryBrush brush) {
		int x = EAST - 1;
		for (int z : new int[] {NORTH + 2, NORTH + 8, NORTH + 14, NORTH + 20})
			window(brush, false, EAST, z);
		for (int z = NORTH + 1; z < SOUTH; z++)
			brush.set(x, 3, z, block("create:fluid_pipe"));
		for (int z : new int[] {NORTH + 7, NORTH + 13, NORTH + 19})
			for (int y = 0; y <= CEILING - 1; y++)
				brush.set(x, y, z, y == 0 ? Blocks.POLISHED_DEEPSLATE : y == 3 ? block("create:brass_casing") : block("create:calcite_pillar"));
		for (int z : new int[] {-1, 5, 11}) {
			brush.set(x, 0, z, casing(CECasingBlocks.ENGINE_LOUVRED_CASING.get(), CasingPaint.CYAN));
			brush.set(x, 0, z + 1, casing(CECasingBlocks.ENGINE_LOUVRED_CASING.get(), CasingPaint.CYAN));
			brush.slab(x, 1, z, Blocks.DARK_OAK_SLAB, false);
			brush.slab(x, 1, z + 1, Blocks.DARK_OAK_SLAB, false);
		}
		for (int z : new int[] {1, 7})
			brush.set(EAST, 1, z, AllBlocks.ENCASED_FAN.getDefaultState()
				.setValue(DirectionalKineticBlock.FACING, Direction.WEST));
	}

	private static void otherWalls(ShowcaseRunGalleryBrush brush) {
		for (int x = WEST + 3; x <= EAST - 5; x += 6)
			window(brush, true, NORTH, x);
		for (int z : new int[] {NORTH + 3, 9})
			window(brush, false, WEST, z);
		// The big doors the engines come in by
		for (int z = 0; z <= 6; z++)
			for (int y = 0; y <= 6; y++)
				brush.set(WEST, y, z, z == 0 || z == 6 || y == 6 ? block("create:brass_casing") : y == 4 ? Blocks.BROWN_STAINED_GLASS
					: z == 3 ? Blocks.DARK_OAK_PLANKS : Blocks.STRIPPED_DARK_OAK_WOOD);
		ShowcaseRunGalleryProps.cabinet(brush, WEST + 1, 0, 9, false, CasingPaint.CYAN);
		// Green things where the light falls
		for (int[] tub : new int[][] {{EAST - 1, SOUTH - 1}, {-3, SOUTH - 1}, {WEST + 1, NORTH + 1}, {EAST - 1, NORTH + 1}, {WEST + 1, SOUTH - 1}}) {
			brush.set(tub[0], 0, tub[1], Blocks.DECORATED_POT);
			brush.set(tub[0], 1, tub[1], leaves(Blocks.JUNGLE_LEAVES));
			brush.set(tub[0], 2, tub[1], leaves(Blocks.JUNGLE_LEAVES));
		}
	}

	/** Parts, tools and fuel on benches round the bed. */
	private static void trolleys(ShowcaseRunGalleryBrush brush) {
		for (int[] table : new int[][] {{15, 1}, {15, 10}, {5, 13}}) {
			for (int dx = 0; dx <= 1; dx++) {
				brush.set(table[0] + dx, 0, table[1], casing(CECasingBlocks.ENGINE_LOUVRED_CASING.get(), CasingPaint.CYAN));
				brush.slab(table[0] + dx, 1, table[1], Blocks.DARK_OAK_SLAB, false);
			}
		}
		brush.set(16, 0, 4, block("create_engines:cylinder"));
		brush.set(16, 0, 7, block("create_engines:turbocharger"));
		brush.set(10, 0, 13, ShowcaseRunGalleryBrush.log(block("create_engines:crankshaft"), Axis.X));
		ShowcaseRunGalleryProps.cans(brush, 3, 0, 13, 2, Direction.NORTH);
		brush.set(12, 0, 13, Blocks.POTTED_FERN);
		brush.set(13, 0, 13, Blocks.POTTED_AZALEA);
	}
}
