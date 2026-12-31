package com.createengines.client;

import static com.createengines.client.ShowcaseRun.axisX;
import static com.createengines.client.ShowcaseRunGalleryBrush.facing;
import static com.createengines.client.ShowcaseRunGalleryBrush.log;
import static com.createengines.client.ShowcaseRunGalleryBrush.stair;
import static com.createengines.client.ShowcaseRunGalleryProps.block;
import static com.createengines.client.ShowcaseRunGalleryProps.casing;

import com.createengines.client.ShowcaseRunGalleryEngines.Plinth;
import com.createengines.client.ShowcaseRunGalleryGround.Plot;
import com.createengines.content.CasingPaint;
import com.createengines.content.turbo.TurbochargerBlock;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CECasingBlocks;
import com.simibubi.create.AllBlocks;

import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * The small engines' place: a machine shop of timber and plaster with rooflights and tall windows on a garden, a line shaft under the beams, benches,
 * shelves of parts, and a table where the newest ones are set out. Part of {@link ShowcaseRunGallery}.
 */
final class ShowcaseRunGalleryWorkshop {

	private static final int WEST = -9;
	private static final int EAST = 16;
	private static final int NORTH = -9;
	private static final int SOUTH = 12;
	private static final int BEAM = 8;
	private static final Plot PLOT = new Plot(WEST - 3, EAST + 10, NORTH - 2, SOUTH + 12);
	private static final Plinth BED = new Plinth(Blocks.STONE_BRICKS, Blocks.SPRUCE_PLANKS, Blocks.POLISHED_ANDESITE,
		Blocks.SMOOTH_STONE, Blocks.STONE_BRICK_STAIRS, CasingPaint.BLUE);

	private ShowcaseRunGalleryWorkshop() {
	}

	static void land(ShowcaseRunGalleryBrush brush) {
		ShowcaseRunGalleryGround.level(brush, PLOT, 10, 0, (x, z, away, patch, random) -> away > 6 ? null : Blocks.GRASS_BLOCK.defaultBlockState());
	}

	static void management(ShowcaseRunGalleryBrush brush, ServerPlayer player) {
		room(brush);
		ShowcaseRunGalleryEngines.managed(brush, BED);
		bedside(brush);
		// On the parts laid out on the table
		ShowcaseRunGalleryProps.fillLight(brush, 4, 9, 14, -2, -2);
		ShowcaseRunGalleryProps.fillLight(brush, 3, 10, 13, -2, -2);
	}

	static void precision(ShowcaseRunGalleryBrush brush, ServerPlayer player) {
		room(brush);
		ShowcaseRunGalleryEngines.precision(brush, BED);
		bedside(brush);
	}

	/** On the corners of the bed: tools, a plant in the sun, a stool with a mug's worth of light. */
	private static void bedside(ShowcaseRunGalleryBrush brush) {
		ShowcaseRunGalleryProps.kit(brush, 7, 1, -1, "brown");
		brush.set(-1, 1, 5, Blocks.POTTED_FERN);
		brush.set(0, 1, 5, Blocks.LANTERN);
		brush.set(7, 1, 5, Blocks.POTTED_AZALEA);
		ShowcaseRunGalleryProps.cans(brush, 4, 1, 5, 2, Direction.NORTH);
		ShowcaseRunGalleryProps.keyLights(brush, BEAM, new int[] {-6, -2, 2}, new int[] {-7, -5, -2});
		ShowcaseRunGalleryProps.fillLight(brush, 3, -1, 7, -2, -2);
	}

	private static void room(ShowcaseRunGalleryBrush brush) {
		shell(brush);
		lineShaft(brush);
		southBench(brush);
		shelves(brush);
		table(brush);
		garden(brush);
		ShowcaseRunGalleryProps.animal(brush, EntityType.CAT, 5.5, 2, SOUTH - 0.5, 150);
	}

