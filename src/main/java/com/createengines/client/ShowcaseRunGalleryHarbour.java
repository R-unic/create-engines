package com.createengines.client;

import static com.createengines.client.ShowcaseRunGalleryBrush.log;
import static com.createengines.client.ShowcaseRunGalleryProps.block;

import com.createengines.client.ShowcaseRun.Fuel;
import com.createengines.client.ShowcaseRun.Kit;
import com.createengines.client.ShowcaseRunGalleryEngines.Plinth;
import com.createengines.client.ShowcaseRunGalleryGround.Plot;
import com.createengines.client.ShowcaseRunGalleryProps.Roofing;
import com.createengines.content.CasingPaint;
import com.createengines.content.tool.BankBuilderItem.Layout;

import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * The turbo diesel six's place: a stone quay with a trawler alongside, a crane, a brick warehouse, a pier, and a lighthouse out on its
 * rock. The corner lies two blocks over the sea. Part of {@link ShowcaseRunGallery}.
 */
final class ShowcaseRunGalleryHarbour {

	private static final Plot QUAY = new Plot(-14, 34, -14, 14);
	/** The top block of the sea, and the harbour's floor. */
	private static final int SEA = -2;
	private static final int BED = -9;
	private static final int BOAT_X = -5;
	private static final int BOAT_Z = 20;
	private static final int BOAT = 21;
	/** How tall the lighthouse is, up to its gallery. */
	private static final int TOWER = 18;

	private ShowcaseRunGalleryHarbour() {
	}

	static void land(ShowcaseRunGalleryBrush brush) {
		ShowcaseRunGalleryGround.level(brush, QUAY, 12, 6, (x, z, away, patch, random) -> {
			if (away > 3)
				return null;
			double worn = patch + 0.3 * random.nextDouble();
			return (worn > 0.55 ? Blocks.COBBLESTONE : worn > -0.45 ? random.nextInt(8) == 0 ? Blocks.CRACKED_STONE_BRICKS : Blocks.STONE_BRICKS
				: random.nextBoolean() ? Blocks.MOSSY_STONE_BRICKS : Blocks.ANDESITE).defaultBlockState();
		});
		// Open water to the south and round the quay's far end, whatever shore was there
		for (int x = -60; x <= 90; x++)
			for (int z = 15; z <= 90; z++) {
				int top = Math.max(brush.top(x, z), SEA + 1);
				double shore = Math.max(Math.max(-40 - x, 0) / 3.0, Math.max(x - 70, 0) / 3.0);
				if (shore > 0 && top > SEA + 1)
					continue;
				for (int y = Math.min(top + 12, 40); y > SEA; y--)
					if (!brush.state(x, y, z)
						.isAir())
						brush.raw(x, y, z, Blocks.AIR.defaultBlockState());
				for (int y = SEA; y > BED; y--)
					brush.level.setBlock(brush.pos(x, y, z), Blocks.WATER.defaultBlockState(), Block.UPDATE_CLIENTS);
				brush.level.setBlock(brush.pos(x, BED, z), Blocks.SAND.defaultBlockState(), Block.UPDATE_CLIENTS);
			}
	}

	static void build(ShowcaseRunGalleryBrush brush, ServerPlayer player) {
		ShowcaseRunGalleryEngines.banked(brush, player, Layout.INLINE, 6, new Kit(Fuel.DIESEL, 1, false, 0, false, false, false), Direction.UP, false,
			new Plinth(Blocks.POLISHED_ANDESITE, Blocks.SPRUCE_PLANKS, Blocks.STONE_BRICKS, Blocks.POLISHED_ANDESITE,
				Blocks.POLISHED_ANDESITE_STAIRS, CasingPaint.GREEN));
		brush.set(12, 1, 8, brush.barrel(Direction.UP));
		brush.set(12, 2, 8, Blocks.LANTERN);
		brush.set(12, 1, 7, brush.barrel(Direction.NORTH));
		quay(brush);
		trawler(brush);
		warehouse(brush);
		crane(brush, 15, 11);
		pier(brush, 24);
		lighthouse(brush, -52, 28);
		stall(brush, -11, 8);
		goods(brush);
	}

