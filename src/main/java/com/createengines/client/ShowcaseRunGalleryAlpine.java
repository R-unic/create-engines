package com.createengines.client;

import static com.createengines.client.ShowcaseRunGalleryBrush.facing;
import static com.createengines.client.ShowcaseRunGalleryBrush.log;
import static com.createengines.client.ShowcaseRunGalleryBrush.stair;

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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.SnowyDirtBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * The twin-turbo V8's place: a chalet in the snow, its windows lit, with firewood under the eaves, a frozen pond and pines. Part of
 * {@link ShowcaseRunGallery}.
 */
final class ShowcaseRunGalleryAlpine {

	private static final Plot PLOT = new Plot(-8, 28, -8, 30);
	/** The chalet's ridge runs away from the yard along this x; its front is at {@code FRONT}. */
	private static final int RIDGE = 13;
	private static final int FRONT = 15;
	private static final int BACK = 26;
	private static final int HALF = 6;
	/** The upper floor, and the wall's top. */
	private static final int LOFT = 4;
	private static final int[] ROOF = {13, 12, 11, 10, 9, 8, 7, 6, 5};

	private ShowcaseRunGalleryAlpine() {
	}

	static void land(ShowcaseRunGalleryBrush brush) {
		ShowcaseRunGalleryGround.level(brush, PLOT, 14, 3, (x, z, away, patch, random) -> {
			boolean yard = x > -6 + patch && x < 17 && z > -5 + patch && z < FRONT + 1;
			if (away > 4 || !yard)
				return away > 4 ? null : Blocks.SNOW_BLOCK.defaultBlockState();
			double worn = patch + 0.4 * random.nextDouble();
			return (worn > 0.5 ? Blocks.GRAVEL : worn > -0.1 ? Blocks.COBBLESTONE : worn > -0.4 ? Blocks.ANDESITE : Blocks.SNOW_BLOCK).defaultBlockState();
		});
	}

	static void build(ShowcaseRunGalleryBrush brush, ServerPlayer player) {
		ShowcaseRunGalleryEngines.banked(brush, player, Layout.VEE, 4, new Kit(Fuel.GASOLINE, 2, false, 0, false, false, false), Direction.UP, false,
			new Plinth(Blocks.STONE_BRICKS, Blocks.SPRUCE_PLANKS, Blocks.DEEPSLATE_TILES, Blocks.POLISHED_DEEPSLATE, Blocks.STONE_BRICK_STAIRS,
				CasingPaint.BLUE));
		ShowcaseRunGalleryProps.woodpile(brush, 9, 1, 2, 3, 1, Blocks.SPRUCE_LOG, Axis.Z);
		brush.set(8, 1, 2, Blocks.LANTERN);
		// The lamps' light on the engine, once the sun is low
		for (int x = 0; x <= 9; x += 3)
			brush.light(x, 3, 0, 12);
		chalet(brush);
		chimney(brush);
		yard(brush);
		pond(brush, 22, 2);
		pines(brush);
		drifts(brush);
	}