	private static void shell(ShowcaseRunGalleryBrush brush) {
		for (int x = WEST; x <= EAST; x++)
			for (int z = NORTH; z <= SOUTH; z++) {
				brush.set(x, -1, z, z % 3 == 0 ? Blocks.STRIPPED_OAK_WOOD.defaultBlockState() : Blocks.OAK_PLANKS.defaultBlockState());
				boolean light = z > NORTH + 1 && z < 6 && Math.floorMod(x - WEST, 5) > 0;
				brush.set(x, BEAM + 1, z, light && x < EAST ? Blocks.GLASS : Blocks.SPRUCE_PLANKS);
				boolean alongZ = x == WEST || x == EAST;
				if (!alongZ && z != NORTH && z != SOUTH)
					continue;
				int along = Math.floorMod(alongZ ? z - NORTH : x - WEST, 5);
				Axis axis = alongZ ? Axis.Z : Axis.X;
				for (int y = 0; y <= BEAM; y++)
					brush.set(x, y, z, y == 0 ? Blocks.STONE_BRICKS.defaultBlockState()
						: along == 0 ? log(Blocks.STRIPPED_SPRUCE_LOG, Axis.Y)
							: y == 2 || y == 7 || y == BEAM ? log(Blocks.STRIPPED_SPRUCE_LOG, axis)
								: y == 1 ? Blocks.BRICKS.defaultBlockState()
									: x == EAST ? Blocks.MUSHROOM_STEM.defaultBlockState() : block("create:ornate_iron_window").defaultBlockState());
			}
		// Beams across, braced from the posts, lamps between
		for (int x = WEST + 5; x < EAST; x += 5) {
			for (int z = NORTH + 1; z < SOUTH; z++)
				brush.set(x, BEAM, z, log(Blocks.STRIPPED_SPRUCE_LOG, Axis.Z));
			brush.bracket(x, BEAM - 1, SOUTH - 1, Blocks.SPRUCE_STAIRS, Direction.SOUTH);
			brush.bracket(x, BEAM - 1, NORTH + 1, Blocks.SPRUCE_STAIRS, Direction.NORTH);
			for (int z : new int[] {-3, 7})
				brush.hang(x, BEAM - 2, z, Blocks.LANTERN);
			brush.light(x, 5, 0, 14);
			brush.light(x, 5, 6, 14);
			brush.light(x + 2, 3, 9, 14);
		}
	}

	/** A shaft in hangers the length of the shop, with a cog over each machine that takes its turn from it. */
	private static void lineShaft(ShowcaseRunGalleryBrush brush) {
		int z = SOUTH - 3;
		for (int x = WEST + 1; x < EAST; x++) {
			boolean cog = x == 1 || x == 9;
			brush.raw(x, BEAM - 1, z, axisX((cog ? AllBlocks.LARGE_COGWHEEL.get() : AllBlocks.SHAFT.get()).defaultBlockState()));
		}
		ShowcaseRunBuild.motor(brush.level, brush.pos(EAST, BEAM - 1, z), Direction.WEST, 24);
	}

