package com.createengines.gametest;

import static com.createengines.gametest.EngineRigs.*;

import com.createengines.CreateEngines;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.engine.SnowMelt;
import com.createengines.engine.sim.Tuning;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** A warm engine melts the snow layers round it, and nothing else. */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class SnowMeltGameTests {

	private static final BlockPos AT = new BlockPos(3, 3, 3);
	private static final BlockPos LAYERS = new BlockPos(2, 2, 3);
	private static final BlockPos SNOW_BLOCK = new BlockPos(4, 2, 3);

	private static void lay(GameTestHelper helper) {
		helper.setBlock(LAYERS.below(), Blocks.STONE);
		helper.setBlock(LAYERS, Blocks.SNOW.defaultBlockState()
			.setValue(SnowLayerBlock.LAYERS, 3));
		helper.setBlock(SNOW_BLOCK, Blocks.SNOW_BLOCK);
	}

	/** Far more looks than it takes for every column to be tried over and over. */
	private static void look(GameTestHelper helper, double temperature) {
		SnowMelt.around(helper.getLevel(), helper.absolutePos(AT), temperature, 1000);
	}

	@GameTest(template = "empty")
	public static void onlyAWarmEngineMeltsAndOnlySnowLayers(GameTestHelper helper) {
		lay(helper);
		look(helper, SnowMelt.FROM - 0.01);
		helper.assertBlockProperty(LAYERS, SnowLayerBlock.LAYERS, 3);
		look(helper, SnowMelt.FROM);
		helper.assertBlockPresent(Blocks.AIR, LAYERS);
		helper.assertBlockPresent(Blocks.SNOW_BLOCK, SNOW_BLOCK);
		helper.succeed();
	}

	/** Set and put back within one task, so no other test ever runs with the setting changed. */
	@GameTest(template = "empty")
	public static void snowStaysWithMeltingOffOrNoTemperature(GameTestHelper helper) {
		lay(helper);
		GameTestConfig.meltSnow(false);
		try {
			look(helper, 1);
		} finally {
			GameTestConfig.meltSnow(true);
		}
		helper.assertBlockProperty(LAYERS, SnowLayerBlock.LAYERS, 3);
		boolean temperature = Tuning.engineTemperature;
		Tuning.engineTemperature = false;
		try {
			look(helper, 1);
		} finally {
			Tuning.engineTemperature = temperature;
		}
		helper.assertBlockProperty(LAYERS, SnowLayerBlock.LAYERS, 3);
		helper.succeed();
	}

	/** The engine's own tick does it: a hot block clears snow lying beside it. */
	@GameTest(template = "empty", timeoutTicks = 900)
	public static void aHotEngineClearsTheSnowBesideIt(GameTestHelper helper) {
		buildSingleCylinder(helper, false);
		BlockPos base = TestEngine.PRIMARY;
		BlockPos[] drifts = {base.north(), base.north(2), base.south(), base.south(2), base.north()
			.east(), base.north()
				.west(), base.south()
					.east(), base.south()
						.west()};
		for (BlockPos drift : drifts) {
			// Only where the engine has nothing of its own
			if (!helper.getBlockState(drift)
				.isAir())
				continue;
			helper.setBlock(drift.below(), Blocks.STONE);
			helper.setBlock(drift, Blocks.SNOW);
		}
		EveryTick.run(helper, () -> {
			var controller = helper.<CrankshaftBlockEntity>getBlockEntity(base)
				.controller();
			if (controller != null)
				controller.setTemperatureForTests(1);
		});
		int[] laid = {0};
		helper.runAtTickTime(1, () -> laid[0] = count(helper, drifts));
		helper.succeedWhen(() -> {
			helper.assertTrue(laid[0] > 0, "Snow was laid beside the engine");
			helper.assertTrue(count(helper, drifts) < laid[0], "Some of the snow beside a hot engine has melted: " + count(helper, drifts) + " of " + laid[0]);
		});
	}

	private static int count(GameTestHelper helper, BlockPos[] drifts) {
		int count = 0;
		for (BlockPos drift : drifts)
			if (helper.getBlockState(drift)
				.is(Blocks.SNOW))
				count++;
		return count;
	}
}
