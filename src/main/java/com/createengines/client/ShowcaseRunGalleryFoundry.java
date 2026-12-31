package com.createengines.client;

import static com.createengines.client.ShowcaseRunGalleryProps.block;
import static com.createengines.client.ShowcaseRunGalleryProps.casing;

import java.util.List;

import com.createengines.client.ShowcaseRunGalleryEngines.Plinth;
import com.createengines.client.ShowcaseRunGalleryGround.Plot;
import com.createengines.content.CasingPaint;
import com.createengines.registry.CECasingBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.decoration.girder.GirderBlock;

import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * The coupled engine's place: a brick foundry at work, its furnace tapped into a channel of melt that runs to the moulds, under a
 * glazed iron roof and a ladle on its hoist. Part of {@link ShowcaseRunGallery}.
 */
final class ShowcaseRunGalleryFoundry {

	private static final int WEST = -10;
	private static final int EAST = 20;
	private static final int NORTH = -10;
	private static final int SOUTH = 20;
	private static final int CEILING = 13;
	private static final Plot PLOT = new Plot(WEST - 1, EAST + 1, NORTH - 1, SOUTH + 1);
	/** The furnace's middle. */
	private static final int FX = 4;
	private static final int FZ = 15;
	/** Where the roof is held up: clear of the sun's way to the engine. */
	private static final List<Integer> GIRDERS = List.of(-7, 7, 14);
	/** The near edge of the melt's run. */
	private static final int RUN = 9;

	private ShowcaseRunGalleryFoundry() {
	}

	static void land(ShowcaseRunGalleryBrush brush) {
		ShowcaseRunGalleryGround.level(brush, PLOT, 9, 0, (x, z, away, patch, random) -> away > 1 ? null : Blocks.STONE.defaultBlockState());
	}

	static void build(ShowcaseRunGalleryBrush brush, ServerPlayer player) {
		hall(brush);
		furnace(brush);
		channel(brush);
		for (int x = -1; x <= 8; x += 3)
			for (int z : new int[] {-1, 7})
				brush.light(x, 4, z, 14);
		hoist(brush);
		stock(brush);
		ShowcaseRunGalleryEngines.coupled(brush, new Plinth(Blocks.STONE_BRICKS, Blocks.POLISHED_ANDESITE, Blocks.POLISHED_DEEPSLATE,
			Blocks.POLISHED_ANDESITE, Blocks.STONE_BRICK_STAIRS, CasingPaint.NONE));
		// Castings and ingots waiting on the bed
		brush.set(7, 1, -1, Blocks.COPPER_BLOCK);
		brush.set(7, 1, 0, Blocks.IRON_BLOCK);
		brush.set(7, 2, 0, Blocks.COPPER_BLOCK);
		brush.set(6, 1, -1, Blocks.LANTERN);
		ShowcaseRunGalleryProps.keyLights(brush, CEILING - 4, new int[] {-6, -3, 0, 3}, new int[] {-5, -2, 2, 5});
		ShowcaseRunGalleryProps.fillLight(brush, 3, -1, 7, -2, -2);
		ShowcaseRunGalleryProps.fillLight(brush, 3, -2, -2, 0, 6);
	}

