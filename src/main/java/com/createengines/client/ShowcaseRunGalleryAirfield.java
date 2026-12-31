package com.createengines.client;

import static com.createengines.client.ShowcaseRunGalleryBrush.facing;
import static com.createengines.client.ShowcaseRunGalleryBrush.stair;
import static com.createengines.client.ShowcaseRunGalleryProps.block;

import com.createengines.client.ShowcaseRun.Fuel;
import com.createengines.client.ShowcaseRun.Kit;
import com.createengines.client.ShowcaseRunGalleryEngines.Plinth;
import com.createengines.client.ShowcaseRunGalleryGround.Plot;
import com.createengines.content.CasingPaint;
import com.createengines.content.tool.BankBuilderItem.Layout;
import com.createengines.registry.CECasingBlocks;

import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * The blown flat six's place: a grass airfield, with a round-roofed hangar, a red biplane in front of it, a watch hut and a wind sock.
 * Part of {@link ShowcaseRunGallery}.
 */
final class ShowcaseRunGalleryAirfield {

	private static final Plot PLOT = new Plot(-12, 40, -12, 36);
	/** The hangar's mouth looks west; its middle line and how wide and deep it is. */
	private static final int MOUTH = 24;
	private static final int BACK = 38;
	private static final int LINE = 14;
	private static final int HALF = 10;

	private ShowcaseRunGalleryAirfield() {
	}

	static void land(ShowcaseRunGalleryBrush brush) {
		ShowcaseRunGalleryGround.level(brush, PLOT, 16, 6, (x, z, away, patch, random) -> {
			if (away > 6)
				return null;
			boolean apron = x > -5 && x < MOUTH + 1 && z > -4 && z < LINE + HALF + 1;
			if (apron) {
				boolean joint = Math.floorMod(x, 5) == 4 || Math.floorMod(z, 5) == 4;
				if (patch + 0.25 * random.nextDouble() > 0.85)
					return Blocks.GRASS_BLOCK.defaultBlockState();
				return (joint ? Blocks.ANDESITE : random.nextInt(8) == 0 ? Blocks.STONE
					: Blocks.SMOOTH_STONE).defaultBlockState();
			}
			return Blocks.GRASS_BLOCK.defaultBlockState();
		});
	}

	static void build(ShowcaseRunGalleryBrush brush, ServerPlayer player) {
		ShowcaseRunGalleryEngines.banked(brush, player, Layout.FLAT, 3, new Kit(Fuel.GASOLINE, 0, false, 2, false, true, false), Direction.NORTH, false,
			new Plinth(Blocks.POLISHED_DEEPSLATE, Blocks.DEEPSLATE_TILES, Blocks.POLISHED_ANDESITE, Blocks.SMOOTH_STONE,
				Blocks.POLISHED_DEEPSLATE_STAIRS, CasingPaint.YELLOW));
		brush.set(9, 1, 2, brush.barrel(Direction.UP));
		brush.set(9, 1, 3, brush.barrel(Direction.WEST));
		brush.set(9, 2, 2, block("create_engines:jerry_can"));
		ShowcaseRunGalleryProps.cans(brush, 7, 1, 2, 2, Direction.NORTH);
		hangar(brush);
		biplane(brush, 16, 4);
		hut(brush, 15, 30);
		sock(brush, 6, 24);
		odds(brush);
		ShowcaseRunGalleryGround.meadow(brush, PLOT, 0, 40, 0.9, Blocks.SHORT_GRASS, Blocks.SHORT_GRASS, Blocks.DANDELION, Blocks.OXEYE_DAISY);
	}

