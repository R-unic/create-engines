package com.createengines.client;

import static com.createengines.client.ShowcaseRun.set;
import static com.createengines.client.ShowcaseRunFilmRails.RAIL;
import static com.createengines.client.ShowcaseRunFilmTrain.DECK;
import static com.createengines.client.ShowcaseRunFilmTrain.LOCO_EAST;
import static com.createengines.client.ShowcaseRunFilmTrain.ROOF;
import static com.createengines.client.ShowcaseRunFilmTrain.bogey;
import static com.createengines.client.ShowcaseRunFilmTrain.frame;
import static com.createengines.client.ShowcaseRunFilmTrain.row;
import static com.createengines.client.ShowcaseRunFilmTrain.slab;
import static com.createengines.client.ShowcaseRunFilmTrain.theirs;
import static com.createengines.client.ShowcaseRunFilmTrainBody.RED;
import static com.createengines.client.ShowcaseRunFilmTrainBody.WINDOWS;
import static com.createengines.client.ShowcaseRunFilmTrainBody.roof;
import static com.createengines.client.ShowcaseRunFilmYard.shaped;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.decoration.girder.GirderBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.neoforged.fml.ModList;

/**
 * What the film's locomotive pulls: two flat wagons carrying Create: Vibrant Vaults' shipping containers, and a brake van with a
 * lookout on its roof and a lamp on its veranda, so the train has an end. Part of {@link ShowcaseRunFilmTrain}.
 */
final class ShowcaseRunFilmTrainWagons {

	private static final String VAULTS = "create_vibrant_vaults";
	/** A flat wagon's length, and how far one carriage starts after the end of the one before. Two couplers touch, which is how near they join. */
	private static final int WAGON = 9;
	private static final int COUPLED = 3;
	/** The flat wagons' west ends, and the van's with its length. */
	private static final int[] FLATS = {LOCO_EAST + COUPLED, LOCO_EAST + COUPLED + WAGON + COUPLED - 1};
	private static final int VAN = FLATS[1] + WAGON + COUPLED - 1;
	private static final int VAN_LENGTH = 8;
	/** How many carriages there are behind the locomotive. */
	static final int COUNT = FLATS.length + 1;

	private ShowcaseRunFilmTrainWagons() {
	}

	static void build(ServerLevel level, BlockPos at) {
		flat(level, at, FLATS[0], new Load("cyan", 7));
		flat(level, at, FLATS[1], new Load("orange", 3), new Load("white", 3));
		van(level, at);
	}

	/** Glues each carriage by itself: between two of them only the couplers touch. */
	static void glue(ServerLevel level, BlockPos at) {
		for (int west : FLATS)
			ShowcaseRunFilmTrain.glue(level, at, west - 1, west + WAGON);
		ShowcaseRunFilmTrain.glue(level, at, VAN - 1, VAN + VAN_LENGTH);
	}

	/** A container by its dye and its length along the wagon. */
	record Load(String dye, int length) {
	}

	private static BlockState container(String dye) {
		BlockState state = ModList.get()
			.isLoaded(VAULTS) ? theirs(VAULTS + ":" + dye + "_shipping_container") : AllBlocks.ITEM_VAULT.getDefaultState();
		return state.setValue(BlockStateProperties.HORIZONTAL_AXIS, Axis.X);
	}

	/** The running gear every carriage has: two bogeys, a black beam at each end over the couplers, and a girder down each side between. */
	private static void chassis(ServerLevel level, BlockPos at, int west, int east) {
		for (int x = west + 3; x <= east - 3; x++) {
			set(level, at, x, 1, RAIL, frame());
			for (int side : new int[] {-1, 1})
				set(level, at, x, 1, RAIL + side, AllBlocks.METAL_GIRDER.getDefaultState()
					.setValue(GirderBlock.AXIS, Axis.X)
					.setValue(GirderBlock.X, true)
					.setValue(GirderBlock.Z, false)
					.setValue(GirderBlock.TOP, false)
					.setValue(GirderBlock.BOTTOM, false));
		}
		for (int x : new int[] {west + 1, east - 1})
			set(level, at, x, 1, RAIL, bogey());
		row(level, at, west, 1, frame());
		row(level, at, east, 1, frame());
		set(level, at, west - 1, 1, RAIL, theirs("knuckle", "facing", "west"));
	}

