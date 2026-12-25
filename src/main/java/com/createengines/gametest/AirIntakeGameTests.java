package com.createengines.gametest;

import static com.createengines.gametest.EngineRigs.*;

import com.createengines.CreateEngines;
import com.createengines.engine.EngineSummary;
import com.createengines.engine.topology.CylinderFault;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What shuts an Air Intake: all four sides of its filter covered. Its end is closed, so a block there is nothing to it. */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class AirIntakeGameTests {

	/** The test engine's intake faces north, so its filter's sides look up, down, east and west. */
	@GameTest(template = "empty", timeoutTicks = 1500)
	public static void anIntakeIsShutOnlyWithAllFourSidesCovered(GameTestHelper helper) {
		buildSingleCylinder(helper, true);
		BlockPos intake = TestEngine.AIR_INTAKE;
		for (Direction side : new Direction[] {Direction.NORTH, Direction.UP, Direction.DOWN, Direction.WEST})
			helper.setBlock(intake.relative(side), Blocks.STONE);
		helper.runAtTickTime(300, () -> {
			EngineSummary summary = summary(helper);
			helper.assertFalse(CylinderFault.intakeShut(cylinder(helper).faults()),
				"A covered end and three covered sides leave a side to breathe through: " + cylinder(helper));
			helper.assertTrue(summary.firing() == 1, "Engine should fire on one open side: " + summary);
			helper.setBlock(intake.east(), Blocks.STONE);
		});
		helper.runAtTickTime(360, () -> {
			int faults = cylinder(helper).faults();
			helper.assertTrue(CylinderFault.INTAKE_BLOCKED.in(faults), "Four covered sides shut the intake");
			helper.assertFalse(CylinderFault.INTAKE_FLOODED.in(faults), "A covered intake is not a flooded one");
			helper.setBlock(intake.east(), Blocks.AIR);
		});
		helper.succeedWhen(() -> {
			helper.assertTrue(helper.getTick() > 380, "Side not uncovered yet");
			helper.assertFalse(CylinderFault.intakeShut(cylinder(helper).faults()),
				"One uncovered side opens the intake again: " + cylinder(helper));
			helper.assertTrue(summary(helper).firing() == 1, "Engine should fire again: " + summary(helper));
		});
	}
}