	/** The quay's wall down into the water, its coping, bollards with chains between them, and tyres to lie against. */
	private static void quay(ShowcaseRunGalleryBrush brush) {
		for (int x = QUAY.west() - 6; x <= QUAY.east() + 6; x++) {
			for (int y = -1; y >= BED; y--)
				brush.set(x, y, 14, y == -1 ? Blocks.POLISHED_ANDESITE : y == SEA ? brush.random.nextBoolean() ? Blocks.MOSSY_STONE_BRICKS
					: Blocks.MOSSY_COBBLESTONE : Blocks.STONE_BRICKS);
			if (Math.floorMod(x, 5) == 0 && x > QUAY.west()) {
				brush.set(x, 0, 14, Blocks.POLISHED_BLACKSTONE_WALL);
				brush.slab(x, 1, 14, Blocks.POLISHED_BLACKSTONE_SLAB, false);
			}
			if (Math.floorMod(x, 5) == 2)
				brush.set(x, -1, 15, Blocks.BLACK_WOOL);
		}
		for (int x : new int[] {-8, 18, 31})
			ShowcaseRunGalleryProps.lamp(brush, x, 0, 13, 5, Blocks.POLISHED_ANDESITE, Blocks.DARK_OAK_FENCE, Blocks.LANTERN, Direction.NORTH);
	}

	private static double beam(int i) {
		return i == 0 ? 2 : i < BOAT - 6 ? 2.6 : 2.6 * Math.sqrt(Math.max(0, (BOAT - 1.0 - i) / 6.0));
	}

	/** A working boat: a dark blue hull, red under the water, a white wheelhouse aft, a mast with its boom, nets and boxes of fish. */
	private static void trawler(ShowcaseRunGalleryBrush brush) {
		for (int i = 0; i < BOAT; i++) {
			int x = BOAT_X + i;
			int bow = i > BOAT - 5 ? 1 : 0;
			for (int dz = -3; dz <= 3; dz++) {
				double half = beam(i);
				if (Math.abs(dz) > half + 0.01)
					continue;
				boolean shell = Math.abs(dz) + 1 > half + 0.01 || i == 0 || Math.abs(dz) > beam(Math.min(BOAT - 1, i + 1)) + 0.01;
				int z = BOAT_Z + dz;
				if (Math.abs(dz) <= half - 1)
					brush.set(x, SEA - 2, z, Blocks.RED_CONCRETE);
				brush.set(x, SEA - 1, z, Blocks.RED_CONCRETE);
				brush.set(x, SEA, z, shell ? Blocks.RED_CONCRETE : Blocks.SPRUCE_PLANKS);
				if (shell) {
					brush.set(x, SEA + 1, z, Blocks.BLUE_CONCRETE);
					brush.set(x, SEA + 2, z, bow > 0 ? Blocks.BLUE_CONCRETE : Blocks.WHITE_CONCRETE);
					if (bow > 0)
						brush.set(x, SEA + 3, z, Blocks.WHITE_CONCRETE);
					else
						brush.slab(x, SEA + 3, z, Blocks.SPRUCE_SLAB, false);
				} else
					brush.set(x, SEA + 1, z, bow > 0 ? Blocks.BLUE_CONCRETE : Blocks.SPRUCE_PLANKS);
			}
		}
		int deck = SEA + 2;
		// The wheelhouse
		for (int i = 3; i <= 8; i++)
			for (int dz = -1; dz <= 1; dz++)
				for (int y = 0; y <= 3; y++) {
					boolean wall = i == 3 || i == 8 || dz != 0;
					brush.set(BOAT_X + i, deck + y, BOAT_Z + dz, !wall ? Blocks.AIR : y == 2 && !(i == 3 && dz != 0) ? Blocks.LIGHT_BLUE_STAINED_GLASS
						: Blocks.WHITE_CONCRETE);
				}
		for (int i = 2; i <= 9; i++)
			for (int dz = -2; dz <= 2; dz++)
				brush.slab(BOAT_X + i, deck + 4, BOAT_Z + dz, Blocks.MANGROVE_SLAB, false);
		brush.set(BOAT_X + 5, deck + 3, BOAT_Z, Blocks.SEA_LANTERN);
		// Its funnel, and a lamp on a short mast
		for (int y = 4; y <= 7; y++)
			brush.set(BOAT_X + 4, deck + y, BOAT_Z, y == 7 ? Blocks.BLACK_CONCRETE : y == 5 ? Blocks.WHITE_CONCRETE : Blocks.RED_CONCRETE);
		brush.set(BOAT_X + 7, deck + 4, BOAT_Z, Blocks.MANGROVE_PLANKS);
		for (int y = 5; y <= 8; y++)
			brush.set(BOAT_X + 7, deck + y, BOAT_Z, y == 8 ? Blocks.LANTERN : Blocks.SPRUCE_FENCE);
		// The working mast, its boom over the deck with a net on it, and stays to the bow
		brush.post(BOAT_X + 12, deck - 1, deck + 9, BOAT_Z, Blocks.STRIPPED_SPRUCE_LOG);
		brush.set(BOAT_X + 12, deck + 10, BOAT_Z, Blocks.LANTERN);
		for (int i = 13; i <= 17; i++)
			brush.set(BOAT_X + i, deck + 6, BOAT_Z, log(Blocks.STRIPPED_SPRUCE_LOG, Axis.X));
		for (int dz : new int[] {-1, 1})
			brush.set(BOAT_X + 12, deck + 9, BOAT_Z + dz, log(Blocks.STRIPPED_SPRUCE_LOG, Axis.Z));
		for (int i = 14; i <= 16; i++)
			for (int y = 2; y <= 5; y++)
				if (y > 2 || i == 15)
					brush.set(BOAT_X + i, deck + y, BOAT_Z, Blocks.IRON_BARS);
		for (int dz : new int[] {-1, 1})
			for (int y = 6; y <= 8; y++)
				brush.set(BOAT_X + 12, deck + y, BOAT_Z + dz, Blocks.CHAIN);
		for (int[] box : new int[][] {{10, -1}, {11, 1}, {14, 1}, {15, -1}})
			brush.set(BOAT_X + box[0], deck, BOAT_Z + box[1], brush.barrel(Direction.UP));
		brush.set(BOAT_X + 11, deck, BOAT_Z - 1, Blocks.COMPOSTER);
		// A gangplank to the quay
		for (int z = 15; z <= BOAT_Z - 3; z++)
			brush.slab(BOAT_X + 10, 0, z, Blocks.SPRUCE_SLAB, false);
	}

