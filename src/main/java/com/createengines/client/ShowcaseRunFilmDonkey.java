package com.createengines.client;

import static com.createengines.client.ShowcaseRun.axisX;
import static com.createengines.client.ShowcaseRun.set;
import static com.createengines.client.ShowcaseRunWorks.axisState;

import com.createengines.CreateEngines;
import com.createengines.content.pack.PackSize;
import com.createengines.content.pack.PackedEngineBlockEntity;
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
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * The donkey engine on the loading dock: a packed two-stroke, the truck's own kind, that starts locomotives. A blown two-stroke
 * cannot start on its own shaft: a starter's work gives that shaft nothing to turn the blower with, and without the blower no air
 * comes in. So the donkey turns the locomotive's whole shaft, blower and fuel pump with it, through a clutch, until it fires. Part of
 * {@link ShowcaseRunFilm}.
 */
final class ShowcaseRunFilmDonkey {

	/** The line of its shaft along the dock, and its west end, which the shaft leaves by. It is three long, two wide and one high. */
	private static final int LINE = ShowcaseRunFilmRails.RAIL - 4;
	private static final int COUPLING = ShowcaseRunFilmTrain.COUPLING_X;
	private static final int COG = COUPLING + 1;
	private static final int PACK = COG + 1;
	private static final int LENGTH = 3;
	private static final BlockPos STARTER = new BlockPos(PACK + LENGTH, 1, LINE);
	private static final BlockPos CLUTCH = new BlockPos(COUPLING, 1, LINE + 1);

	private static BlockPos pack;

	private ShowcaseRunFilmDonkey() {
	}

	/** Set down once its design has been taken. */
	static void build(ServerLevel level, BlockPos at) {
		if (!ShowcaseRunFilmTrain.present() || ShowcaseRunFilmPacks.triple == null)
			return;
		for (int x = COUPLING; x <= STARTER.getX(); x++)
			set(level, at, x, 0, LINE - 1, axisX(Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState()));
		// Lamps at both ends of its bed, or it is a dark shape against the train
		for (int x : new int[] {COUPLING, STARTER.getX()})
			set(level, at, x, 1, LINE - 1, Blocks.LANTERN.defaultBlockState());
		pack = ShowcaseRunFilmPacks.placeByShaft(level, at.offset(PACK, 1, LINE), ShowcaseRunFilmPacks.triple, PackSize.THIRD);
		ShowcaseRunFilmPacks.handStart(level, at.offset(STARTER), Direction.WEST);
		set(level, at, COG, 1, LINE, axisX(AllBlocks.COGWHEEL.getDefaultState()));
		set(level, at, COUPLING, 1, LINE, axisState(AllBlocks.GEARBOX.get(), Axis.Y));
		ShowcaseRunWorks.tank(level, at, COUPLING, 2, LINE, 2);
		ShowcaseRunWorks.stockTank(level, at.offset(COUPLING, 2, LINE), new FluidStack(CEFluids.PLANT_OIL.get()
			.getSource(), 14000));
		ShowcaseRunWorks.pump(level, at, COG, 2, LINE, Direction.EAST);
		ShowcaseRunWorks.pipes(level, at, new int[][] {{PACK, 2, LINE}});
		// Held out until the lever is thrown, so the donkey can be started by hand with nothing on it
		set(level, at, CLUTCH.getX(), CLUTCH.getY(), CLUTCH.getZ(), axisState(AllBlocks.CLUTCH.get(), Axis.Z));
		level.setBlock(at.offset(CLUTCH)
			.above(), Blocks.LEVER.defaultBlockState()
				.setValue(LeverBlock.FACE, AttachFace.FLOOR)
				.setValue(LeverBlock.FACING, Direction.SOUTH)
				.setValue(LeverBlock.POWERED, true), Block.UPDATE_ALL);
		// The length a man takes out again when the locomotive runs
		set(level, at, COUPLING, 1, LINE + 2, axisState(AllBlocks.SHAFT.get(), Axis.Z));
	}

	static void prime(ServerLevel level) {
		if (pack != null)
			ShowcaseRunFilmPacks.prime(level, pack, ShowcaseRunFilmPacks.plantOil());
	}

	static void crank(ServerLevel level, BlockPos at) {
		if (pack != null)
			ShowcaseRunFilmPacks.crank(level, at.offset(STARTER));
	}

	/** Lets the clutch in, so the donkey turns the locomotive, or out again. */
	static void engage(ServerLevel level, BlockPos at, boolean on) {
		if (pack != null)
			ShowcaseRunFilmWater.lever(level, at.offset(CLUTCH)
				.above(), !on);
	}

	/** Takes out the shaft between the clutch and the locomotive. */
	static void uncouple(ServerLevel level, BlockPos at) {
		level.removeBlock(at.offset(COUPLING, 1, LINE + 2), false);
	}

	static void report(ServerLevel level) {
		if (pack != null && level.getBlockEntity(pack) instanceof PackedEngineBlockEntity engine)
			CreateEngines.LOGGER.info("Film donkey: {}", ShowcaseRunFilmPacks.report(engine));
	}
}
