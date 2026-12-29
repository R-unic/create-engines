package com.createengines.client;

import static com.createengines.client.ShowcaseRun.axisX;
import static com.createengines.client.ShowcaseRun.set;
import static com.createengines.client.ShowcaseRunWorks.axisState;

import com.createengines.CreateEngines;
import com.createengines.content.airflow.PortOpeningBlock;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CECasingBlocks;
import com.createengines.registry.CEFluids;
import com.simibubi.create.AllBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * The sleeper mill at the end of the siding: one big crude two-stroke that burns plant oil and is oiled by it too, by one pipe, and turns a
 * saw that squares logs for the railway. No camshaft, no wiring: the plainest engine of the film, and it fires every turn. The roof is
 * {@link ShowcaseRunFilmHall}'s. Part of {@link ShowcaseRunFilm}.
 */
final class ShowcaseRunFilmSawmill {

	private static final int RPM = 64;
	/** The crank's line and height, and its throw. */
	private static final int LINE = 6;
	private static final int CRANK = 2;
	private static final int THROW = 30;
	private static final int BARREL = CRANK + 1;
	private static final int HEAD = CRANK + 2;
	/** Where the exhaust opens, over the ridge. */
	private static final int STACK = HEAD + 7;
	private static final BlockPos STARTER = new BlockPos(THROW - 1, CRANK, LINE - 1);
	private static final ShowcaseRunFilmSawLine SAW = new ShowcaseRunFilmSawLine(new BlockPos(THROW - 2, CRANK, LINE + 2), 4);

	private ShowcaseRunFilmSawmill() {
	}

	static void build(ServerLevel level, ServerPlayer player, BlockPos at) {
		bed(level, at);
		SAW.build(level, at, Items.DARK_OAK_LOG);
		engine(level, player, at);
		fuel(level, at);
		timber(level, at);
	}

	/** Stone under the engine, and red pillars under its two bearings. */
	private static void bed(ServerLevel level, BlockPos at) {
		for (int x = THROW - 2; x <= THROW + 3; x++)
			set(level, at, x, 0, LINE, Blocks.DEEPSLATE_BRICKS.defaultBlockState());
		for (int x : new int[] {THROW - 1, THROW + 1, THROW + 3})
			set(level, at, x, 1, LINE, ShowcaseRunFilmHero.red(CECasingBlocks.ENGINE_RIVETED_CASING.get()));
	}

	private static void engine(ServerLevel level, ServerPlayer player, BlockPos at) {
		set(level, at, THROW - 1, CRANK, LINE, axisX(CEBlocks.CRANKSHAFT.getDefaultState()));
		set(level, at, THROW, CRANK, LINE, axisX(CEBlocks.CRANK_THROW.getDefaultState()));
		set(level, at, THROW + 1, CRANK, LINE, axisX(CEBlocks.CRANKSHAFT.getDefaultState()));
		set(level, at, THROW + 2, CRANK, LINE, axisX(AllBlocks.FLYWHEEL.getDefaultState()));
		set(level, at, THROW + 3, CRANK, LINE, axisX(AllBlocks.ANDESITE_ENCASED_SHAFT.getDefaultState()));
		ShowcaseRunFilmPacks.crankcaseBank(level, player, at.offset(THROW, CRANK, LINE), 1);
		ShowcaseRunFilmHero.paintBarrel(level, at.offset(THROW, BARREL, LINE));
		ShowcaseRunFilmHero.governor(level, at.offset(THROW + 1, BARREL, LINE), RPM);
		set(level, at, THROW, HEAD, LINE - 1, CEBlocks.AIR_INTAKE.getDefaultState()
			.setValue(PortOpeningBlock.FACING, Direction.NORTH));
		set(level, at, THROW, STACK, LINE + 1, CEBlocks.EXHAUST_OUTLET.getDefaultState()
			.setValue(PortOpeningBlock.FACING, Direction.UP));
		set(level, at, THROW, STACK - 1, LINE + 1, axisState(CEBlocks.MUFFLER.get(), Axis.Y));
		for (int pass = 0; pass < 2; pass++)
			for (int y = HEAD; y < STACK - 1; y++)
				ShowcaseRunBuild.pipe(level, at.offset(THROW, y, LINE + 1), CEBlocks.EXHAUST_MANIFOLD.get());
		ShowcaseRunFilmPacks.handStart(level, at.offset(STARTER), Direction.SOUTH);
		for (int y = 0; y < CRANK; y++)
			set(level, at, STARTER.getX(), y, STARTER.getZ(), AllBlocks.METAL_GIRDER.getDefaultState());
	}