	/** Boards on hoops of dark timber over low brick walls, open at the front, windows in its back wall. */
	private static void hangar(ShowcaseRunGalleryBrush brush) {
		Block rib = Blocks.STRIPPED_DARK_OAK_WOOD;
		Block window = block("create:industrial_iron_window");
		for (int x = MOUTH; x <= BACK; x++)
			for (int dz = -HALF - 1; dz <= HALF + 1; dz++) {
				int z = LINE + dz;
				if (Math.abs(dz) <= HALF)
					brush.set(x, -1, z, (x + z) % 2 == 0 ? Blocks.POLISHED_ANDESITE : Blocks.SMOOTH_STONE);
				for (int y = 0; y <= HALF + 2; y++) {
					// A hoop on low walls
					double off = Math.hypot(dz, Math.max(0, y - 1) * 1.05);
					boolean shell = off <= HALF + 0.8 && off > HALF - 0.35;
					boolean mouth = x == MOUTH || (x - MOUTH) % 5 == 0;
					if (shell)
						brush.set(x, y, z, y == 0 ? Blocks.BRICKS : mouth ? rib : (x - MOUTH) % 5 == 2 && y > 6 ? Blocks.BROWN_STAINED_GLASS
							: Blocks.SPRUCE_PLANKS);
					else if (off <= HALF && x == BACK)
						brush.set(x, y, z, y == 0 ? Blocks.BRICKS : (y == 3 || y == 4 || y == 5) && Math.floorMod(dz, 4) != 0 && Math.abs(dz) < 8 ? window
							: Math.floorMod(dz, 4) == 0 ? rib : Blocks.SPRUCE_PLANKS);
				}
			}
		// Lamps over the mouth, girders and more lamps under the roof
		for (int dz : new int[] {-8, -4, 0, 4, 8}) {
			int y = (int) Math.round(Math.sqrt(HALF * HALF - dz * dz) / 1.05) + 1;
			brush.set(MOUTH - 1, y, LINE + dz, Blocks.DARK_OAK_FENCE);
			brush.hang(MOUTH - 1, y - 1, LINE + dz, Blocks.LANTERN);
		}
		for (int x = MOUTH + 3; x < BACK; x += 5)
			for (int dz = -7; dz <= 7; dz++) {
				brush.set(x, 7, LINE + dz, block("create:metal_girder").defaultBlockState()
					.setValue(com.simibubi.create.content.decoration.girder.GirderBlock.Z, true)
					.setValue(com.simibubi.create.content.decoration.girder.GirderBlock.X, false));
				if (Math.abs(dz) == 4) {
					brush.hang(x, 6, LINE + dz, Blocks.LANTERN);
					brush.light(x, 4, LINE + dz, 14);
				}
			}
		// Benches and cabinets along the sides, barrels, and a second set of wings leaning on the wall
		for (int x = MOUTH + 3; x <= BACK - 3; x++) {
			brush.set(x, 0, LINE - HALF + 2, x % 3 == 0 ? ShowcaseRunGalleryProps.casing(CECasingBlocks.ENGINE_LOUVRED_CASING.get(), CasingPaint.RED)
				: Blocks.SPRUCE_PLANKS.defaultBlockState());
			if (x % 4 == 0)
				brush.set(x, 1, LINE - HALF + 2, Blocks.LANTERN);
		}
		ShowcaseRunGalleryProps.barrels(brush, BACK - 4, 0, LINE + 6, Direction.WEST);
	}