	private static void chalet(ShowcaseRunGalleryBrush brush) {
		int west = RIDGE - HALF;
		int east = RIDGE + HALF;
		for (int x = west; x <= east; x++)
			for (int z = FRONT; z <= BACK; z++) {
				brush.set(x, -1, z, Blocks.SPRUCE_PLANKS);
				brush.set(x, LOFT, z, Blocks.SPRUCE_PLANKS);
				if (x != west && x != east && z != FRONT && z != BACK)
					continue;
				boolean corner = (x == west || x == east) && (z == FRONT || z == BACK);
				boolean side = x == west || x == east;
				int along = side ? z - FRONT : x - west;
				// A ground floor of stone, and logs over it
				for (int y = 0; y < LOFT; y++)
					brush.set(x, y, z, corner ? log(Blocks.STRIPPED_SPRUCE_LOG, Axis.Y)
						: y > 0 && y < 3 && along % 4 == 2 ? Blocks.GLASS_PANE.defaultBlockState()
							: brush.pick(Blocks.STONE_BRICKS, Blocks.STONE_BRICKS, Blocks.COBBLESTONE, Blocks.ANDESITE));
				brush.set(x, LOFT, z, log(Blocks.STRIPPED_SPRUCE_LOG, side ? Axis.Z : Axis.X));
				for (int y = LOFT + 1; y < ROOF[Math.min(HALF, Math.abs(x - RIDGE))]; y++)
					brush.set(x, y, z, corner ? log(Blocks.STRIPPED_SPRUCE_LOG, Axis.Y) : Blocks.SPRUCE_PLANKS.defaultBlockState());
			}
		// The front: a door under a lamp, tall windows on the loft, a round of light in the gable
		brush.set(RIDGE, 0, FRONT, Blocks.AIR);
		brush.raw(RIDGE, 0, FRONT, facing(Blocks.SPRUCE_DOOR, Direction.SOUTH));
		brush.raw(RIDGE, 1, FRONT, facing(Blocks.SPRUCE_DOOR, Direction.SOUTH).setValue(BlockStateProperties.DOUBLE_BLOCK_HALF,
			net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER));
		for (int c : new int[] {-4, -3, -1, 0, 1, 3, 4})
			for (int y = LOFT + 1; y <= LOFT + (Math.abs(c) < 2 ? 4 : 2); y++)
				brush.set(RIDGE + c, y, FRONT, Blocks.GLASS_PANE);
		for (int c : new int[] {-5, -2, 2, 5})
			for (int y = LOFT + 1; y < ROOF[Math.abs(c)]; y++)
				brush.set(RIDGE + c, y, FRONT, log(Blocks.STRIPPED_SPRUCE_LOG, Axis.Y));
		brush.beam(RIDGE - 4, LOFT + 5, FRONT, RIDGE + 4, FRONT, Blocks.STRIPPED_SPRUCE_LOG);
		ShowcaseRunGalleryProps.roof(brush, false, RIDGE, FRONT - 3, BACK + 1, ROOF,
			new Roofing(Blocks.SMOOTH_QUARTZ_STAIRS, Blocks.SNOW_BLOCK, Blocks.SMOOTH_QUARTZ_SLAB, Blocks.SPRUCE_PLANKS));
		// Rafters' ends under the front of the roof
		for (int c = -7; c <= 7; c++)
			if (c != 0)
				brush.add(RIDGE + c, ROOF[Math.abs(c)] - 1, FRONT - 2, stair(Blocks.SPRUCE_STAIRS, c < 0 ? Direction.WEST : Direction.EAST, true));
		balcony(brush);
		for (int x = RIDGE - 4; x <= RIDGE + 4; x += 4)
			for (int z : new int[] {FRONT + 3, FRONT + 7}) {
				brush.set(x, LOFT + 4, z, Blocks.SHROOMLIGHT);
				brush.set(x, LOFT - 1, z, Blocks.SHROOMLIGHT);
			}
		// Curtains, and somebody's books
		for (int c : new int[] {-4, 4})
			for (int y = LOFT + 1; y <= LOFT + 2; y++)
				brush.set(RIDGE + c, y, FRONT + 5, Blocks.BOOKSHELF);
	}