	/** Brick piers with tall round-headed windows between them, and lattice girders overhead. */
	private static void hall(ShowcaseRunGalleryBrush brush) {
		Block window = block("create:industrial_iron_window");
		Block girder = block("create:metal_girder");
		for (int x = WEST; x <= EAST; x++)
			for (int z = NORTH; z <= SOUTH; z++) {
				boolean wall = x == WEST || x == EAST || z == NORTH || z == SOUTH;
				brush.set(x, -1, z, brush.random.nextInt(5) == 0 ? Blocks.CRACKED_DEEPSLATE_TILES : brush.random.nextInt(6) == 0 ? Blocks.POLISHED_DEEPSLATE
					: Blocks.DEEPSLATE_TILES);
				brush.set(x, CEILING, z, wall || GIRDERS.contains(x) || z == 0 ? block("create:industrial_iron_block") : Blocks.GLASS);
				if (!wall)
					continue;
				int along = Math.floorMod(x == WEST || x == EAST ? z - NORTH : x - WEST, 6);
				for (int y = 0; y < CEILING; y++) {
					boolean pane = along > 1 && along < 5 && y > 4 && (y < 10 || y == 10 && along == 3);
					brush.set(x, y, z, pane ? window : y == 0 || y == 4 ? Blocks.POLISHED_DEEPSLATE : along == 0 && y < 12 ? Blocks.MUD_BRICKS
						: brush.random.nextInt(12) == 0 ? Blocks.GRANITE : Blocks.BRICKS);
				}
			}
		for (int x : GIRDERS)
			for (int z = NORTH + 1; z < SOUTH; z++) {
				for (int y : new int[] {CEILING - 3, CEILING - 1})
					brush.set(x, y, z, girder.defaultBlockState()
						.setValue(GirderBlock.Z, true)
						.setValue(GirderBlock.X, false));
				if (Math.floorMod(z - NORTH, 4) == 2)
					brush.set(x, CEILING - 2, z, Blocks.IRON_BARS);
				if (Math.floorMod(z - NORTH, 8) == 4)
					brush.hang(x, CEILING - 6, z, Blocks.LANTERN);
			}
	}

	/** A round stack of firebrick with iron bands, its hearth open and glowing, and the throat's fire at the roof. */
	private static void furnace(ShowcaseRunGalleryBrush brush) {
		Block band = block("create:industrial_iron_block");
		for (int dx = -4; dx <= 4; dx++)
			for (int dz = -4; dz <= 4; dz++)
				for (int y = 0; y < CEILING; y++) {
					double wide = y < 5 ? 4.3 : 4.3 - (y - 4) * 0.2;
					double off = Math.hypot(dx, dz);
					if (off > wide)
						continue;
					brush.set(FX + dx, y, FZ + dz, off < wide - 1.4 ? Blocks.MAGMA_BLOCK : y % 4 == 0 && y > 0 ? band : y < 5 && brush.random.nextInt(4) == 0
						? Blocks.CRACKED_NETHER_BRICKS : y < 5 ? Blocks.NETHER_BRICKS : brush.random.nextInt(7) == 0 ? Blocks.GRANITE : Blocks.BRICKS);
				}
		// The hearth's mouth, towards the engine
		for (int dx = -1; dx <= 1; dx++)
			for (int y = 0; y <= 3; y++)
				for (int dz = -4; dz <= -2; dz++)
					if (y < 3 || dx == 0)
						brush.set(FX + dx, y, FZ + dz, dz == -2 ? Blocks.SHROOMLIGHT : Blocks.AIR);
		for (int dx = -2; dx <= 2; dx++)
			for (int y = 0; y <= 4; y++)
				if (y == 4 || Math.abs(dx) == 2)
					brush.set(FX + dx, y, FZ - 4, casing(CECasingBlocks.ENGINE_RIVETED_CASING.get(), CasingPaint.NONE));
		// A walk round it with a rail, and its ladder
		for (int dx = -6; dx <= 6; dx++)
			for (int dz = -6; dz <= 5; dz++) {
				double off = Math.hypot(dx, dz);
				if (off > 4.2 && off < 6.2 && FX + dx < EAST) {
					brush.slab(FX + dx, 7, FZ + dz, Blocks.POLISHED_DEEPSLATE_SLAB, true);
					if (off > 5.4)
						brush.set(FX + dx, 8, FZ + dz, Blocks.IRON_BARS);
				}
			}
	}