	/** The bench under the windows: a vice, a grindstone, jars, parts in work, tools over it on the posts. */
	private static void southBench(ShowcaseRunGalleryBrush brush) {
		int z = SOUTH - 1;
		for (int x = -4; x <= 9; x++) {
			brush.set(x, 0, z, Math.floorMod(x, 4) == 0 ? log(Blocks.STRIPPED_DARK_OAK_LOG, Axis.Y) : Math.floorMod(x, 4) == 2
				? facing(Blocks.BARREL, Direction.NORTH) : casing(CECasingBlocks.ENGINE_LOUVRED_CASING.get(), CasingPaint.GREEN));
			brush.set(x, 1, z, Blocks.SMOOTH_STONE_SLAB);
		}
		brush.set(12, 0, z, Blocks.SMITHING_TABLE);
		brush.set(13, 0, z, Blocks.ANVIL);
		brush.set(14, 0, z, Blocks.GRINDSTONE.defaultBlockState()
			.setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.ATTACH_FACE,
				net.minecraft.world.level.block.state.properties.AttachFace.FLOOR));
		String[] tools = {"create:wrench", "create_engines:timing_tool", "create_engines:bank_builder"};
		for (int i = 0; i < tools.length; i++)
			ShowcaseRunGalleryProps.tool(brush, WEST + 5 + 5 * i, 4, z, Direction.NORTH, tools[i]);
	}

	/** The east wall: three shelves of parts and boxes from floor to beam. */
	private static void shelves(ShowcaseRunGalleryBrush brush) {
		int x = EAST - 1;
		Block[] goods = {block("create_engines:cylinder"), Blocks.BARREL, block("create_engines:muffler"), block("create_engines:jerry_can"), Blocks.BARREL,
			block("create_engines:battery"), block("create_engines:cylinder_head"), Blocks.CHISELED_BOOKSHELF, block("create:cogwheel"),
			block("create_engines:precision_cylinder")};
		int next = 0;
		for (int z = NORTH + 2; z <= SOUTH - 3; z++) {
			boolean post = Math.floorMod(z - NORTH, 5) == 0;
			for (int y = 0; y <= 6; y++)
				if (post)
					brush.set(x, y, z, log(Blocks.STRIPPED_SPRUCE_LOG, Axis.Y));
				else if (y % 2 == 1)
					brush.slab(x, y, z, Blocks.SPRUCE_SLAB, true);
				else if (brush.random.nextInt(5) > 0)
					brush.set(x, y, z, goods[next++ % goods.length].defaultBlockState());
		}
	}

	/** A long table with a runner of felt, the flywheel, dynamometer and both turbos set out on it. */
	private static void table(ShowcaseRunGalleryBrush brush) {
		for (int x = 9; x <= 14; x++)
			for (int z = -1; z <= 1; z++) {
				if ((x == 9 || x == 14) && z != 0)
					brush.set(x, 0, z, log(Blocks.STRIPPED_DARK_OAK_LOG, Axis.Y));
				else
					brush.slab(x, 0, z, Blocks.DARK_OAK_SLAB, true);
				if (z == 0)
					brush.set(x, 1, z, Blocks.RED_CARPET);
			}
		brush.raw(9, 1, 0, axisX(CEBlocks.CAST_FLYWHEEL.getDefaultState()));
		brush.raw(11, 1, 0, CEBlocks.DYNO.getDefaultState());
		brush.raw(12, 1, 1, CEBlocks.VARIABLE_TURBOCHARGER.getDefaultState()
			.setValue(TurbochargerBlock.FACING, Direction.UP));
		brush.raw(13, 1, 0, CEBlocks.TURBOCHARGER.getDefaultState()
			.setValue(TurbochargerBlock.FACING, Direction.UP));
		for (int z = NORTH + 2; z <= SOUTH - 3; z += 4)
			brush.light(EAST - 3, 4, z, 15);
	}

	/** What the windows look out on. */
	private static void garden(ShowcaseRunGalleryBrush brush) {
		for (int[] tree : new int[][] {{-5, 21, 6}, {4, 24, 7}, {14, 21, 6}, {22, 10, 6}})
			brush.tree(tree[0], brush.top(tree[0], tree[1]), tree[1], tree[2], Blocks.BIRCH_LOG, Blocks.BIRCH_LEAVES, 3.4);
		for (int x = -7; x <= 14; x += 3)
			ShowcaseRunGalleryProps.bush(brush, x, SOUTH + 5, 1.5, Blocks.AZALEA_LEAVES, Blocks.FLOWERING_AZALEA_LEAVES);
		for (int x = WEST; x <= EAST; x++) {
			brush.set(x, 0, SOUTH + 1, stair(Blocks.SPRUCE_STAIRS, Direction.NORTH, true));
			brush.set(x, 1, SOUTH + 1, x % 3 == 0 ? Blocks.POTTED_OXEYE_DAISY : x % 3 == 1 ? Blocks.POTTED_CORNFLOWER : Blocks.POTTED_FERN);
		}
	}
}
