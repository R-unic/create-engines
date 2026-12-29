package com.createengines.client;

import static com.createengines.client.ShowcaseRun.axisX;
import static com.createengines.client.ShowcaseRun.set;
import static com.createengines.client.ShowcaseRunFilmYard.shaped;
import static com.createengines.client.ShowcaseRunWorks.axisState;

import com.createengines.content.CasingPaint;
import com.createengines.content.EngineCasingBlock;
import com.createengines.content.pack.PackSize;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CECasingBlocks;
import com.createengines.registry.CEFluids;
import com.createengines.registry.CETwoStrokeBlocks;
import com.simibubi.create.AllBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * The works' truck, on Create Aeronautics' Offroad wheels: a green lorry whose whole engine is one half-size pack, a crankcase two-stroke
 * triple that burns the plant oil in the tank behind the windscreen. Its shaft goes back through a clutch to the rear axle; the
 * starter is against the pack's nose with the hand crank out in front, as on the first cars. It stands on the track outside the
 * shop, is cranked, and drives off when the lever lets the clutch in. {@link ShowcaseRunFilmTruckDriver} makes it one moving
 * structure. Part of {@link ShowcaseRunFilm}.
 *
 * <p>Places are from the truck's tail, along x to its nose, on the track's middle line.
 */
final class ShowcaseRunFilmTruck {

	private static final BlockPos TAIL = new BlockPos(17, 0, -5);
	private static final int REAR_AXLE = 2;
	private static final int CAB = 4;
	private static final int CLUTCH = 6;
	private static final int DASH = 7;
	/** The pack is four long, three wide and two high. */
	private static final int PACK = 8;
	private static final int NOSE = 12;
	private static final BlockPos LEVER = new BlockPos(CLUTCH, 2, 1);
	private static final BlockPos STARTER = new BlockPos(NOSE, 1, 0);
	/** The box the truck fits in, wheels, crank and lamps with it. */
	private static final BlockPos FROM = new BlockPos(-1, 0, -2);
	private static final BlockPos TO = new BlockPos(NOSE + 2, 6, 2);

	private static BlockPos pack;

	private ShowcaseRunFilmTruck() {
	}

	static boolean present() {
		return ModList.get()
			.isLoaded("offroad");
	}

	private static BlockState green(Block casing) {
		return casing.defaultBlockState()
			.setValue(EngineCasingBlock.PAINT, CasingPaint.GREEN);
	}

	/** Builds it round its pack, once that engine's design has been taken. Nothing is under it but its wheels. */
	static void build(ServerLevel level, BlockPos corner) {
		if (!present() || ShowcaseRunFilmPacks.triple == null)
			return;
		BlockPos at = corner.offset(TAIL);
		for (int x = 0; x <= NOSE; x++)
			if (x < PACK || x == NOSE)
				ShowcaseRunFilmYard.across(level, at, x, 1, ShowcaseRunFilmTrain.frame());
		// The chassis, which the engine lies on between the cab and the nose
		for (int x = CAB; x < NOSE; x++)
			ShowcaseRunFilmYard.across(level, at, x, 0, ShowcaseRunFilmTrain.slab(Blocks.POLISHED_DEEPSLATE_SLAB, SlabType.TOP));
		pack = ShowcaseRunFilmPacks.place(level, at.offset(PACK, 1, -1), ShowcaseRunFilmPacks.triple, PackSize.HALF);
		drive(level, at);
		bed(level, at);
		cab(level, at);
		nose(level, at);
	}

	static void prime(ServerLevel level) {
		if (pack != null)
			ShowcaseRunFilmPacks.prime(level, pack, ShowcaseRunFilmPacks.plantOil());
	}

