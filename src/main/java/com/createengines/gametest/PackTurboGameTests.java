package com.createengines.gametest;

import java.util.ArrayList;
import java.util.List;

import com.createengines.CreateEngines;
import com.createengines.content.airflow.PortOpeningBlock;
import com.createengines.content.pack.PackSize;
import com.createengines.content.pack.PackedDesign;
import com.createengines.content.pack.PackedEngineBlockEntity;
import com.createengines.content.turbo.TurbochargerBlock;
import com.createengines.content.turbo.TurbochargerBlockEntity;
import com.createengines.registry.CEBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** A packed engine's turbo is seen to spin: the pack tells its client how fast, since nothing ticks the miniature's own. */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class PackTurboGameTests {

	/** The test engine with a turbo on its exhaust, as a design. */
	private static PackedDesign design(GameTestHelper helper) {
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		helper.setBlock(TestEngine.MOTOR, Blocks.AIR);
		helper.setBlock(TestEngine.EXHAUST, CEBlocks.TURBOCHARGER.getDefaultState()
			.setValue(TurbochargerBlock.FACING, Direction.WEST));
		helper.setBlock(TestEngine.EXHAUST.south(), CEBlocks.EXHAUST_OUTLET.getDefaultState()
			.setValue(PortOpeningBlock.FACING, Direction.SOUTH));
		List<BlockPos> blocks = new ArrayList<>();
		for (int x = 0; x <= 7; x++)
			for (int y = 1; y <= 6; y++)
				for (int z = 1; z <= 5; z++)
					if (!helper.getBlockState(new BlockPos(x, y, z))
						.isAir())
						blocks.add(helper.absolutePos(new BlockPos(x, y, z)));
		return PackedDesign.capture(helper.getLevel(), blocks);
	}

	@GameTest(template = "empty", timeoutTicks = 400)
	public static void aPackTellsItsClientHowFastItsTurboSpins(GameTestHelper helper) {
		PackedEngineBlockEntity pack = PackUnpackGameTests.standingPack(helper, design(helper), PackSize.HALF);
		helper.succeedWhen(() -> {
			helper.assertTrue(pack.spool() > 0.02f, "The wheel spools up: " + pack.spool());
			float sent = pack.getUpdateTag(helper.getLevel()
				.registryAccess())
				.getFloat("Spool");
			helper.assertTrue(sent == pack.spool(), "and the client is told: " + sent);
		});
	}

	@GameTest(template = "empty")
	public static void aWheelTurnsAsItIsToldAndRunsDown(GameTestHelper helper) {
		BlockPos at = new BlockPos(3, 2, 3);
		helper.setBlock(at, CEBlocks.TURBOCHARGER.getDefaultState());
		TurbochargerBlockEntity turbo = (TurbochargerBlockEntity) helper.getBlockEntity(at);
		helper.assertTrue(turbo.wheelAngle(0) == 0, "Still at first");
		turbo.turnWheel(1);
		float first = turbo.wheelAngle(0);
		helper.assertTrue(first > 0, "Told to spin, it turns: " + first);
		for (int i = 0; i < 200; i++)
			turbo.turnWheel(0);
		float rest = turbo.wheelAngle(0);
		turbo.turnWheel(0);
		helper.assertTrue(Math.abs(turbo.wheelAngle(0) - rest) < 0.01f, "and it runs down");
		helper.succeed();
	}
}