	/** Red and cream, nose to the west: two wings with struts between them, a tall fin, and a wooden propeller. */
	private static void biplane(ShowcaseRunGalleryBrush brush, int x, int z) {
		Block red = Blocks.RED_CONCRETE;
		Block cream = Blocks.SMOOTH_SANDSTONE;
		// The propeller and the cowl
		brush.set(x, 2, z, Blocks.POLISHED_BLACKSTONE_BUTTON.defaultBlockState()
			.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
		for (int up : new int[] {1, 3})
			brush.shutter(x, up, z, Blocks.DARK_OAK_TRAPDOOR, Direction.WEST);
		for (int dy = -1; dy <= 1; dy++)
			for (int dz = -1; dz <= 1; dz++)
				if (dy == 0 || dz == 0)
					brush.set(x + 1, 2 + dy, z + dz, dy == 0 && dz == 0 ? ShowcaseRunGalleryProps.casing(CECasingBlocks.ENGINE_RIVETED_CASING.get(),
						CasingPaint.NONE) : block("create:industrial_iron_block").defaultBlockState());
		// The body, narrowing to the tail
		for (int i = 2; i <= 11; i++) {
			brush.set(x + i, 2, z, i == 4 ? cream : red);
			if (i <= 6)
				for (int side : new int[] {-1, 1})
					brush.set(x + i, 2, z + side, stair(Blocks.MANGROVE_STAIRS, side < 0 ? Direction.SOUTH : Direction.NORTH, true));
			if (i <= 7)
				brush.slab(x + i, 1, z, Blocks.MANGROVE_SLAB, true);
		}
		brush.set(x + 6, 3, z, Blocks.LIGHT_GRAY_STAINED_GLASS_PANE);
		brush.set(x + 7, 2, z, facing(Blocks.DARK_OAK_STAIRS, Direction.EAST));
		brush.set(x + 8, 3, z, stair(Blocks.MANGROVE_STAIRS, Direction.WEST, false));
		// The wings
		for (int dz = -7; dz <= 7; dz++)
			for (int i = 3; i <= 5; i++) {
				brush.slab(x + i - 1, 5, z + dz, Math.abs(dz) == 7 || Math.abs(dz) == 4 ? Blocks.SMOOTH_SANDSTONE_SLAB : Blocks.MANGROVE_SLAB, false);
				if (Math.abs(dz) > 1 && Math.abs(dz) < 7)
					brush.slab(x + i, 1, z + dz, Math.abs(dz) == 6 || Math.abs(dz) == 4 ? Blocks.SMOOTH_SANDSTONE_SLAB : Blocks.MANGROVE_SLAB, true);
			}
		for (int dz : new int[] {-5, -2, 2, 5})
			for (int y = 2; y <= 4; y++)
				brush.set(x + 3, y, z + dz, Blocks.OAK_FENCE);
		for (int dz : new int[] {-1, 1}) {
			for (int y = 3; y <= 4; y++)
				brush.set(x + 3, y, z + dz, Blocks.OAK_FENCE);
			brush.set(x + 3, 0, z + dz, Blocks.BLACK_CONCRETE);
			brush.set(x + 3, 1, z + dz, Blocks.OAK_FENCE);
		}
		// The tail
		brush.set(x + 11, 3, z, red);
		brush.set(x + 12, 3, z, red);
		brush.set(x + 12, 2, z, red);
		brush.set(x + 12, 4, z, cream);
		brush.set(x + 11, 4, z, stair(Blocks.MANGROVE_STAIRS, Direction.EAST, false));
		for (int dz : new int[] {-3, -2, -1, 1, 2, 3})
			for (int i = 11; i <= 12; i++)
				brush.slab(x + i, 2, z + dz, Math.abs(dz) == 3 ? Blocks.SMOOTH_SANDSTONE_SLAB : Blocks.MANGROVE_SLAB, true);
		brush.set(x + 12, 1, z, Blocks.OAK_FENCE);
		brush.set(x + 12, 0, z, Blocks.OAK_FENCE);
	}

	/** Where they watch the field from: a hut on legs, glazed all round. */
	private static void hut(ShowcaseRunGalleryBrush brush, int x, int z) {
		for (int dx : new int[] {-2, 2})
			for (int dz : new int[] {-2, 2})
				brush.post(x + dx, 0, 9, z + dz, Blocks.STRIPPED_OAK_LOG);
		for (int dx = -3; dx <= 3; dx++)
			for (int dz = -3; dz <= 3; dz++) {
				int out = Math.max(Math.abs(dx), Math.abs(dz));
				brush.set(x + dx, 5, z + dz, Blocks.SPRUCE_PLANKS);
				if (out == 3)
					brush.set(x + dx, 6, z + dz, Blocks.OAK_FENCE);
				if (out == 2 && Math.abs(dx) != Math.abs(dz))
					for (int y = 6; y <= 9; y++)
						brush.set(x + dx, y, z + dz, y == 6 || y == 9 ? Blocks.WHITE_CONCRETE : Blocks.GLASS_PANE);
				brush.slab(x + dx, 10, z + dz, Blocks.DEEPSLATE_TILE_SLAB, false);
				if (out < 2)
					brush.set(x + dx, 10, z + dz, Blocks.DEEPSLATE_TILES);
			}
		brush.set(x, 9, z, Blocks.SEA_LANTERN);
		brush.set(x, 11, z, Blocks.LIGHTNING_ROD);
		for (int y = 0; y <= 5; y++) {
			brush.set(x, y, z - 2, Blocks.OAK_PLANKS);
			brush.set(x, y, z - 3, facing(Blocks.LADDER, Direction.NORTH));
		}
	}

	private static void sock(ShowcaseRunGalleryBrush brush, int x, int z) {
		brush.set(x, 0, z, Blocks.WHITE_CONCRETE);
		for (int y = 1; y <= 8; y++)
			brush.set(x, y, z, Blocks.OAK_FENCE);
		for (int i = 1; i <= 4; i++)
			brush.set(x + i, i < 3 ? 8 : 7, z, i % 2 == 1 ? Blocks.ORANGE_WOOL : Blocks.WHITE_WOOL);
	}

	/** Drums and cans by the engine, chocks, white stones along the grass, and thorn trees past the field. */
	private static void odds(ShowcaseRunGalleryBrush brush) {
		for (int[] drum : new int[][] {{10, 13}, {11, 13}, {10, 14}})
			for (int y = 0; y < (drum[1] == 13 ? 2 : 1); y++)
				brush.set(drum[0], y, drum[1], ShowcaseRunGalleryProps.casing(CECasingBlocks.ENGINE_CASING.get(), y == 0 ? CasingPaint.RED : CasingPaint.YELLOW));
		ShowcaseRunGalleryProps.cans(brush, 4, 0, 11, 3, Direction.NORTH);
		brush.set(13, 0, 10, block("create_engines:cylinder"));
		brush.set(14, 0, 10, Blocks.CRAFTING_TABLE);
		for (int x = -4; x <= 12; x += 4)
			brush.set(x, 0, 27, Blocks.CALCITE);
		int[][] trees = {{-8, 32, 6}, {2, 38, 7}, {27, 34, 6}, {44, 26, 7}, {46, -2, 6}, {33, -10, 7}};
		for (int[] tree : trees)
			acacia(brush, tree[0], tree[1], tree[2]);
	}

	private static void acacia(ShowcaseRunGalleryBrush brush, int x, int z, int tall) {
		int y = brush.top(x, z);
		int lean = brush.random.nextBoolean() ? 1 : -1;
		for (int up = 0; up < tall; up++)
			brush.raw(x + (up > tall / 2 ? lean * (up - tall / 2) : 0), y + up, z, ShowcaseRunGalleryBrush.log(Blocks.ACACIA_LOG, Axis.Y));
		int top = x + lean * (tall - 1 - tall / 2);
		brush.lump(top, y + tall, z, 4.2, 0.9, 4.2, ShowcaseRunGalleryBrush.leaves(Blocks.ACACIA_LEAVES));
		brush.lump(top, y + tall + 1, z, 2.4, 0.8, 2.4, ShowcaseRunGalleryBrush.leaves(Blocks.ACACIA_LEAVES));
	}
}
