package com.createengines.client;

import static com.createengines.client.ShowcaseRunGalleryBrush.facing;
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
 * The test-bed four's place: an engine test cell, white-walled under a glass roof, with a control room behind glass, ducts, pipes and
 * hazard stripes. Part of {@link ShowcaseRunGallery}.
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
		ducts(brush);
		eastWall(brush);
		otherWalls(brush);
		trolleys(brush);
		ShowcaseRunGalleryEngines.banked(brush, player, Layout.INLINE, 4, new Kit(Fuel.DIESEL, 0, false, 0, false, false, true), Direction.UP, false,
			new Plinth(Blocks.POLISHED_DEEPSLATE, Blocks.YELLOW_CONCRETE, Blocks.POLISHED_ANDESITE, Blocks.SMOOTH_STONE,
				Blocks.POLISHED_DEEPSLATE_STAIRS, CasingPaint.CYAN));
	}

	private static void shell(ShowcaseRunGalleryBrush brush) {
		Block girder = block("create:metal_girder");
		for (int x = WEST; x <= EAST; x++)
			for (int z = NORTH; z <= SOUTH; z++) {
				boolean wall = x == WEST || x == EAST || z == NORTH || z == SOUTH;
				// A marked bay round the bed, lines to walk by
				boolean bay = (x == -4 || x == 13) && z >= -1 && z <= 12 || (z == -1 || z == 12) && x >= -4 && x <= 13;
				boolean joint = Math.floorMod(x, 4) == 0 || Math.floorMod(z, 4) == 0;
				brush.set(x, -1, z, bay ? (x + z) % 2 == 0 ? Blocks.YELLOW_CONCRETE : Blocks.BLACK_CONCRETE : joint ? Blocks.LIGHT_GRAY_CONCRETE
					: Blocks.SMOOTH_STONE);
				brush.set(x, CEILING + 1, z, wall || Math.floorMod(x - WEST, 6) == 4 || Math.floorMod(z - NORTH, 8) == 0 ? Blocks.LIGHT_GRAY_CONCRETE
					: Blocks.GLASS);
				if (!wall)
					continue;
				int along = x == WEST || x == EAST ? z - NORTH : x - WEST;
				for (int y = 0; y <= CEILING; y++)
					brush.set(x, y, z, y == 0 ? Blocks.POLISHED_DEEPSLATE : y == 2 ? Blocks.CYAN_CONCRETE : along % 5 == 0 ? Blocks.LIGHT_GRAY_CONCRETE
						: Blocks.WHITE_CONCRETE);
			}
		for (int x = WEST + 4; x < EAST; x += 6)
			for (int z = NORTH + 1; z < SOUTH; z++) {
				brush.set(x, CEILING - 1, z, girder.defaultBlockState()
					.setValue(GirderBlock.Z, true)
					.setValue(GirderBlock.X, false));
				if (Math.floorMod(z, 7) < 2)
					brush.set(x, CEILING - 2, z, Blocks.SEA_LANTERN);
			}
		for (int x = WEST + 3; x < EAST; x += 5)
			for (int z = NORTH + 3; z < SOUTH; z += 5)
				brush.light(x, 6, z, 15);
	}

	/** Behind a long window in the south wall: a desk of levers and dials, chairs, a wall of screens. */
	private static void controlRoom(ShowcaseRunGalleryBrush brush) {
		for (int x = 1; x <= 15; x++) {
			for (int z = SOUTH + 1; z <= SOUTH + 5; z++) {
				brush.set(x, 1, z, Blocks.DARK_OAK_PLANKS);
				for (int y = 2; y <= 6; y++)
					brush.set(x, y, z, z == SOUTH + 5 || x == 1 || x == 15 ? Blocks.GRAY_CONCRETE : Blocks.AIR);
				brush.set(x, 7, z, x % 3 == 0 && z == SOUTH + 3 ? Blocks.SEA_LANTERN : Blocks.WHITE_CONCRETE);
			}
			for (int y = 3; y <= 6; y++)
				if (x > 1 && x < 15)
					brush.set(x, y, SOUTH, x % 4 == 0 ? Blocks.POLISHED_DEEPSLATE : Blocks.GLASS);
			brush.set(x, 7, SOUTH, Blocks.POLISHED_DEEPSLATE);
			brush.set(x, 2, SOUTH, Blocks.POLISHED_DEEPSLATE);
			if (x > 1 && x < 15) {
				brush.set(x, 2, SOUTH + 1, casing(CECasingBlocks.ENGINE_CASING.get(), CasingPaint.GRAY));
				if (x % 3 == 0)
					brush.set(x, 3, SOUTH + 1, AllBlocks.ANALOG_LEVER.getDefaultState());
				if (x % 3 != 1 && x < 14)
					for (int y = 4; y <= 5; y++)
						brush.set(x, y, SOUTH + 5, y == 4 && x % 6 < 3 ? Blocks.VERDANT_FROGLIGHT : Blocks.BLACK_CONCRETE);
			}
		}
		for (int x : new int[] {4, 7, 11})
			brush.set(x, 2, SOUTH + 2, facing(Blocks.DARK_OAK_STAIRS, Direction.NORTH));
		// A strip of lamps and a clock over the window
		for (int x = 3; x <= 13; x += 2)
			brush.set(x, 8, SOUTH, x == 7 || x == 9 ? Blocks.REDSTONE_BLOCK : Blocks.SEA_LANTERN);
		brush.sign(8, 7, SOUTH - 1, facing(Blocks.DARK_OAK_WALL_SIGN, Direction.NORTH), true, DyeColor.YELLOW, "", "TEST CELL 4", "ENGINE RUNNING");
	}

	/** The exhaust's trunk along the ceiling to the wall, and a hood over the bed. */
	private static void ducts(ShowcaseRunGalleryBrush brush) {
		Block sheet = block("create:industrial_iron_block");
		for (int x = 9; x <= EAST - 1; x++)
			for (int y = 8; y <= 9; y++)
				for (int z = 5; z <= 6; z++)
					brush.set(x, y, z, x % 4 == 0 ? CECasingBlocks.ENGINE_RIVETED_CASING.get() : sheet);
		for (int x = 8; x <= 11; x++)
			for (int z = 4; z <= 7; z++)
				brush.set(x, 8, z, x == 8 || x == 11 || z == 4 || z == 7 ? sheet : Blocks.IRON_TRAPDOOR);
	}

	/** Pipes along the wall over painted cabinets, and a bank of fans. */
	private static void eastWall(ShowcaseRunGalleryBrush brush) {
		int x = EAST - 1;
		CasingPaint[] paints = {CasingPaint.RED, CasingPaint.YELLOW, CasingPaint.BLUE};
		Block pipe = block("create:fluid_pipe");
		for (int z = NORTH + 1; z < SOUTH; z++)
			for (int y : new int[] {4, 7})
				brush.set(x, y, z, pipe);
		for (int z : new int[] {-3, 1, 9, 13})
			for (int y = 0; y < 4; y++)
				brush.set(x, y, z, y == 0 ? CECasingBlocks.ENGINE_CASING.getDefaultState() : casing(CECasingBlocks.ENGINE_RIVETED_CASING.get(),
					paints[Math.floorMod(z, 3)]));
		for (int z : new int[] {3, 5, 7}) {
			brush.set(EAST, 1, z, AllBlocks.ENCASED_FAN.getDefaultState()
				.setValue(DirectionalKineticBlock.FACING, Direction.WEST));
			brush.set(EAST, 3, z, AllBlocks.ENCASED_FAN.getDefaultState()
				.setValue(DirectionalKineticBlock.FACING, Direction.WEST));
		}
	}

	private static void otherWalls(ShowcaseRunGalleryBrush brush) {
		Block window = block("create:industrial_iron_window");
		for (int x = WEST + 3; x <= EAST - 3; x++)
			for (int y = 5; y <= 8; y++)
				if (Math.floorMod(x - WEST, 5) != 0)
					brush.set(x, y, NORTH, window);
		for (int z = 0; z <= 6; z++)
			for (int y = 0; y <= 5; y++)
				brush.set(WEST, y, z, z == 0 || z == 6 || y == 5 ? Blocks.YELLOW_CONCRETE : block("create:industrial_iron_block"));
		ShowcaseRunGalleryProps.cabinet(brush, WEST + 1, 0, 9, false, CasingPaint.RED);
	}

	/** Parts, tools and fuel on wheels round the bed. */
	private static void trolleys(ShowcaseRunGalleryBrush brush) {
		for (int[] table : new int[][] {{15, 1}, {15, 10}, {5, 13}}) {
			for (int dx = 0; dx <= 1; dx++) {
				brush.set(table[0] + dx, 0, table[1], casing(CECasingBlocks.ENGINE_LOUVRED_CASING.get(), table[1] == 10 ? CasingPaint.RED : CasingPaint.CYAN));
				brush.slab(table[0] + dx, 1, table[1], Blocks.SMOOTH_STONE_SLAB, false);
			}
		}
		brush.set(16, 0, 4, block("create_engines:cylinder"));
		brush.set(16, 0, 7, block("create_engines:turbocharger"));
		brush.set(10, 0, 13, ShowcaseRunGalleryBrush.log(block("create_engines:crankshaft"), Axis.X));
		ShowcaseRunGalleryProps.cans(brush, 3, 0, 13, 2, Direction.NORTH);
		for (int[] cone : new int[][] {{-4, 13}, {13, -2}, {14, 12}})
			brush.set(cone[0], 0, cone[1], Blocks.ORANGE_CANDLE);
	}
}
