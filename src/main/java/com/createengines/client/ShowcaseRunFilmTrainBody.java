package com.createengines.client;

import static com.createengines.client.ShowcaseRun.CY;
import static com.createengines.client.ShowcaseRun.set;
import static com.createengines.client.ShowcaseRunFilmPanels.painted;
import static com.createengines.client.ShowcaseRunFilmPanels.panel;
import static com.createengines.client.ShowcaseRunFilmRails.RAIL;
import static com.createengines.client.ShowcaseRunFilmTrain.CAB_EAST;
import static com.createengines.client.ShowcaseRunFilmTrain.CAB_WEST;
import static com.createengines.client.ShowcaseRunFilmTrain.DECK;
import static com.createengines.client.ShowcaseRunFilmTrain.ENGINE;
import static com.createengines.client.ShowcaseRunFilmTrain.JOURNAL;
import static com.createengines.client.ShowcaseRunFilmTrain.LOCO_EAST;
import static com.createengines.client.ShowcaseRunFilmTrain.LOCO_WEST;
import static com.createengines.client.ShowcaseRunFilmTrain.NOSE;
import static com.createengines.client.ShowcaseRunFilmTrain.ROOF;
import static com.createengines.client.ShowcaseRunFilmTrain.TAIL;
import static com.createengines.client.ShowcaseRunFilmTrain.THROWS;
import static com.createengines.client.ShowcaseRunFilmTrain.lamp;
import static com.createengines.client.ShowcaseRunFilmTrain.row;
import static com.createengines.client.ShowcaseRunFilmTrain.theirs;
import static com.createengines.client.ShowcaseRunFilmYard.shaped;

import com.createengines.content.CasingPaint;
import com.createengines.registry.CECasingBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;

/**
 * The film train's bodywork. The locomotive is one long closed body as the streamlined diesels had: red sheet from the skirt to the
 * gutter with one white band right round it, windows in the band, louvres over it, a low nose that slopes up to the windscreen and a
 * rounded roof. The sheets of the engine room come off on the side away from the dock ({@link #hatches}), to show what runs behind
 * them. The brake van and the wagons take their colours from here. Part of {@link ShowcaseRunFilmTrain}.
 */
final class ShowcaseRunFilmTrainBody {

	static final BlockState RED = painted(CECasingBlocks.ENGINE_CASING.get(), CasingPaint.RED);
	static final BlockState BAND = painted(CECasingBlocks.ENGINE_CASING.get(), CasingPaint.WHITE);
	static final BlockState WINDOWS = painted(CECasingBlocks.ENGINE_WINDOW_CASING.get(), CasingPaint.WHITE);
	static final BlockState BLACK = painted(CECasingBlocks.ENGINE_CASING.get(), CasingPaint.BLACK);
	static final BlockState RIVETS = painted(CECasingBlocks.ENGINE_RIVETED_CASING.get(), CasingPaint.RED);
	private static final BlockState LOUVRES = painted(CECasingBlocks.ENGINE_LOUVRED_CASING.get(), CasingPaint.RED);
	private static final int DOOR = CAB_WEST + 1;
	/** The band's height, which is the cab's windows'. */
	private static final int WAIST = DECK + 2;
	private static final int REAR_JOURNAL = JOURNAL + THROWS + 1;

	private ShowcaseRunFilmTrainBody() {
	}

	static Direction out(int side) {
		return side < 0 ? Direction.NORTH : Direction.SOUTH;
	}

	static void build(ServerLevel level, BlockPos at) {
		nose(level, at);
		cab(level, at);
		tail(level, at);
		for (int side : new int[] {-1, 1})
			sides(level, at, side);
		roof(level, at);
		// Behind the windows it would be black: one of the set's unseen lights
		for (int x = JOURNAL; x <= REAR_JOURNAL; x++)
			for (int side : new int[] {-1, 1})
				if (level.getBlockState(at.offset(x, WAIST, RAIL + side))
					.isAir())
					set(level, at, x, WAIST, RAIL + side, Blocks.LIGHT.defaultBlockState()
						.setValue(BlockStateProperties.LEVEL, 15));
	}

	/** A rounded roof from one place to another: full blocks along the middle, and stairs down to either side and at both ends. */
	static void roof(ServerLevel level, BlockPos at, int west, int east, int y) {
		String stairs = "create:polished_cut_deepslate_stairs";
		for (int x = west; x <= east; x++)
			for (int side = -1; side <= 1; side++) {
				BlockPos pos = at.offset(x, y, RAIL + side);
				// The stack and the air intake stand in it
				if (!level.getBlockState(pos)
					.canBeReplaced())
					continue;
				BlockState state = side == 0 ? theirs("create:polished_cut_deepslate") : theirs(stairs, "facing", out(-side));
				if (x == west || x == east) {
					Direction in = x == west ? Direction.EAST : Direction.WEST;
					state = theirs(stairs, "facing", in, "shape", side == 0 ? "straight" : in.getClockWise() == out(-side) ? "outer_right" : "outer_left");
				}
				level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
			}
	}

