package com.createengines.client;

import static com.createengines.client.ShowcaseRunGalleryBrush.facing;
import static com.createengines.client.ShowcaseRunGalleryBrush.leaves;
import static com.createengines.client.ShowcaseRunGalleryBrush.log;
import static com.createengines.client.ShowcaseRunGalleryProps.block;

import com.createengines.client.ShowcaseRun.Fuel;
import com.createengines.client.ShowcaseRun.Kit;
import com.createengines.client.ShowcaseRunGalleryEngines.Plinth;
import com.createengines.client.ShowcaseRunGalleryGround.Plot;
import com.createengines.client.ShowcaseRunGalleryProps.Roofing;
import com.createengines.content.CasingPaint;
import com.createengines.content.tool.BankBuilderItem.Layout;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CECasingBlocks;

import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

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
				// Trodden earth, paved where the cars stand, and sand blown over the odd corner
				double worn = patch + 0.4 * random.nextDouble();
				return (worn > 0.45 ? Blocks.DIRT_PATH : worn > 0.05 ? Blocks.PACKED_MUD : worn > -0.4 ? Blocks.MUD_BRICKS : Blocks.SMOOTH_SANDSTONE)
					.defaultBlockState();
			}
			return random.nextInt(6) == 0 ? Blocks.ORANGE_TERRACOTTA.defaultBlockState() : Blocks.RED_SAND.defaultBlockState();
		});
	}

	static void build(ShowcaseRunGalleryBrush brush, ServerPlayer player) {
		ShowcaseRunGalleryEngines.banked(brush, player, Layout.VEE, 4, Kit.plain(Fuel.GASOLINE), Direction.UP, false,
			new Plinth(Blocks.CUT_SANDSTONE, Blocks.TERRACOTTA, Blocks.POLISHED_ANDESITE, Blocks.SMOOTH_STONE, Blocks.SANDSTONE_STAIRS,
				CasingPaint.RED));
		ShowcaseRunGalleryProps.fillLight(brush, 4, 0, 10, 0, 0);
		ShowcaseRunGalleryProps.fillLight(brush, 4, 11, 11, 1, 9);
		brush.set(9, 1, 2, Blocks.LANTERN);
		ShowcaseRunGalleryProps.cans(brush, 10, 1, 2, 2, Direction.NORTH);
		garage(brush);
		canopy(brush, -4, 15);
		tower(brush, -7, -15);
		pickup(brush, 9, -8);
		signs(brush);
		desert(brush);
	}

	/** Earth walls on a darker foot, beam ends out through them under a skirt of clay tiles, and a parapet over that. */
	private static void garage(ShowcaseRunGalleryBrush brush) {
		for (int x = FRONT; x <= BACK; x++)
			for (int z = NORTH; z <= SOUTH; z++) {
				boolean edge = x == FRONT || x == BACK || z == NORTH || z == SOUTH;
				brush.set(x, -1, z, Blocks.PACKED_MUD, Blocks.PACKED_MUD, Blocks.MUD_BRICKS);
				brush.set(x, ROOF, z, edge ? WALL : Blocks.PACKED_MUD);
				if (!edge)
					continue;
				for (int y = 0; y < ROOF; y++)
					brush.set(x, y, z, adobe(brush, y));
				brush.set(x, ROOF + 1, z, WALL);
				brush.slab(x, ROOF + 2, z, Blocks.BRICK_SLAB, false);
			}
		for (int z = NORTH - 1; z <= SOUTH + 1; z++) {
			brush.stairs(FRONT - 1, ROOF, z, Blocks.BRICK_STAIRS, Direction.EAST);
			if (Math.floorMod(z, 2) == 0)
				brush.set(FRONT - 1, ROOF - 1, z, log(Blocks.STRIPPED_DARK_OAK_LOG, Axis.X));
		}
		for (int x = FRONT; x <= BACK; x++) {
			brush.stairs(x, ROOF, NORTH - 1, Blocks.BRICK_STAIRS, Direction.SOUTH);
			if (x % 2 == 0)
				brush.set(x, ROOF - 1, NORTH - 1, log(Blocks.STRIPPED_DARK_OAK_LOG, Axis.Z));
		}
		bay(brush, NORTH + 2, true);
		bay(brush, NORTH + 8, false);
		office(brush);
		inside(brush);
		// Buttresses that lean on the wall between the bays, a lamp on each
		for (int z : new int[] {NORTH, NORTH + 7, NORTH + 13, SOUTH}) {
			for (int y = 0; y <= 2; y++)
				brush.set(FRONT - 1, y, z, adobe(brush, y));
			brush.stairs(FRONT - 1, 3, z, Blocks.MUD_BRICK_STAIRS, Direction.EAST);
			brush.set(FRONT - 1, ROOF - 1, z, log(Blocks.STRIPPED_DARK_OAK_LOG, Axis.X));
			brush.hang(FRONT - 1, 5, z, Blocks.LANTERN);
		}
		// A flowering creeper up the corner and along the tiles
		BlockState[] flowers = {leaves(Blocks.CHERRY_LEAVES), leaves(Blocks.CHERRY_LEAVES), leaves(Blocks.FLOWERING_AZALEA_LEAVES)};
		brush.lump(FRONT - 1, 1, NORTH - 1, 1.6, 2.4, 1.6, flowers);
		brush.lump(FRONT - 1, 5, NORTH - 1, 1.3, 3, 1.5, flowers);
		brush.lump(FRONT, ROOF + 1, NORTH, 1.6, 1.6, 3.4, flowers);
		brush.lump(FRONT, ROOF + 2, NORTH + 13, 1.4, 1.5, 2.8, flowers);
		brush.lump(FRONT - 1, 5, NORTH + 13, 0.9, 2.2, 1.2, flowers);
		// On the roof: a vent and a mast
		for (int x = 21; x <= 23; x++)
			for (int z = 3; z <= 4; z++)
				brush.set(x, ROOF + 1, z, ShowcaseRunGalleryProps.casing(CECasingBlocks.ENGINE_LOUVRED_CASING.get(), CasingPaint.NONE));
		for (int y = 1; y <= 5; y++)
			brush.set(25, ROOF + y, 15, y < 5 ? Blocks.IRON_BARS : Blocks.LIGHTNING_ROD);
		// Tyres, a drum and pots along the wall
		brush.set(FRONT - 1, 0, NORTH + 6, Blocks.BLACK_WOOL);
		brush.set(FRONT - 1, 1, NORTH + 6, Blocks.COAL_BLOCK);
		brush.set(FRONT - 2, 0, NORTH + 6, Blocks.BLACK_WOOL);
		brush.set(FRONT - 1, 0, NORTH + 1, brush.barrel(Direction.UP));
		brush.set(FRONT - 1, 1, NORTH + 1, Blocks.POTTED_CACTUS);
		brush.set(FRONT - 1, 0, NORTH + 14, Blocks.POTTED_FLOWERING_AZALEA);
		brush.set(FRONT - 2, 0, NORTH + 13, Blocks.DECORATED_POT);
	}

	/** Mud brick at the foot, then packed earth, then lime wash with the odd patch gone thin. */
	private static BlockState adobe(ShowcaseRunGalleryBrush brush, int y) {
		return y == 0 ? brush.pick(Blocks.MUD_BRICKS, Blocks.MUD_BRICKS, Blocks.PACKED_MUD)
			: y == 1 ? brush.pick(Blocks.PACKED_MUD, WALL, WALL) : brush.pick(WALL, WALL, WALL, WALL, WALL, WALL, Blocks.SMOOTH_SANDSTONE);
	}

	/** An arch five wide and five high under a timber, with a boarded door in it or the workshop's lamps behind it. */
	private static void bay(ShowcaseRunGalleryBrush brush, int north, boolean shut) {
		for (int z = north; z < north + 5; z++)
			for (int y = 0; y < 5; y++) {
				boolean post = Math.floorMod(z - north, 4) == 0;
				brush.set(FRONT, y, z, Blocks.AIR);
				if (shut)
					brush.set(FRONT + 1, y, z, y == 3 && !post ? Blocks.BROWN_STAINED_GLASS_PANE.defaultBlockState()
						: post || y == 2 || y == 0 ? log(Blocks.STRIPPED_SPRUCE_LOG, Axis.Y) : Blocks.SPRUCE_PLANKS.defaultBlockState());
			}
		brush.bracket(FRONT, 4, north, Blocks.SMOOTH_SANDSTONE_STAIRS, Direction.NORTH);
		brush.bracket(FRONT, 4, north + 4, Blocks.SMOOTH_SANDSTONE_STAIRS, Direction.SOUTH);
		brush.beam(FRONT, 5, north - 1, FRONT, north + 5, Blocks.STRIPPED_DARK_OAK_LOG);
	}

	/** A door and a window with shutters, under an awning of slats on two posts. */
	private static void office(ShowcaseRunGalleryBrush brush) {
		BlockState door = facing(Blocks.DARK_OAK_DOOR, Direction.EAST);
		brush.raw(FRONT, 0, SOUTH - 4, door);
		brush.raw(FRONT, 1, SOUTH - 4, door.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER));
		for (int z : new int[] {SOUTH - 2, SOUTH - 1})
			for (int y = 1; y <= 2; y++)
				brush.set(FRONT, y, z, block("create:dark_oak_window"));
		for (int y = 1; y <= 2; y++)
			brush.shutter(FRONT - 1, y, SOUTH - 3, Blocks.DARK_OAK_TRAPDOOR, Direction.WEST);
		for (int z = SOUTH - 5; z <= SOUTH + 1; z++) {
			brush.slab(FRONT - 1, 4, z, z % 2 == 0 ? Blocks.SPRUCE_SLAB : Blocks.DARK_OAK_SLAB, false);
			brush.slab(FRONT - 2, 3, z, z % 2 == 0 ? Blocks.SPRUCE_SLAB : Blocks.DARK_OAK_SLAB, true);
			brush.slab(FRONT - 3, 3, z, z % 2 == 0 ? Blocks.SPRUCE_SLAB : Blocks.DARK_OAK_SLAB, false);
		}
		for (int z : new int[] {SOUTH - 5, SOUTH + 1})
			for (int y = 0; y < 3; y++)
				brush.set(FRONT - 3, y, z, Blocks.DARK_OAK_FENCE);
		for (int z = SOUTH - 2; z <= SOUTH - 1; z++)
			brush.set(FRONT - 1, 0, z, facing(Blocks.SPRUCE_STAIRS, Direction.EAST));
	}

	/** What is seen past the open arch and the office window: a bench, cabinets, warm light. */
	private static void inside(ShowcaseRunGalleryBrush brush) {
		for (int z : new int[] {NORTH + 7, NORTH + 13})
			for (int y = 0; y < ROOF; y++)
				for (int x = FRONT + 1; x < BACK; x++)
					brush.set(x, y, z, adobe(brush, y));
		for (int z = NORTH + 8; z <= NORTH + 12; z++) {
			brush.set(BACK - 1, 0, z, ShowcaseRunGalleryProps.casing(CECasingBlocks.ENGINE_LOUVRED_CASING.get(), CasingPaint.RED));
			brush.slab(BACK - 1, 1, z, Blocks.SPRUCE_SLAB, false);
			brush.slab(BACK - 1, 4, z, Blocks.SPRUCE_SLAB, true);
			brush.set(BACK - 1, 5, z, z % 2 == 0 ? Blocks.BARREL : Blocks.DECORATED_POT);
		}
		brush.set(FRONT + 4, 0, NORTH + 10, CEBlocks.CYLINDER.get());
		brush.set(FRONT + 4, 0, NORTH + 11, Blocks.ANVIL);
		for (int z : new int[] {NORTH + 9, NORTH + 11, SOUTH - 2}) {
			brush.hang(FRONT + 3, 4, z, Blocks.LANTERN);
			brush.light(FRONT + 2, 3, z, 13);
		}
		brush.set(FRONT + 3, 0, SOUTH - 3, Blocks.BARREL);
		brush.set(FRONT + 3, 0, SOUTH - 2, Blocks.BARREL);
		brush.set(FRONT + 3, 1, SOUTH - 2, Blocks.POTTED_CACTUS);
	}

	/** Two pumps on an island, under a tiled roof on four braced posts with lamps along its beams. */
	private static void canopy(ShowcaseRunGalleryBrush brush, int x0, int z0) {
		int line = z0 + 3;
		ShowcaseRunGalleryProps.roof(brush, true, line, x0 - 1, x0 + 12, new int[] {10, 9, 8, 7, 6},
			new Roofing(Blocks.BRICK_STAIRS, Blocks.BRICKS, Blocks.BRICK_SLAB, Blocks.DARK_OAK_PLANKS));
		// Tiles of more than one firing
		for (int x = x0 - 1; x <= x0 + 12; x++)
			for (int z = z0 - 1; z <= z0 + 7; z++)
				for (int y = 6; y <= 9; y++)
					if (brush.state(x, y, z)
						.is(Blocks.BRICK_STAIRS) && brush.random.nextInt(4) == 0)
						brush.raw(x, y, z, Blocks.GRANITE_STAIRS.withPropertiesOf(brush.state(x, y, z)));
		for (int side : new int[] {-3, 3}) {
			brush.beam(x0 - 1, 6, line + side, x0 + 12, line + side, Blocks.STRIPPED_DARK_OAK_LOG);
			for (int x : new int[] {x0 + 1, x0 + 10}) {
				brush.set(x, 0, line + side, Blocks.MUD_BRICKS);
				brush.post(x, 1, 5, line + side, Blocks.STRIPPED_DARK_OAK_LOG);
				brush.bracket(x + 1, 5, line + side, Blocks.DARK_OAK_STAIRS, Direction.WEST);
				brush.bracket(x - 1, 5, line + side, Blocks.DARK_OAK_STAIRS, Direction.EAST);
			}
			for (int x : new int[] {x0 + 4, x0 + 7})
				brush.hang(x, 5, line + side, Blocks.LANTERN);
		}
		for (int x : new int[] {x0 + 1, x0 + 10})
			for (int z = line - 2; z <= line + 2; z++)
				brush.set(x, 6, z, log(Blocks.STRIPPED_DARK_OAK_LOG, Axis.Z));
		for (int x = x0 + 2; x <= x0 + 9; x++)
			brush.slab(x, 0, line, Blocks.MUD_BRICK_SLAB, false);
		for (int x : new int[] {x0 + 4, x0 + 7}) {
			brush.set(x, 0, line, Blocks.MUD_BRICKS);
			brush.set(x, 1, line, ShowcaseRunGalleryProps.casing(CECasingBlocks.ENGINE_LOUVRED_CASING.get(), CasingPaint.RED));
			brush.set(x, 2, line, ShowcaseRunGalleryProps.casing(CECasingBlocks.ENGINE_WINDOW_CASING.get(), CasingPaint.RED));
			brush.set(x, 3, line, Blocks.OCHRE_FROGLIGHT);
			brush.set(x, 1, line - 1, facing(Blocks.TRIPWIRE_HOOK, Direction.NORTH));
			brush.light(x, 3, line - 2, 12);
		}
		ShowcaseRunGalleryProps.cans(brush, x0 + 5, 1, line, 1, Direction.NORTH);
		brush.set(x0 + 9, 0, line, brush.barrel(Direction.UP));
		brush.set(x0 + 2, 0, line, Blocks.POTTED_CACTUS);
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
		// The station's own, a board between two posts by the road
		int x = -9;
		int z = 10;
		for (int side : new int[] {-3, 3})
			brush.post(x, 0, 11, z + side, Blocks.STRIPPED_DARK_OAK_LOG);
		brush.beam(x, 12, z - 4, x, z + 4, Blocks.STRIPPED_DARK_OAK_LOG);
		for (int y = 7; y <= 10; y++)
			for (int dz = -2; dz <= 2; dz++)
				brush.set(x, y, z + dz, y == 7 || y == 10 ? Blocks.DARK_OAK_PLANKS : Blocks.RED_TERRACOTTA);
		for (int side : new int[] {-1, 1}) {
			BlockState board = facing(Blocks.BIRCH_WALL_SIGN, side < 0 ? Direction.WEST : Direction.EAST);
			brush.sign(x + side, 9, z, board, true, DyeColor.RED, "", "V8", "FUEL");
			brush.sign(x + side, 8, z, board, true, DyeColor.BLACK, "", "OPEN", "ALL NIGHT");
			brush.hang(x, 11, z + side * 2, Blocks.LANTERN);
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
