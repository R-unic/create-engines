package com.createengines.client;

import static com.createengines.client.ShowcaseRun.axisX;
import static com.createengines.client.ShowcaseRun.set;
import static com.createengines.client.ShowcaseRunWorks.axisState;

import com.createengines.content.pack.PackSize;
import com.createengines.registry.CEFluids;
import com.simibubi.create.AllBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * The works' truck, on Create Aeronautics' Offroad wheels: a green lorry whose whole engine is one third-size pack, a crankcase two-stroke
 * triple that burns the plant oil in the tank behind the windscreen. Its shaft goes back through a clutch to the rear axle; the
 * starter is against the pack's nose with the hand crank out in front, as on the first cars. It stands on the track outside the
 * shop, is cranked, and drives off when the lever lets the clutch in. This is its running gear; the bodywork over it is
 * {@link ShowcaseRunFilmTruckBody}'s, and {@link ShowcaseRunFilmTruckDriver} makes it one moving structure. Part of
 * {@link ShowcaseRunFilm}.
 *
 * <p>Places are from the truck's tail, along x to its nose, on the track's middle line.
 */
final class ShowcaseRunFilmTruck {

	static final BlockPos TAIL = new BlockPos(17, 0, -5);
	private static final int REAR_AXLE = 2;
	static final int CAB = 4;
	private static final int CLUTCH = 6;
	static final int DASH = 7;
	/** Where the bonnet begins, and the cell the pack's shaft leaves by behind it: the pack is three long, two wide and one high. */
	static final int PACK = 8;
	private static final int SHAFT = PACK + 1;
	static final int NOSE = SHAFT + 3;
	static final BlockPos LEVER = new BlockPos(CLUTCH, 2, 1);
	private static final BlockPos STARTER = new BlockPos(NOSE, 1, 0);
	/** The box the truck fits in, wheels, crank and lamps with it. */
	private static final BlockPos FROM = new BlockPos(-1, 0, -3);
	private static final BlockPos TO = new BlockPos(NOSE + 2, 6, 3);

	private static BlockPos pack;

	private ShowcaseRunFilmTruck() {
	}

	static boolean present() {
		return ModList.get()
			.isLoaded("offroad");
	}

	/** Builds it round its pack, once that engine's design has been taken. Nothing is under it but its wheels. */
	static void build(ServerLevel level, BlockPos corner) {
		if (!present() || ShowcaseRunFilmPacks.triple == null)
			return;
		BlockPos at = corner.offset(TAIL);
		for (int x = 0; x <= NOSE; x++)
			if (x < SHAFT || x == NOSE)
				ShowcaseRunFilmYard.across(level, at, x, 1, ShowcaseRunFilmTrain.frame());
		// The chassis, which the engine lies on between the cab and the nose
		for (int x = CAB; x < NOSE; x++)
			ShowcaseRunFilmYard.across(level, at, x, 0, ShowcaseRunFilmTrain.slab(Blocks.POLISHED_DEEPSLATE_SLAB, SlabType.TOP));
		pack = ShowcaseRunFilmPacks.placeByShaft(level, at.offset(SHAFT, 1, 0), ShowcaseRunFilmPacks.triple, PackSize.THIRD);
		drive(level, at);
		ShowcaseRunFilmTruckBody.build(level, at);
		ShowcaseRunFilmBank.build(level, corner);
	}

	/** Its first fuel, and its lamps lit. */
	static void prime(ServerLevel level, BlockPos corner) {
		if (pack == null)
			return;
		ShowcaseRunFilmPacks.prime(level, pack, ShowcaseRunFilmPacks.plantOil());
		ShowcaseRunFilmTruckBody.light(level, corner.offset(TAIL));
	}

	/** From the pack's shaft back: the fuel pump's cogwheel, the clutch, a chain drive to one side, a gearbox and a chain drive to the axle. */
	private static void drive(ServerLevel level, BlockPos at) {
		set(level, at, PACK, 1, 0, axisX(AllBlocks.SHAFT.getDefaultState()));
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
		// Turned up, the wheels would ask for more than the engine has. The redstone block is shut in under the bed: under the
		// chassis it would drag on the ground
		ShowcaseRunFilmWorks.gearDown(level, at.offset(REAR_AXLE, 1, 0), at.offset(REAR_AXLE - 1, 1, 0));
		for (int x : new int[] {REAR_AXLE, NOSE}) {
			ShowcaseRunRover.wheel(level, at.offset(x, 1, -1), Direction.NORTH);
			ShowcaseRunRover.wheel(level, at.offset(x, 1, 1), Direction.SOUTH);
		}
		ShowcaseRunFilmPacks.handStart(level, at.offset(STARTER), Direction.WEST);
		// The tank stands behind the pump, which pushes over the pack and down into it
		set(level, at, CLUTCH, 2, 0, AllBlocks.FLUID_TANK.getDefaultState());
		ShowcaseRunWorks.stockTank(level, at.offset(CLUTCH, 2, 0), new FluidStack(CEFluids.PLANT_OIL.get()
			.getSource(), 8000));
		ShowcaseRunWorks.pump(level, at, DASH, 2, 0, Direction.EAST);
		ShowcaseRunWorks.pipes(level, at, new int[][] {{PACK, 2, 0}, {SHAFT, 2, 0}});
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
}