	/** Brick, two floors, its gable and loading doors towards the quay's length. */
	private static void warehouse(ShowcaseRunGalleryBrush brush) {
		int west = 22;
		int east = 33;
		int line = 5;
		int half = 6;
		int[] roof = {13, 12, 11, 10, 9, 8, 7, 6};
		Block window = block("create:industrial_iron_window_pane");
		for (int x = west; x <= east; x++)
			for (int z = line - half; z <= line + half; z++) {
				brush.set(x, -1, z, Blocks.SPRUCE_PLANKS);
				boolean end = x == west || x == east;
				boolean side = Math.abs(z - line) == half;
				if (!end && !side)
					continue;
				int along = end ? z - line + half : x - west;
				boolean pier = along % 4 == 0;
				for (int y = 0; y < (side ? 7 : roof[Math.abs(z - line)]); y++)
					brush.set(x, y, z, y == 0 ? Blocks.STONE_BRICKS : y == 4 ? Blocks.POLISHED_ANDESITE
						: !pier && along % 4 == 2 && (y == 2 || y == 3 || y == 5) ? window : brush.random.nextInt(14) == 0 ? Blocks.GRANITE : Blocks.BRICKS);
			}
		for (int dz = -1; dz <= 1; dz++)
			for (int y = 0; y <= 9; y++)
				if (y != 4 && y != 5 && y != 9)
					brush.set(west, y, line + dz, y < 4 ? dz < 1 ? Blocks.DARK_OAK_PLANKS : Blocks.AIR : Blocks.SPRUCE_PLANKS);
				else if (y == 9 || y == 4)
					brush.set(west, y, line + dz, Blocks.POLISHED_ANDESITE);
		brush.beam(west - 2, 10, line, west, line, Blocks.STRIPPED_DARK_OAK_LOG);
		for (int y = 6; y <= 9; y++)
			brush.set(west - 2, y, line, Blocks.CHAIN);
		brush.set(west - 2, 5, line, brush.barrel(Direction.UP));
		ShowcaseRunGalleryProps.roof(brush, true, line, west - 1, east + 1, roof,
			new Roofing(Blocks.DEEPSLATE_TILE_STAIRS, Blocks.DEEPSLATE_TILES, Blocks.DEEPSLATE_TILE_SLAB, Blocks.DARK_OAK_PLANKS));
		brush.light(west + 2, 2, line, 14);
		for (int side : new int[] {-3, 3})
			brush.set(west - 1, 3, line + side, Blocks.LANTERN.defaultBlockState()
				.setValue(BlockStateProperties.HANGING, true));
		for (int side : new int[] {-3, 3})
			brush.bracket(west - 1, 4, line + side, Blocks.DARK_OAK_STAIRS, Direction.EAST);
	}

