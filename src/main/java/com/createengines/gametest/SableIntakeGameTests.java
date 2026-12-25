package com.createengines.gametest;

import com.createengines.CreateEngines;
import com.createengines.compat.sable.SableCompat;
import com.createengines.content.airflow.PortOpeningBlock;
import com.createengines.registry.CEBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * An air intake on the outside of a moving structure (Sable) reads the sea the structure is in round its filter, and the world
 * is only ever put in the world's cells, never the plot's. The intake is checked where the scanner checks it
 * ({@link PortOpeningBlock#isFlooded} and {@link PortOpeningBlock#isOpen}), not through a whole engine, so a wrong answer is
 * the opening's and not the engine's. Like {@link SableGameTests}, these pass at once without Sable.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class SableIntakeGameTests {

	private static final BlockState WATER = Blocks.WATER.defaultBlockState();
	private static final BlockState AIR = Blocks.AIR.defaultBlockState();

	/** One intake, end up, alone in a structure at {@code worldY}. */
	private static SableTestSupport.Held intakeOnAStructure(GameTestHelper helper, double worldY) {
		BlockPos origin = helper.absolutePos(new BlockPos(1, 1, 1));
		helper.getLevel()
			.setBlock(origin, CEBlocks.AIR_INTAKE.getDefaultState()
				.setValue(PortOpeningBlock.FACING, Direction.UP), 3);
		return SableTestSupport.assemble(helper.getLevel(), origin, origin, worldY);
	}

	/** Water in the world cell over the intake, set or cleared; the cell is read each time, as the structure may move. */
	private static void setWaterOver(GameTestHelper helper, BlockPos intake, boolean water) {
		var level = helper.getLevel();
		BlockPos cell = SableCompat.worldBlockPos(level, intake.above());
		level.setBlock(cell, water ? WATER : AIR, 3);
	}

	/** Above the water, in it, and out of it again: the opening reads each, with the plot holding no water at all. */
	@GameTest(template = "empty", timeoutTicks = 200)
	public static void anIntakeOutsideAStructureReadsTheSeaOverIt(GameTestHelper helper) {
		if (!SableCompat.installed()) {
			helper.succeed();
			return;
		}
		var level = helper.getLevel();
		SableTestSupport.Held held = intakeOnAStructure(helper, 100);
		BlockPos intake = held.inPlot();
		BlockState state = level.getBlockState(intake);
		if (!(state.getBlock() instanceof PortOpeningBlock)) {
			helper.fail("the intake did not move into the structure: " + SableTestSupport.contents(level, held));
			return;
		}
		if (PortOpeningBlock.isFlooded(level, intake, state))
			helper.fail("an intake in dry air reads as flooded");
		if (!PortOpeningBlock.isOpen(level, intake, state))
			helper.fail("an intake in dry air with free sides reads as shut");

		setWaterOver(helper, intake, true);
		boolean floodedInWater = PortOpeningBlock.isFlooded(level, intake, state);
		setWaterOver(helper, intake, false);
		boolean floodedAfter = PortOpeningBlock.isFlooded(level, intake, state);

		if (!floodedInWater)
			helper.fail("the sea is in the world cell over the intake and the intake on the structure is not flooded");
		if (floodedAfter)
			helper.fail("the water is gone and the intake still reads as flooded");
		helper.succeed();
	}

	/** Water beside an intake leaves it breathing through the dry sides; water on all four floods it. */
	@GameTest(template = "empty", timeoutTicks = 200)
	public static void seaOnEverySideOfAnIntakeFloodsItButNotSeaOnThree(GameTestHelper helper) {
		if (!SableCompat.installed()) {
			helper.succeed();
			return;
		}
		var level = helper.getLevel();
		SableTestSupport.Held held = intakeOnAStructure(helper, 100);
		BlockPos intake = held.inPlot();
		BlockState state = level.getBlockState(intake);
		BlockPos cell = SableCompat.worldBlockPos(level, intake);
		for (Direction side : new Direction[] {Direction.NORTH, Direction.SOUTH, Direction.WEST})
			level.setBlock(cell.relative(side), WATER, 3);
		boolean onThree = PortOpeningBlock.isFlooded(level, intake, state);
		level.setBlock(cell.east(), WATER, 3);
		boolean onFour = PortOpeningBlock.isFlooded(level, intake, state);
		for (Direction side : Direction.Plane.HORIZONTAL)
			level.setBlock(cell.relative(side), AIR, 3);
		if (onThree)
			helper.fail("water on three sides of an intake, with the fourth in air, flooded it");
		if (!onFour)
			helper.fail("water on all four sides of an intake did not flood it");
		helper.succeed();
	}

	/**
	 * An intake inside a hull kept dry (a space registered with Sable, as Atmospherics registers one) is not flooded by the sea
	 * in the world cell over it, as that cell is the hull's air.
	 */
	@GameTest(template = "empty", timeoutTicks = 200)
	public static void anIntakeLookingIntoADryHullIsNotFloodedBySeaInTheWorld(GameTestHelper helper) {
		if (!SableCompat.installed()) {
			helper.succeed();
			return;
		}
		var level = helper.getLevel();
		SableTestSupport.Held held = intakeOnAStructure(helper, 100);
		BlockPos intake = held.inPlot();
		BlockState state = level.getBlockState(intake);
		Runnable release = SableTestSupport.keepDry(level, intake, intake.above(2));
		try {
			setWaterOver(helper, intake, true);
			boolean flooded = PortOpeningBlock.isFlooded(level, intake, state);
			setWaterOver(helper, intake, false);
			if (flooded)
				helper.fail("an intake under a dry hull reads as flooded by the sea outside it");
		} finally {
			release.run();
		}
		helper.succeed();
	}
}