	/** From the pack's shaft back: the fuel pump's cogwheel, the clutch, a chain drive to one side, a gearbox and a chain drive to the axle. */
	private static void drive(ServerLevel level, BlockPos at) {
		set(level, at, DASH, 1, 0, axisX(AllBlocks.COGWHEEL.getDefaultState()));
		set(level, at, CLUTCH, 1, 0, axisX(AllBlocks.CLUTCH.getDefaultState()));
		// The lever's block powers the clutch beside it, which then lets go
		level.setBlock(at.offset(LEVER), Blocks.LEVER.defaultBlockState()
			.setValue(LeverBlock.FACE, AttachFace.FLOOR)
			.setValue(LeverBlock.FACING, Direction.EAST)
			.setValue(LeverBlock.POWERED, true), Block.UPDATE_ALL);
		ShowcaseRunFilmWorks.chain(level, at.offset(CLUTCH - 1, 1, 0), at.offset(CLUTCH - 1, 1, -1), Axis.X);
		set(level, at, REAR_AXLE + 2, 1, -1, axisX(AllBlocks.SHAFT.getDefaultState()));
		// On this side of the truck and not the other, or it would drive backwards
		set(level, at, REAR_AXLE + 1, 1, -1, axisState(AllBlocks.GEARBOX.get(), Axis.Y));
		ShowcaseRunFilmWorks.chain(level, at.offset(REAR_AXLE, 1, 0), at.offset(REAR_AXLE + 1, 1, 0), Axis.Z);
		for (int x : new int[] {REAR_AXLE, NOSE}) {
			ShowcaseRunRover.wheel(level, at.offset(x, 1, -1), Direction.NORTH);
			ShowcaseRunRover.wheel(level, at.offset(x, 1, 1), Direction.SOUTH);
		}
		ShowcaseRunFilmPacks.handStart(level, at.offset(STARTER), Direction.WEST);
		// The tank stands behind the pump, which pushes straight into the pack
		set(level, at, CLUTCH, 2, 0, AllBlocks.FLUID_TANK.getDefaultState());
		ShowcaseRunWorks.stockTank(level, at.offset(CLUTCH, 2, 0), new FluidStack(CEFluids.PLANT_OIL.get()
			.getSource(), 8000));
		ShowcaseRunWorks.pump(level, at, DASH, 2, 0, Direction.EAST);
	}

	/** Boards round three sides of the bed, and the shop's Ported Cylinders on it. */
	private static void bed(ServerLevel level, BlockPos at) {
		BlockState board = Blocks.SPRUCE_TRAPDOOR.defaultBlockState()
			.setValue(TrapDoorBlock.OPEN, true);
		for (int x = 0; x < CAB; x++)
			for (int side : new int[] {-1, 1})
				set(level, at, x, 2, side, board.setValue(TrapDoorBlock.FACING, side < 0 ? Direction.SOUTH : Direction.NORTH));
		set(level, at, 0, 2, 0, board.setValue(TrapDoorBlock.FACING, Direction.EAST));
		for (int x = 1; x < CAB; x++)
			set(level, at, x, 2, 0, x == 2 ? Blocks.BARREL.defaultBlockState()
				.setValue(BlockStateProperties.FACING, Direction.UP) : CETwoStrokeBlocks.PORTED_CYLINDER.getDefaultState()
					.setValue(BlockStateProperties.FACING, Direction.UP));
	}

	/** A closed back with a window, a bench, a windscreen, and a roof that runs out over the dash; the sides are open. */
	private static void cab(ServerLevel level, BlockPos at) {
		ShowcaseRunFilmYard.across(level, at, CAB, 2, green(CECasingBlocks.ENGINE_CASING.get()));
		ShowcaseRunFilmYard.across(level, at, CAB, 3, green(CECasingBlocks.ENGINE_WINDOW_CASING.get()));
		for (int side = -1; side <= 1; side++) {
			set(level, at, CAB + 1, 2, side, AllBlocks.SEATS.get(DyeColor.BROWN)
				.getDefaultState());
			if (side != 0)
				set(level, at, DASH, 2, side, green(CECasingBlocks.ENGINE_CASING.get()));
		}
		for (int side = -1; side <= 1; side++)
			shaped(level, at.offset(DASH, 3, side), Blocks.GLASS_PANE.defaultBlockState());
		for (int x = CAB; x <= DASH; x++)
			ShowcaseRunFilmYard.across(level, at, x, 4, ShowcaseRunFilmTrain.slab(Blocks.POLISHED_DEEPSLATE_SLAB, SlabType.BOTTOM));
	}

	/** A radiator between two green cheeks, with a lamp on each. */
	private static void nose(ServerLevel level, BlockPos at) {
		set(level, at, NOSE, 2, 0, CEBlocks.RADIATOR.getDefaultState());
		for (int side : new int[] {-1, 1}) {
			set(level, at, NOSE, 2, side, green(CECasingBlocks.ENGINE_CASING.get()));
			if (ShowcaseRunFilmTrain.present())
				ShowcaseRunFilmTrain.lamp(level, at.offset(NOSE + 1, 2, side), "red_small_headlight", Direction.EAST);
			else
				set(level, at, NOSE, 3, side, Blocks.LANTERN.defaultBlockState());
		}
	}

	static void crank(ServerLevel level, BlockPos corner) {
		if (present())
			ShowcaseRunFilmPacks.crank(level, corner.offset(TAIL)
				.offset(STARTER));
	}

	/** Its two corners in the world, for the driver to lift. */
	static BlockPos[] box(BlockPos corner) {
		BlockPos at = corner.offset(TAIL);
		return new BlockPos[] {at.offset(FROM), at.offset(TO)};
	}

	static BlockPos lever(BlockPos corner) {
		return corner.offset(TAIL)
			.offset(LEVER);
	}
}