	/** A balcony along the front, on brackets, with a carved rail and boxes of pine on it. */
	private static void balcony(ShowcaseRunGalleryBrush brush) {
		for (int x = RIDGE - HALF; x <= RIDGE + HALF; x++) {
			for (int out = 1; out <= 2; out++)
				brush.slab(x, LOFT, FRONT - out, Blocks.SPRUCE_SLAB, true);
			brush.set(x, LOFT + 1, FRONT - 2, x % 3 == 1 ? Blocks.SPRUCE_FENCE.defaultBlockState()
				: Blocks.SPRUCE_TRAPDOOR.defaultBlockState()
					.setValue(BlockStateProperties.OPEN, true)
					.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
		}
		for (int c : new int[] {-6, -2, 2, 6}) {
			brush.bracket(RIDGE + c, LOFT - 1, FRONT - 1, Blocks.SPRUCE_STAIRS, Direction.SOUTH);
			if (Math.abs(c) == 2)
				brush.hang(RIDGE + c, LOFT - 1, FRONT - 2, Blocks.LANTERN);
			else
				brush.post(RIDGE + c, 0, LOFT - 1, FRONT - 2, Blocks.STRIPPED_SPRUCE_LOG);
		}
		for (int c : new int[] {-6, 6})
			brush.light(RIDGE + c / 2, 3, FRONT - 3, 10);
	}

	private static void chimney(ShowcaseRunGalleryBrush brush) {
		int x = RIDGE + 4;
		int z = BACK - 4;
		for (int y = 6; y <= 14; y++)
			for (int dx = 0; dx <= 1; dx++)
				for (int dz = 0; dz <= 1; dz++)
					brush.set(x + dx, y, z + dz, Blocks.COBBLESTONE, Blocks.STONE_BRICKS, Blocks.ANDESITE);
		ShowcaseRunGalleryProps.chimneyFire(brush, x, 15, z, true);
	}

	private static void yard(ShowcaseRunGalleryBrush brush) {
		// Firewood along the wall, a chopping block, and a fire to stand round
		ShowcaseRunGalleryProps.woodpile(brush, RIDGE - HALF, 0, FRONT - 1, 4, 3, Blocks.SPRUCE_LOG, Axis.Z);
		ShowcaseRunGalleryProps.woodpile(brush, RIDGE + 2, 0, FRONT - 1, 5, 2, Blocks.SPRUCE_LOG, Axis.Z);
		brush.set(16, 0, 9, log(Blocks.STRIPPED_SPRUCE_LOG, Axis.Y));
		brush.set(16, -1, 5, Blocks.COBBLESTONE);
		brush.set(16, 0, 5, Blocks.CAMPFIRE.defaultBlockState()
			.setValue(CampfireBlock.LIT, true));
		ShowcaseRunGalleryProps.bench(brush, 18, 0, 4, 3, false, Blocks.SPRUCE_STAIRS, Direction.EAST);
		ShowcaseRunGalleryProps.bench(brush, 15, 0, 3, 3, true, Blocks.SPRUCE_STAIRS, Direction.NORTH);
		ShowcaseRunGalleryProps.barrels(brush, 13, 0, 10, Direction.NORTH);
		ShowcaseRunGalleryProps.cans(brush, 4, 0, 11, 3, Direction.NORTH);
		for (int[] lamp : new int[][] {{-5, 10}, {15, 2}, {20, 12}})
			ShowcaseRunGalleryProps.lamp(brush, lamp[0], 0, lamp[1], 4, Blocks.COBBLESTONE_WALL, Blocks.SPRUCE_FENCE, Blocks.LANTERN,
				lamp[0] < 0 ? Direction.EAST : Direction.WEST);
		// A sledge with a barrel on it
		for (int dx = 0; dx < 3; dx++)
			brush.board(20 + dx, 0, 8, Blocks.SPRUCE_TRAPDOOR, Direction.NORTH, true);
		brush.set(21, 1, 8, brush.barrel(Direction.EAST));
	}

	/** Ice, with the snow swept back off it. */
	private static void pond(ShowcaseRunGalleryBrush brush, int x, int z) {
		for (int dx = -6; dx <= 6; dx++)
			for (int dz = -6; dz <= 6; dz++) {
				double off = Math.hypot(dx, dz * 1.3) + 0.8 * Math.sin(dx * 1.1 + dz);
				if (off < 5.4)
					brush.set(x + dx, -1, z + dz, off > 4.4 ? Blocks.PACKED_ICE : brush.random.nextInt(4) == 0 ? Blocks.BLUE_ICE : Blocks.ICE);
			}
	}

	private static void pine(ShowcaseRunGalleryBrush brush, int x, int z, int tall) {
		int y = brush.top(x, z);
		brush.post(x, y, y + tall, z, Blocks.SPRUCE_LOG);
		for (int up = 2; up <= tall + 2; up++) {
			double wide = (tall + 3 - up) * 0.42 * (up % 2 == 0 ? 1.15 : 0.7);
			for (int dx = -4; dx <= 4; dx++)
				for (int dz = -4; dz <= 4; dz++)
					if (Math.hypot(dx, dz) <= Math.min(3.7, wide) && brush.free(x + dx, y + up, z + dz))
						brush.raw(x + dx, y + up, z + dz, ShowcaseRunGalleryBrush.leaves(Blocks.SPRUCE_LEAVES));
		}
	}

	private static void pines(ShowcaseRunGalleryBrush brush) {
		int[][] pines = {{2, 19, 10}, {-2, 25, 13}, {4, 28, 11}, {25, 14, 11}, {28, 21, 14}, {24, 27, 12}, {30, 9, 9}, {31, -3, 11}, {-9, 17, 9},
			{-11, 4, 10}, {-9, -9, 12}, {17, -11, 10}, {27, -8, 12}};
		for (int[] pine : pines)
			pine(brush, pine[0], pine[1], pine[2]);
	}

	/** Fresh snow on whatever lies under the open sky, but the engine and its floor. */
	private static void drifts(ShowcaseRunGalleryBrush brush) {
		for (int x = PLOT.west() - 8; x <= PLOT.east() + 8; x++)
			for (int z = PLOT.north() - 8; z <= PLOT.south() + 8; z++) {
				if (x >= -3 && x <= 12 && z >= 0 && z <= 12)
					continue;
				int y = 34;
				while (y > -14 && brush.state(x, y - 1, z)
					.isAir())
					y--;
				var under = brush.state(x, y - 1, z);
				Block block = under.getBlock();
				if (block == Blocks.ICE || block == Blocks.PACKED_ICE || block == Blocks.BLUE_ICE || block == Blocks.CAMPFIRE || block == Blocks.GRAVEL
					|| block == Blocks.COBBLESTONE && y == 0 || block == Blocks.ANDESITE && y == 0)
					continue;
				if (Blocks.SNOW.defaultBlockState()
					.canSurvive(brush.level, brush.pos(x, y, z)))
					brush.raw(x, y, z, Blocks.SNOW.defaultBlockState()
						.setValue(SnowLayerBlock.LAYERS, y > 0 ? 1 + brush.random.nextInt(2) : 1 + brush.random.nextInt(3)));
				if (under.hasProperty(SnowyDirtBlock.SNOWY))
					brush.raw(x, y - 1, z, under.setValue(SnowyDirtBlock.SNOWY, true));
			}
	}
}