	/** A flat wagon: planks between two long black sills, a hand brake at one end, and the containers one block apart. */
	private static void flat(ServerLevel level, BlockPos at, int west, Load... loads) {
		int east = west + WAGON - 1;
		chassis(level, at, west, east);
		for (int x = west; x <= east; x++)
			row(level, at, x, DECK, slab(Blocks.DARK_OAK_SLAB, SlabType.TOP));
		sills(level, at, west, east, ShowcaseRunFilmTrainBody.BLACK);
		set(level, at, east + 1, 1, RAIL, theirs("knuckle", "facing", "east"));
		set(level, at, east, DECK + 1, RAIL + 1, theirs("handbrake", "facing", "east"));
		int from = west + 1;
		for (Load load : loads) {
			for (int x = from; x < from + load.length(); x++)
				for (int y = DECK + 1; y <= DECK + 3; y++)
					row(level, at, x, y, container(load.dye()));
			from += load.length() + 1;
		}
	}

	/** A carriage's side sheets over its running gear, left out where the works' hatch is met. */
	private static void sills(ServerLevel level, BlockPos at, int west, int east, BlockState look) {
		for (int x = west; x <= east; x++)
			for (int side : new int[] {-1, 1})
				if (side > 0 || x != ShowcaseRunFilmWorks.HATCH.getX())
					ShowcaseRunFilmPanels.panel(level, at.offset(x, DECK, RAIL + 2 * side), ShowcaseRunFilmTrainBody.out(side), look);
	}

	/** The brake van: a red cabin between two verandas under one long roof, a lookout and a stove pipe over it, and a lamp at each end. */
	private static void van(ServerLevel level, BlockPos at) {
		int east = VAN + VAN_LENGTH - 1;
		int first = VAN + 2;
		int last = east - 2;
		chassis(level, at, VAN, east);
		for (int side : new int[] {-1, 1})
			set(level, at, east + 1, 1, RAIL + side, theirs("red_buffer", "facing", "east"));
		for (int x = VAN; x <= east; x++)
			row(level, at, x, DECK, frame());
		sills(level, at, VAN, east, ShowcaseRunFilmTrainBody.RIVETS);
		for (int x = first; x <= last; x++) {
			boolean end = x == first || x == last;
			for (int side : new int[] {-1, 1}) {
				set(level, at, x, DECK + 1, RAIL + side, RED);
				set(level, at, x, DECK + 2, RAIL + side, WINDOWS);
				set(level, at, x, DECK + 3, RAIL + side, RED);
			}
			if (end) {
				set(level, at, x, DECK + 1, RAIL, RED);
				set(level, at, x, DECK + 2, RAIL, WINDOWS);
				set(level, at, x, DECK + 3, RAIL, RED);
			}
		}
		set(level, at, first + 1, DECK + 1, RAIL, theirs("create:red_seat"));
		set(level, at, first + 1, DECK + 3, RAIL, Blocks.LANTERN.defaultBlockState()
			.setValue(LanternBlock.HANGING, true));
		roof(level, at, VAN, east, ROOF);
		BlockState rail = theirs("create:brass_bars");
		for (int x : new int[] {VAN, east}) {
			for (int side : new int[] {-1, 1})
				for (int y = DECK + 2; y < ROOF; y++)
					set(level, at, x, y, RAIL + side, Blocks.IRON_BARS.defaultBlockState());
			for (int z = RAIL - 1; z <= RAIL + 1; z++)
				shaped(level, at.offset(x, DECK + 1, z), rail);
			set(level, at, x, ROOF - 1, RAIL, Blocks.LANTERN.defaultBlockState()
				.setValue(LanternBlock.HANGING, true));
		}
		// The lookout the guard sits up in to see over the containers
		for (int x = first + 1; x < last; x++) {
			row(level, at, x, ROOF + 1, WINDOWS);
			row(level, at, x, ROOF + 2, theirs("create:polished_cut_deepslate_slab"));
		}
		for (int y = ROOF + 1; y <= ROOF + 2; y++)
			set(level, at, last + 1, y, RAIL - 1, Blocks.POLISHED_BLACKSTONE_WALL.defaultBlockState());
	}

	/** Two containers left in the yard across the track, one on the other. */
	static void yard(ServerLevel level, BlockPos at) {
		String[] dyes = {"red", "light_gray"};
		for (int stack = 0; stack < dyes.length; stack++)
			for (int x = 7 + stack; x < 12 + stack; x++)
				for (int y = 3 * stack; y < 3 * stack + 3; y++)
					for (int z = RAIL + 5; z <= RAIL + 7; z++) {
						if (y == 0)
							set(level, at, x, -1, z, Blocks.GRAVEL.defaultBlockState());
						set(level, at, x, y, z, container(dyes[stack]));
					}
	}

	/** The side of the first wagon the works' hatch is met on. */
	static void hatch(ServerLevel level, BlockPos at) {
		set(level, at, ShowcaseRunFilmWorks.HATCH.getX(), DECK, RAIL - 1, ShowcaseRunFilmTrain.hatch(Direction.NORTH));
	}
}
