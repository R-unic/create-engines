package com.createengines.gametest;

import com.createengines.CreateEngines;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.content.pack.PackSize;
import com.createengines.content.pack.PackedEngineBlockEntity;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** A pack's shaft turns at what its engine says: nothing Create makes of the blocks inside can stop or drive the crank. */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class PackShaftGameTests {

	@GameTest(template = "empty", timeoutTicks = 600)
	public static void nothingInsideAPackCanStopOrDriveItsCrank(GameTestHelper helper) {
		// The test engine with a shaft out of each end, so that one lies against the crank that runs it
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		helper.setBlock(TestEngine.PRIMARY.west(), TestEngine.axisX(AllBlocks.SHAFT.getDefaultState()));
		helper.setBlock(TestEngine.MOTOR, Blocks.AIR);
		PackedEngineBlockEntity pack = PackUnpackGameTests.runningPack(helper, PackTurboGameTests.captured(helper), PackSize.THIRD);
		helper.runAfterDelay(200, () -> {
			CrankshaftBlockEntity crank = pack.engine()
				.crank();
			float sent = crank.getGeneratedSpeed();
			helper.assertTrue(sent != 0, "The pack's engine should be running");
			helper.assertTrue(!crank.hasNetwork() && !crank.hasSource(), "The crank inside should be on no network of Create's");

			// A part inside turning faster than the crank, on no network: Create would have it take the crank over
			KineticBlockEntity shaft = (KineticBlockEntity) pack.engine()
				.level()
				.getBlockEntity(crank.getBlockPos()
					.west());
			helper.assertTrue(shaft != null, "The design should have a shaft against its crank");
			shaft.removeSource();
			shaft.setNetwork(null);
			shaft.setSpeed(sent * 2);
			// The engine sends a new speed, a little faster, as it does all the time it runs
			float next = sent * 1.1f;
			crank.publishSpeed(next);

			helper.assertTrue(!crank.hasSource(), "Nothing inside should drive the crank, but " + crank.source + " does");
			helper.assertTrue(crank.getTheoreticalSpeed() == next,
				"The crank should turn at what its engine sends, " + next + ", not " + crank.getTheoreticalSpeed());
			helper.succeed();
		});
	}
}
