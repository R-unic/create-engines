package com.createengines.gametest;

import java.util.ArrayList;
import java.util.List;

import com.createengines.CreateEngines;
import com.createengines.content.governor.GovernorBlockEntity;
import com.createengines.content.pack.PackSize;
import com.createengines.content.pack.PackedDesign;
import com.createengines.content.pack.PackedEngineBlockEntity;
import com.createengines.content.pack.controller.ControlTarget;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEControlBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** A packed engine's governors are seen to work: the pack tells its client what they read, since nothing ticks the miniature's own. */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class PackGovernorGameTests {

	@GameTest(template = "empty", timeoutTicks = 600)
	public static void aPacksMiniatureGovernorsTurnWithItsEngine(GameTestHelper helper) {
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		helper.setBlock(TestEngine.MOTOR, net.minecraft.world.level.block.Blocks.AIR);
		helper.setBlock(new BlockPos(3, 3, 2), CEControlBlocks.VARIABLE_GOVERNOR.getDefaultState());
		helper.setBlock(new BlockPos(3, 2, 1), CEBlocks.GOVERNOR.getDefaultState());
		PackedDesign design = PackTurboGameTests.captured(helper);
		PackedEngineBlockEntity pack = PackUnpackGameTests.runningPack(helper, design, PackSize.THIRD);
		helper.succeedWhen(() -> {
			helper.assertTrue(pack.turning() != 0, "The pack runs");
			// The client's half: a second pack block entity that is only ever sent what this one sends
			HolderLookup.Provider registries = helper.getLevel()
				.registryAccess();
			PackedEngineBlockEntity client = new PackedEngineBlockEntity(pack.getType(), pack.getBlockPos(), pack.getBlockState());
			client.setLevel(helper.getLevel());
			client.handleUpdateTag(pack.getUpdateTag(registries), registries);
			helper.assertTrue(client.view() != null, "The client is sent the look");
			List<GovernorBlockEntity> drawn = new ArrayList<>();
			for (BlockEntity entity : client.view()
				.level()
				.getBlockEntities())
				if (entity instanceof GovernorBlockEntity governor)
					drawn.add(governor);
			helper.assertTrue(drawn.size() == 2, "Both governors are drawn: " + drawn.size());
			for (GovernorBlockEntity governor : drawn) {
				helper.assertTrue(governor.readSpeed() > 1 && governor.readHeld() > 1,
					"It is told its speed and the speed held: " + governor.readSpeed() + ", " + governor.readHeld());
				for (int i = 0; i < 20; i++)
					governor.animate(true);
				helper.assertTrue(governor.motion()
					.speed() > 1, "and turns by it");
			}
		});
	}

	/** The lever in the miniature follows a Pack Controller at once, not at the pack's next look at its readings. */
	@GameTest(template = "empty", timeoutTicks = 200)
	public static void aPacksMiniatureLeverIsToldEachSignalAtOnce(GameTestHelper helper) {
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		helper.setBlock(TestEngine.MOTOR, net.minecraft.world.level.block.Blocks.AIR);
		helper.setBlock(new BlockPos(3, 3, 2), CEControlBlocks.VARIABLE_GOVERNOR.getDefaultState());
		PackedDesign design = PackTurboGameTests.captured(helper);
		PackedEngineBlockEntity pack = PackUnpackGameTests.runningPack(helper, design, PackSize.THIRD);
		BlockPos controller = PackSignalGameTests.controller(helper, pack, ControlTarget.GOVERNOR)
			.getBlockPos();
		int[] shown = {0};
		EveryTick.run(helper, () -> {
			if (!SentBlocks.marked(helper.getLevel(), pack.getBlockPos()))
				return;
			var sent = pack.getUpdateTag(helper.getLevel()
				.registryAccess())
				.getList("Governors", Tag.TAG_COMPOUND);
			if (!sent.isEmpty())
				shown[0] = sent.getCompound(0)
					.getInt("Command");
		});
		for (int i = 0; i < 4; i++) {
			boolean on = i % 2 == 0;
			long at = 20 + i * 3;
			helper.runAtTickTime(at, () -> PackSignalGameTests.lever(helper, controller, on));
			helper.runAtTickTime(at + 2, () -> helper.assertTrue(shown[0] == (on ? 15 : 0),
				"Two ticks after the lever went " + (on ? "on" : "off") + " the client has signal " + shown[0]));
		}
		helper.runAtTickTime(40, helper::succeed);
	}
}
