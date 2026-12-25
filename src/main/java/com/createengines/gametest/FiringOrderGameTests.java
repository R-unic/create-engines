package com.createengines.gametest;

import static com.createengines.gametest.EngineRigs.buildSingleCylinder;
import static com.createengines.gametest.EngineRigs.summary;
import static com.createengines.gametest.TestEngine.PRIMARY;
import static com.createengines.gametest.TestEngine.STARTER_POWER;

import java.util.Arrays;
import java.util.List;

import com.createengines.CreateEngines;
import com.createengines.api.EngineApi;
import com.createengines.api.FiringStep;
import com.createengines.compat.kubejs.CreateEnginesBinding;
import com.createengines.content.tool.TimingToolItem;
import com.createengines.engine.EngineState;
import com.createengines.engine.EngineSummary;
import com.createengines.engine.topology.FiringPlanner;
import com.createengines.registry.CEDisplaySources;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.api.behaviour.display.DisplaySource;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkBlock;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkBlockEntity;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkContext;
import com.simibubi.create.content.redstone.displayLink.source.SingleLineDisplaySource;
import com.simibubi.create.content.redstone.displayLink.target.DisplayTargetStats;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The firing order a computer, a script and a Display Link read, against the engine it describes. */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class FiringOrderGameTests {

	@GameTest(template = "empty", timeoutTicks = 1200)
	public static void theFiringOrderNamesEachCylinderWhereItSits(GameTestHelper helper) {
		buildSingleCylinder(helper, true);
		TestEngine.addCoupledLine(helper.getLevel(), helper.absolutePos(BlockPos.ZERO));
		// On top of a plain stretch of the first crank; its west end carries the gearing to the second
		BlockPos link = new BlockPos(3, 3, 2);
		helper.setBlock(link, AllBlocks.DISPLAY_LINK.getDefaultState()
			.setValue(DisplayLinkBlock.FACING, Direction.UP));

		helper.runAtTickTime(2, () -> TimingToolItem.apply(helper.getLevel(), helper.absolutePos(PRIMARY),
			FiringPlanner.Style.SMOOTH));
		helper.runAtTickTime(300, () -> helper.setBlock(STARTER_POWER, Blocks.AIR));
		helper.runAtTickTime(800, () -> {
			EngineSummary summary = summary(helper);
			helper.assertTrue(summary.state() == EngineState.RUNNING, "The engine should run: " + summary);
			// Asked at a cylinder of the second line: any block of the engine answers for all of it
			List<FiringStep> steps = EngineApi.firingOrder(helper.getLevel(), helper.absolutePos(TestEngine.CYLINDER_2));
			helper.assertTrue(steps.size() == 2, "Both cylinders fire: " + steps);
			float[] angles = summary.firingAngles();
			for (int i = 0; i < steps.size(); i++)
				helper.assertTrue(Math.abs(steps.get(i)
					.angle() - angles[i]) < 0.2f, "Angles are the engine's: " + steps + " " + Arrays.toString(angles));
			for (FiringStep step : steps) {
				helper.assertTrue(step.fired() && !step.rotor() && step.bank()
					.equals("up") && step.crankThrow() == 1, "An upright cylinder on the first throw, firing: " + step);
				// Cylinders are numbered along one crank and then the next
				helper.assertTrue(step.line() == step.cylinder(), "Cylinder 1 is on line 1 and 2 on line 2: " + step);
			}
			helper.assertTrue(steps.equals(CreateEnginesBinding.firingOrder(helper.getLevel(), helper.absolutePos(PRIMARY))),
				"A script is told the same");

			SingleLineDisplaySource source = CEDisplaySources.ENGINE_FIRING_ORDER.get();
			helper.assertTrue(DisplaySource.getAll(helper.getLevel(), helper.absolutePos(PRIMARY))
				.contains(source), "A crankshaft offers the firing order");
			DisplayLinkBlockEntity linked = helper.getBlockEntity(link);
			String shown = source.provideText(new DisplayLinkContext(helper.getLevel(), linked), new DisplayTargetStats(1, 16, null))
				.get(0)
				.getString();
			String wanted = steps.get(0)
				.cylinder() + "-" + steps.get(1)
					.cylinder();
			helper.assertTrue(shown.equals(wanted), "A display shows the order " + wanted + ", not " + shown);

			helper.assertTrue(EngineApi.firingOrder(helper.getLevel(), helper.absolutePos(new BlockPos(0, 5, 0)))
				.isEmpty(), "Nothing there, no order");
			helper.succeed();
		});
	}

	@GameTest(template = "empty", timeoutTicks = 300)
	public static void eachRotorFiresTwiceACycleInTheFiringOrder(GameTestHelper helper) {
		TestEngine.buildRotary(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		TestEngine.addSecondRotor(helper.getLevel(), helper.absolutePos(BlockPos.ZERO));
		helper.setBlock(STARTER_POWER, Blocks.AIR);
		helper.runAtTickTime(100, () -> {
			EngineSummary summary = summary(helper);
			List<FiringStep> steps = EngineApi.firingOrder(helper.getLevel(), helper.absolutePos(PRIMARY));
			float[] angles = summary.firingAngles();
			helper.assertTrue(steps.size() == 4 && angles.length == 4, "Two rotors, twice each: " + steps);
			for (int i = 0; i < steps.size(); i++) {
				FiringStep step = steps.get(i);
				helper.assertTrue(step.rotor() && step.bank()
					.equals("rotor") && step.crankThrow() == step.cylinder(), "Rotor 1 on the first throw, 2 on the next: " + step);
				helper.assertTrue(Math.abs(step.angle() - angles[i]) < 0.2f,
					"Angles are the engine's: " + steps + " " + Arrays.toString(angles));
				helper.assertTrue(!step.fired(), "A standing engine fires nothing: " + step);
			}
			helper.succeed();
		});
	}
}
