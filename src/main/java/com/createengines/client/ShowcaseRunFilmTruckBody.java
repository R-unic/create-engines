package com.createengines.client;

import static com.createengines.client.ShowcaseRun.set;
import static com.createengines.client.ShowcaseRunFilmPanels.painted;
import static com.createengines.client.ShowcaseRunFilmPanels.panel;
import static com.createengines.client.ShowcaseRunFilmPanels.step;
import static com.createengines.client.ShowcaseRunFilmTrain.slab;
import static com.createengines.client.ShowcaseRunFilmTrain.theirs;
import static com.createengines.client.ShowcaseRunFilmYard.shaped;

import java.util.ArrayList;
import java.util.List;

import com.createengines.content.CasingPaint;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CECasingBlocks;
import com.createengines.registry.CETwoStrokeBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.redstone.link.LinkBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * The bodywork of {@link ShowcaseRunFilmTruck}, an old long-nosed lorry in one piece from its lamps to its tailboard: a black
 * chassis rail runs the whole length, the engine lies between the rails under a green bonnet with louvred sides, there are mudguards
 * over the front wheels and a step below the cab's doors, and the bed goes out over the rear wheels. The bonnet comes
 * off and goes on again ({@link #bonnet}), as it does when the engine is fitted. Part of {@link ShowcaseRunFilm}.
 *
 * <p>Places are the truck's own: from its tail, along x to its nose, on its middle line.
 */
final class ShowcaseRunFilmTruckBody {

	private static final BlockState GREEN = painted(CECasingBlocks.ENGINE_CASING.get(), CasingPaint.GREEN);
	private static final BlockState LOUVRES = painted(CECasingBlocks.ENGINE_LOUVRED_CASING.get(), CasingPaint.GREEN);
	private static final BlockState WINDOW = painted(CECasingBlocks.ENGINE_WINDOW_CASING.get(), CasingPaint.GREEN);
	private static final BlockState BLACK = painted(CECasingBlocks.ENGINE_CASING.get(), CasingPaint.BLACK);
	/** The cab's floor, the bed's and the bonnet's height, each from the ground the truck was built on. */
	private static final int FLOOR = 2;
	private static final int BONNET = 3;
	private static final int ROOF = 4;

	private static final int CAB = ShowcaseRunFilmTruck.CAB;
	private static final int DASH = ShowcaseRunFilmTruck.DASH;
	private static final int PACK = ShowcaseRunFilmTruck.PACK;
	private static final int NOSE = ShowcaseRunFilmTruck.NOSE;

	/** The link that lights the lamps, on the back of the cab, and what it and they are tuned to. */
	private static final BlockPos LINK = new BlockPos(CAB - 1, FLOOR + 1, 0);
	private static final ItemStack[] LAMPS = {new ItemStack(Items.GLOWSTONE_DUST), new ItemStack(Items.GREEN_DYE)};

	/** The driver's, behind the steering wheel. */
	static final BlockPos SEAT = new BlockPos(CAB + 1, FLOOR, -1);

	private ShowcaseRunFilmTruckBody() {
	}

	private static Direction out(int side) {
		return side < 0 ? Direction.NORTH : Direction.SOUTH;
	}

	static void build(ServerLevel level, BlockPos at) {
		bed(level, at);
		cab(level, at);
		lampSwitch(level, at);
		nose(level, at);
		guards(level, at);
		for (int side : new int[] {-1, 1})
			for (int x = CAB; x < NOSE; x++)
				panel(level, at.offset(x, 1, 2 * side), out(side), BLACK);
		bonnet(level, at, true);
	}

	/** One sheet of the bonnet, from the truck's tail. */
	record Sheet(BlockPos at, Direction out, BlockState look) {

		void set(ServerLevel level, BlockPos tail, boolean on) {
			sheet(level, tail.offset(at), out, look, on);
		}
	}

	/** The bonnet's lid and its louvred side, those on the works' side first and the lid last, as they are fitted. */
	static List<Sheet> bonnet() {
		List<Sheet> sheets = new ArrayList<>();
		for (int side : new int[] {1, -1})
			for (int x = PACK; x < NOSE; x++)
				sheets.add(new Sheet(new BlockPos(x, FLOOR, 2 * side), out(side), LOUVRES));
		for (int side = 1; side >= -1; side--)
			for (int x = PACK; x <= NOSE; x++)
				sheets.add(new Sheet(new BlockPos(x, BONNET, side), Direction.UP, GREEN));
		return sheets;
	}

	/** Puts the whole bonnet on, or takes it off so the engine is seen. */
	static void bonnet(ServerLevel level, BlockPos at, boolean on) {
		for (Sheet sheet : bonnet())
			sheet.set(level, at, on);
	}

	/** A panel that comes off by hand. */
	static void sheet(ServerLevel level, BlockPos pos, Direction out, BlockState look, boolean on) {
		if (on)
			panel(level, pos, out, look);
		else
			ShowcaseRunFilmPanels.remove(level, pos);
	}

	/**
	 * Bearers and a plank floor that reaches out over the wheels, boards round three sides, and the first of the load: the rest is put on as it
	 * is looked at, over the boards of the near side, which lie folded down until it is.
	 */
	private static void bed(ServerLevel level, BlockPos at) {
		BlockState board = Blocks.SPRUCE_TRAPDOOR.defaultBlockState()
			.setValue(TrapDoorBlock.OPEN, true);
		for (int x = 0; x < CAB; x++) {
			ShowcaseRunFilmYard.across(level, at, x, FLOOR, Blocks.SPRUCE_PLANKS.defaultBlockState());
			for (int side : new int[] {-1, 1}) {
				set(level, at, x, FLOOR, 2 * side, slab(Blocks.SPRUCE_SLAB, SlabType.TOP));
				set(level, at, x, FLOOR + 1, 2 * side, board.setValue(TrapDoorBlock.FACING, out(-side))
					.setValue(TrapDoorBlock.OPEN, side < 0));
			}
		}
		for (int z = -1; z <= 1; z++)
			set(level, at, 0, FLOOR + 1, z, board.setValue(TrapDoorBlock.FACING, Direction.EAST));
		BlockState cylinder = CETwoStrokeBlocks.PORTED_CYLINDER.getDefaultState();
		for (int x = 1; x < CAB - 1; x++)
			set(level, at, x, FLOOR + 1, -1, cylinder.setValue(BlockStateProperties.FACING, Direction.UP));
	}

	/** Two seats behind a steering wheel, half doors, a window in the back, a windscreen, and a cream roof with rounded edges. */
	private static void cab(ServerLevel level, BlockPos at) {
		ShowcaseRunFilmYard.across(level, at, CAB, FLOOR, GREEN);
		ShowcaseRunFilmYard.across(level, at, CAB, FLOOR + 1, WINDOW);
		for (int side = -1; side <= 1; side++) {
			set(level, at, CAB + 1, FLOOR, side, AllBlocks.SEATS.get(DyeColor.BROWN)
				.getDefaultState());
			if (side != 0)
				set(level, at, DASH, FLOOR, side, GREEN);
		}
		for (int side = -1; side <= 1; side++)
			shaped(level, at.offset(DASH, FLOOR + 1, side), Blocks.GLASS_PANE.defaultBlockState());
		set(level, at, CAB + 2, FLOOR, -1, theirs("simulated:steering_wheel", "facing", "west", "on_floor", "true"));
		for (int side : new int[] {-1, 1}) {
			for (int x = CAB; x <= DASH; x++)
				panel(level, at.offset(x, FLOOR, 2 * side), out(side), GREEN);
			panel(level, at.offset(CAB, FLOOR + 1, 2 * side), out(side), WINDOW);
		}
		for (int x = CAB; x <= DASH; x++) {
			ShowcaseRunFilmYard.across(level, at, x, ROOF, slab(Blocks.SMOOTH_SANDSTONE_SLAB, SlabType.BOTTOM));
			for (int side : new int[] {-1, 1})
				panel(level, at.offset(x, ROOF, 2 * side), Direction.UP, Blocks.SMOOTH_SANDSTONE.defaultBlockState());
		}
		// A brow over the windscreen
		for (int side = -1; side <= 1; side++)
			panel(level, at.offset(DASH + 1, ROOF, side), Direction.UP, Blocks.SMOOTH_SANDSTONE.defaultBlockState());
	}

	/** A radiator between two green cheeks, with a lamp on each that hears the switch behind the cab. */
	private static void nose(ServerLevel level, BlockPos at) {
		set(level, at, NOSE, FLOOR, 0, CEBlocks.RADIATOR.getDefaultState());
		for (int side : new int[] {-1, 1}) {
			set(level, at, NOSE, FLOOR, side, GREEN);
			if (ShowcaseRunFilmTrain.present())
				ShowcaseRunFilmTrain.lamp(level, at.offset(NOSE + 1, FLOOR, side), "black_small_headlight", Direction.EAST, LAMPS[0], LAMPS[1]);
			else
				set(level, at, NOSE + 1, FLOOR, side, Blocks.LANTERN.defaultBlockState());
		}
	}

	/** The lamps' switch on the back of the cab, and the link beside it that they hear. */
	private static void lampSwitch(ServerLevel level, BlockPos at) {
		set(level, at, LINK.getX(), LINK.getY(), LINK.getZ(), AllBlocks.REDSTONE_LINK.getDefaultState()
			.setValue(BlockStateProperties.FACING, Direction.WEST));
		set(level, at, LINK.getX(), LINK.getY(), LINK.getZ() - 1, Blocks.LEVER.defaultBlockState()
			.setValue(LeverBlock.FACE, AttachFace.WALL)
			.setValue(LeverBlock.FACING, Direction.WEST));
	}

	/** Tunes the link to the lamps and throws the switch. A link has no frequency to give until it has ticked once. */
	static void light(ServerLevel level, BlockPos at) {
		LinkBehaviour link = BlockEntityBehaviour.get(level, at.offset(LINK), LinkBehaviour.TYPE);
		link.setFrequency(true, LAMPS[0]);
		link.setFrequency(false, LAMPS[1]);
		ShowcaseRunFilmWater.lever(level, at.offset(LINK)
			.north(), true);
	}

	/** Mudguards over the front wheels, and a plank step from them back along the cab. */
	private static void guards(ServerLevel level, BlockPos at) {
		for (int side : new int[] {-1, 1}) {
			// Each hangs on two stays from the nose, right over its wheel, and no wider than that
			for (int x = NOSE; x <= NOSE + 1; x++)
				panel(level, at.offset(x, FLOOR, 2 * side), Direction.UP, BLACK);
			for (int x = NOSE - 1; x <= NOSE + 1; x++)
				step(level, at.offset(x, FLOOR, 3 * side), out(-side), Half.BOTTOM, BLACK);
			for (int x = CAB; x < NOSE - 1; x++)
				set(level, at, x, 0, 2 * side, slab(Blocks.DARK_OAK_SLAB, SlabType.TOP));
		}
	}
}