	/** A jib crane of iron lattice, a crate on its hook over the water's edge. */
	private static void crane(ShowcaseRunGalleryBrush brush, int x, int z) {
		Block lattice = block("create:metal_girder");
		for (int dx = -1; dx <= 1; dx++)
			for (int dz = -1; dz <= 1; dz++)
				brush.set(x + dx, 0, z + dz, Blocks.POLISHED_ANDESITE);
		for (int y = 1; y <= 9; y++)
			brush.set(x, y, z, lattice);
		Block body = block("create:andesite_casing");
		brush.set(x, 7, z, body);
		brush.set(x, 7, z - 1, block("create:brass_casing"));
		for (int out = 0; out <= 7; out++)
			brush.set(x, 8 + (out + 1) / 2, z + out, log(Blocks.STRIPPED_SPRUCE_LOG, Axis.Z));
		for (int y = 6; y <= 11; y++)
			brush.set(x, y, z + 7, Blocks.CHAIN);
		brush.set(x, 5, z + 7, Blocks.BARREL);
		for (int dx = -1; dx <= 1; dx++)
			brush.slab(x + dx, 4, z + 7, Blocks.SPRUCE_SLAB, true);
	}

	private static void pier(ShowcaseRunGalleryBrush brush, int x0) {
		for (int z = 15; z <= 38; z++)
			for (int x = x0; x <= x0 + 2; x++) {
				brush.set(x, -1, z, z % 4 == 0 ? Blocks.STRIPPED_SPRUCE_WOOD : Blocks.SPRUCE_PLANKS);
				if (x != x0 + 1 && z % 4 == 2)
					for (int y = z % 8 == 2 ? 1 : 0; y > BED; y--)
						if (y != -1)
							brush.set(x, y, z, log(Blocks.SPRUCE_LOG, Axis.Y));
			}
		for (int z = 18; z <= 38; z += 8)
			for (int side : new int[] {0, 2})
				brush.set(x0 + side, 2, z, Blocks.LANTERN);
		ShowcaseRunGalleryProps.barrels(brush, x0, 0, 35, Direction.WEST);
	}

	private static void lighthouse(ShowcaseRunGalleryBrush brush, int x, int z) {
		brush.lump(x, SEA, z, 10, 4.2, 9, Blocks.STONE.defaultBlockState(), Blocks.ANDESITE.defaultBlockState(), Blocks.COBBLESTONE.defaultBlockState(),
			Blocks.MOSSY_COBBLESTONE.defaultBlockState());
		for (int y = 1; y <= TOWER; y++)
			for (int dx = -4; dx <= 4; dx++)
				for (int dz = -4; dz <= 4; dz++)
					if (Math.hypot(dx, dz) <= 3.6 - 0.06 * y)
						brush.raw(x + dx, y, z + dz, (y / 4 % 2 == 0 ? Blocks.WHITE_CONCRETE : Blocks.RED_CONCRETE).defaultBlockState());
		for (int dx = -4; dx <= 4; dx++)
			for (int dz = -4; dz <= 4; dz++) {
				double off = Math.hypot(dx, dz);
				if (off <= 3.7) {
					brush.set(x + dx, TOWER + 1, z + dz, Blocks.POLISHED_BLACKSTONE);
					if (off > 2.9)
						brush.set(x + dx, TOWER + 2, z + dz, Blocks.IRON_BARS);
					else if (off > 1.5 && off <= 2.3)
						for (int y = TOWER + 2; y <= TOWER + 4; y++)
							brush.set(x + dx, y, z + dz, Blocks.GLASS);
				}
				if (off <= 2.9)
					brush.set(x + dx, TOWER + 5, z + dz, Blocks.RED_CONCRETE);
				if (off <= 1.5)
					brush.set(x + dx, TOWER + 6, z + dz, Blocks.RED_CONCRETE);
			}
		for (int y = TOWER + 2; y <= TOWER + 4; y++)
			brush.set(x, y, z, Blocks.SEA_LANTERN);
		brush.set(x, TOWER + 7, z, Blocks.LIGHTNING_ROD);
	}