	/** The nose: a white beam over the buffers, the lamps, and a slope up to the windscreen. */
	private static void nose(ServerLevel level, BlockPos at) {
		row(level, at, LOCO_WEST, DECK, BAND);
		for (int x = NOSE; x < CAB_WEST; x++)
			row(level, at, x, DECK + 1, RED);
		// Behind the big lamp, which burns only with a signal
		set(level, at, NOSE, DECK + 1, RAIL, Blocks.REDSTONE_BLOCK.defaultBlockState());
		for (int z = RAIL - 1; z <= RAIL + 1; z++)
			ShowcaseRunFilmPanels.step(level, at.offset(CAB_WEST - 1, WAIST, z), Direction.EAST, Half.BOTTOM, RED);
		lamp(level, at.offset(LOCO_WEST, DECK + 1, RAIL), "red_big_headlight", Direction.WEST);
		for (int side : new int[] {-1, 1})
			lamp(level, at.offset(LOCO_WEST, DECK + 1, RAIL + side), "white_small_headlight", Direction.WEST);
	}

	/** Windows all round, a door to each side, the driver's seat with a lantern over it, and a bell on the roof. */
	private static void cab(ServerLevel level, BlockPos at) {
		for (int x = CAB_WEST; x <= CAB_EAST; x++) {
			row(level, at, x, DECK + 1, RED);
			for (int z = RAIL - 1; z <= RAIL + 1; z++)
				if (z != RAIL || x == CAB_WEST)
					set(level, at, x, WAIST, z, WINDOWS);
			row(level, at, x, DECK + 3, RED);
		}
		for (int side : new int[] {-1, 1})
			for (String half : new String[] {"lower", "upper"})
				level.setBlock(at.offset(DOOR, DECK + (half.equals("lower") ? 1 : 2), RAIL + side),
					theirs("create:train_door", "facing", side < 0 ? Direction.SOUTH : Direction.NORTH, "half", half),
					Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		set(level, at, DOOR, DECK + 1, RAIL, theirs("create:red_seat"));
		set(level, at, DOOR, WAIST, RAIL, Blocks.AIR.defaultBlockState());
		set(level, at, DOOR, DECK + 3, RAIL, Blocks.LANTERN.defaultBlockState()
			.setValue(LanternBlock.HANGING, true));
		set(level, at, DOOR, ROOF + 1, RAIL, Blocks.BELL.defaultBlockState()
			.setValue(BellBlock.FACING, Direction.WEST));
	}

	/** The body's square end with a grille in it, and the rail of the step behind. */
	private static void tail(ServerLevel level, BlockPos at) {
		// The post on the exhaust's side is the fuel's riser
		for (int y = DECK + 1; y < CY + 2; y++)
			set(level, at, ENGINE, y, RAIL - 1, BLACK);
		for (int y = DECK + 1; y < ROOF; y++)
			for (int z = RAIL - 1; z <= RAIL + 1; z++)
				set(level, at, TAIL, y, z, z == RAIL && y != ROOF - 1 ? theirs("black_grille_grate") : y == WAIST ? BAND : RED);
		for (int z = RAIL - 1; z <= RAIL + 1; z++)
			shaped(level, at.offset(LOCO_EAST, DECK + 1, z), theirs("create:brass_bars"));
	}

	/** One side's sheets, from the skirt over the frame to the gutter. The door has none, but a step under it. */
	private static void sides(ServerLevel level, BlockPos at, int side) {
		for (int x = NOSE; x <= TAIL; x++) {
			if (x == DOOR) {
				// The step needs something to hang from, or it stays on the track when the train is put together
				set(level, at, x, 1, RAIL + side, BLACK);
				panel(level, at.offset(x, 1, RAIL + 2 * side), Direction.UP, BLACK);
				panel(level, at.offset(x, DECK + 3, RAIL + 2 * side), out(side), RED);
				continue;
			}
			panel(level, at.offset(x, DECK, RAIL + 2 * side), out(side), RIVETS);
			if (x < CAB_WEST)
				panel(level, at.offset(x, DECK + 1, RAIL + 2 * side), out(side), RED);
			else if (x < JOURNAL || x > REAR_JOURNAL)
				for (int y = DECK + 1; y < ROOF; y++)
					panel(level, at.offset(x, y, RAIL + 2 * side), out(side), y == WAIST ? x <= CAB_EAST ? WINDOWS : BAND
						: y < WAIST && x > REAR_JOURNAL ? LOUVRES : RED);
		}
		hatches(level, at, side, true);
	}

	/** Hangs the engine room's sheets on one side, or takes them off. */
	static void hatches(ServerLevel level, BlockPos at, int side, boolean on) {
		for (int x = JOURNAL; x <= REAR_JOURNAL; x++)
			for (int y = DECK + 1; y < ROOF; y++)
				ShowcaseRunFilmTruckBody.sheet(level, at.offset(x, y, RAIL + 2 * side), out(side), y == WAIST ? WINDOWS : y > WAIST ? LOUVRES
					: RED, on);
	}

	/** The roof, with two grilles over the radiator and a thin brow over the windscreen. */
	private static void roof(ServerLevel level, BlockPos at) {
		for (int x = JOURNAL + 1; x <= JOURNAL + 2; x++)
			set(level, at, x, ROOF, RAIL, theirs("black_mesh_grate"));
		roof(level, at, CAB_WEST, TAIL, ROOF);
		for (int z = RAIL - 1; z <= RAIL + 1; z++)
			panel(level, at.offset(CAB_WEST - 1, ROOF, z), Direction.UP, BLACK);
	}
}