	/** A cogwheel on the crank's near end turns the pump over it, and a gearbox past that the saw. */
	private static void fuel(ServerLevel level, BlockPos at) {
		int cog = THROW - 2;
		set(level, at, cog, CRANK, LINE, axisX(AllBlocks.COGWHEEL.getDefaultState()));
		set(level, at, cog - 1, CRANK, LINE, axisState(AllBlocks.GEARBOX.get(), Axis.Y));
		for (int x = cog - 2; x < cog; x++)
			for (int z = LINE - 1; z <= LINE; z++) {
				ShowcaseRunWorks.tank(level, at, x, BARREL, z, 2);
				for (int y = 0; y < BARREL; y++)
					if (x != cog - 1 || z != LINE)
						set(level, at, x, y, z, AllBlocks.METAL_GIRDER.getDefaultState());
			}
		set(level, at, cog - 1, 0, LINE, Blocks.DEEPSLATE_BRICKS.defaultBlockState());
		set(level, at, cog - 1, 1, LINE, AllBlocks.INDUSTRIAL_IRON_BLOCK.getDefaultState());
		ShowcaseRunWorks.stockTank(level, at.offset(cog - 2, BARREL, LINE - 1), new FluidStack(CEFluids.PLANT_OIL.get()
			.getSource(), 50000));
		ShowcaseRunWorks.pump(level, at, cog, BARREL, LINE, Direction.EAST);
		ShowcaseRunWorks.pipes(level, at, new int[][] {{cog + 1, BARREL, LINE}, {cog + 1, HEAD, LINE}});
		// Once from a Jerry Can: the pump turns only when the engine does
		if (level.getBlockEntity(at.offset(THROW, HEAD, LINE)) instanceof CylinderHeadBlockEntity head)
			for (int push = 0; push < 2; push++)
				head.fluidCapability()
					.fill(new FluidStack(CEFluids.PLANT_OIL.get()
						.getSource(), 250), IFluidHandler.FluidAction.EXECUTE);
	}

	/** Logs waiting on one side, squared ones on the other. */
	private static void timber(ServerLevel level, BlockPos at) {
		for (int x = 23; x <= 26; x++) {
			for (int z = 9; z <= 10; z++)
				set(level, at, x, 0, z + 1, axisX(Blocks.DARK_OAK_LOG.defaultBlockState()));
			if (x > 23)
				set(level, at, x, 1, 11, axisX(Blocks.DARK_OAK_LOG.defaultBlockState()));
		}
		for (int x = 28; x <= 31; x++)
			for (int y = 0; y <= 1; y++)
				for (int z = 10; z <= 11 - y; z++)
					set(level, at, x, y, z, axisX(Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState()));
	}

	static void crank(ServerLevel level, BlockPos at) {
		ShowcaseRunFilmPacks.crank(level, at.offset(STARTER));
	}

	static void report(ServerLevel level, BlockPos at) {
		BlockPos crank = at.offset(THROW - 1, CRANK, LINE);
		CreateEngines.LOGGER.info("Film sawmill: {}, {}", level.getBlockEntity(crank) instanceof CrankshaftBlockEntity engine ? ShowcaseRunFilmTrainEngine
			.report(level, engine, at.offset(THROW, BARREL, LINE)) : "MISSING", SAW.report(level, at));
	}
}