	/** A fish stall under a striped awning, and lobster pots stacked beside it. */
	private static void stall(ShowcaseRunGalleryBrush brush, int x, int z) {
		for (int dx : new int[] {0, 5})
			for (int dz : new int[] {0, 3})
				for (int y = 0; y < (dz == 0 ? 3 : 4); y++)
					brush.set(x + dx, y, z + dz, Blocks.DARK_OAK_FENCE);
		for (int dx = -1; dx <= 6; dx++)
			for (int dz = -1; dz <= 4; dz++)
				brush.set(x + dx, dz < 2 ? 3 : 4, z + dz, block(dx % 2 == 0 ? "create:white_sail" : "create:blue_sail").defaultBlockState()
					.setValue(BlockStateProperties.FACING, Direction.UP));
		for (int dx = 1; dx <= 4; dx++) {
			brush.set(x + dx, 0, z, dx % 2 == 0 ? brush.barrel(Direction.UP) : brush.barrel(Direction.NORTH));
			brush.set(x + dx, 1, z, dx == 2 || dx == 3 ? Blocks.PACKED_ICE : Blocks.COMPOSTER);
		}
		brush.hang(x + 2, 2, z + 1, Blocks.LANTERN);
		brush.hang(x + 4, 2, z + 1, Blocks.LANTERN);
		for (int[] pot : new int[][] {{7, 0, 3}, {8, 0, 2}, {7, 1, 2}, {8, 1, 1}, {9, 1, 1}})
			for (int y = 0; y < pot[2]; y++)
				brush.set(x + pot[0], y, z + pot[1], Blocks.SCAFFOLDING);
		ShowcaseRunGalleryProps.barrels(brush, x + 1, 0, z - 4, Direction.NORTH);
		ShowcaseRunGalleryProps.lamp(brush, x + 6, 0, z - 5, 4, Blocks.POLISHED_ANDESITE, Blocks.DARK_OAK_FENCE, Blocks.LANTERN, Direction.WEST);
	}

	/** Boxes, barrels and nets along the quay, and two cats who know what is in them. */
	private static void goods(ShowcaseRunGalleryBrush brush) {
		int[][] stacks = {{17, 7, 2}, {18, 7, 3}, {18, 8, 1}, {17, 8, 2}, {19, 8, 2}};
		for (int[] stack : stacks)
			for (int y = 0; y < stack[2]; y++)
				brush.set(stack[0], y, stack[1], y % 2 == 0 ? brush.barrel(Direction.UP) : brush.barrel(Direction.WEST));
		for (int x = 5; x <= 8; x++)
			for (int z = 11; z <= 12; z++)
				brush.set(x, 0, z, x % 2 == 0 ? Blocks.SPRUCE_PLANKS : Blocks.STRIPPED_SPRUCE_WOOD);
		brush.set(5, 1, 12, brush.barrel(Direction.UP));
		brush.set(7, 1, 12, brush.barrel(Direction.NORTH));
		brush.set(8, 1, 11, Blocks.COMPOSTER);
		ShowcaseRunGalleryProps.cans(brush, 3, 0, 11, 2, Direction.NORTH);
		brush.set(12, 0, 12, Blocks.WHITE_WOOL);
		brush.set(13, 0, 12, Blocks.LIGHT_GRAY_CARPET);
		ShowcaseRunGalleryProps.animal(brush, EntityType.CAT, 10.5, 0, 11.6, 150);
		ShowcaseRunGalleryProps.animal(brush, EntityType.CAT, 6.5, 1, 11.5, 170);
	}
}