	/** The melt's way out of the hearth and along to the moulds, sunk in the floor; the lava is still, so it stays in its bed. */
	private static void channel(ShowcaseRunGalleryBrush brush) {
		for (int z = RUN; z <= FZ - 2; z++)
			melt(brush, FX, z);
		for (int x = FX - 1; x <= EAST - 3; x++)
			for (int z = RUN; z <= RUN + 1; z++)
				melt(brush, x, z);
		for (int x = FX + 2; x <= EAST - 3; x++)
			brush.slab(x, 0, RUN + 2, Blocks.POLISHED_BLACKSTONE_SLAB, false);
		// Moulds beyond it, some full and cooling
		for (int x = FX + 6; x <= EAST - 3; x++)
			for (int z = RUN + 3; z <= RUN + 7; z++)
				if (x % 2 == 0 && z % 2 == 0)
					brush.set(x, 0, z, (x + z) % 3 == 0 ? Blocks.MAGMA_BLOCK : Blocks.SMOOTH_BASALT);
				else
					brush.set(x, 0, z, Blocks.POLISHED_BLACKSTONE_BRICKS);
	}

	private static void melt(ShowcaseRunGalleryBrush brush, int x, int z) {
		brush.set(x, -2, z, Blocks.POLISHED_BLACKSTONE);
		brush.level.setBlock(brush.pos(x, -1, z), Blocks.LAVA.defaultBlockState()
			.setValue(LiquidBlock.LEVEL, 0), Block.UPDATE_CLIENTS);
	}

	/** A ladle on its hoist over the run. */
	private static void hoist(ShowcaseRunGalleryBrush brush) {
		int z = RUN;
		for (int x = WEST + 1; x < EAST; x++)
			brush.set(x, 9, z, block("create:metal_girder").defaultBlockState()
				.setValue(GirderBlock.X, true)
				.setValue(GirderBlock.Z, false));
		int x = 17;
		brush.set(x, 8, z, casing(CECasingBlocks.ENGINE_RIVETED_CASING.get(), CasingPaint.YELLOW));
		for (int y = 6; y <= 7; y++)
			brush.set(x, y, z, Blocks.CHAIN);
		for (int dx = -1; dx <= 1; dx++)
			for (int dz = -1; dz <= 1; dz++) {
				brush.set(x + dx, 3, z + dz, Blocks.POLISHED_BLACKSTONE);
				brush.set(x + dx, 4, z + dz, dx == 0 && dz == 0 ? Blocks.SHROOMLIGHT : casing(CECasingBlocks.ENGINE_RIVETED_CASING.get(), CasingPaint.NONE)
					.getBlock());
				if (dx != 0 || dz != 0)
					brush.set(x + dx, 5, z + dz, Blocks.POLISHED_BLACKSTONE_BRICK_SLAB);
			}
	}

	/** Coal, ingots stacked crosswise, barrows of ore, tongs on the wall. */
	private static void stock(ShowcaseRunGalleryBrush brush) {
		brush.lump(16, 0, -2, 2.6, 2.2, 2.8, Blocks.COAL_BLOCK.defaultBlockState(), Blocks.COAL_BLOCK.defaultBlockState(), Blocks.BLACK_CONCRETE_POWDER
			.defaultBlockState());
		for (int[] stack : new int[][] {{11, 5, 3}, {12, 5, 2}, {11, 6, 2}})
			for (int y = 0; y < stack[2]; y++)
				brush.set(stack[0], y, stack[1], y % 2 == 0 ? Blocks.IRON_BLOCK : Blocks.COPPER_BLOCK);
		brush.set(-4, 0, 11, AllBlocks.BASIN.get());
		brush.set(-5, 0, 11, Blocks.BLAST_FURNACE.defaultBlockState()
			.setValue(BlockStateProperties.LIT, true)
			.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
		brush.set(-6, 0, 8, Blocks.ANVIL);
		ShowcaseRunGalleryProps.barrels(brush, 10, 0, -4, Direction.WEST);
		ShowcaseRunGalleryProps.cans(brush, 9, 0, 0, 2, Direction.NORTH);
		ShowcaseRunGalleryProps.woodpile(brush, -4, 0, 9, 3, 2, Blocks.SPRUCE_LOG, Axis.Z);
	}
}
