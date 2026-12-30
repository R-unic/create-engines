package com.createengines.gametest;

import java.util.ArrayList;
import java.util.List;

import com.createengines.CreateEngines;
import com.createengines.content.airflow.ThrottleBlockEntity;
import com.createengines.content.pack.PackSize;
import com.createengines.content.pack.PackedDesign;
import com.createengines.content.pack.PackedEngine;
import com.createengines.content.pack.PackedEngineBlockEntity;
import com.createengines.content.pack.controller.ControlTarget;
import com.createengines.content.pack.controller.PackControllerBlock;
import com.createengines.content.pack.controller.PackControllerBlockEntity;
import com.createengines.engine.Signals;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEPackBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Redstone reaches a packed engine's design through Pack Controllers, by the kind of part, wherever each part is. */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class PackSignalGameTests {

	/** North of the crank's throw: carried by the engine, so it packs. */
	private static final BlockPos THROTTLE = new BlockPos(2, 2, 1);

	/**
	 * The test engine with a throttle, and blocks carried to the north and east of it, so the throttle is on no face of the
	 * design's box.
	 */
	private static PackedDesign design(GameTestHelper helper) {
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		helper.setBlock(TestEngine.MOTOR, Blocks.AIR);
		helper.setBlock(THROTTLE, CEBlocks.THROTTLE.getDefaultState());
		helper.setBlock(TestEngine.AIR_INTAKE.north(), Blocks.IRON_BLOCK);
		helper.setBlock(TestEngine.THROW.east(), Blocks.IRON_BLOCK);
		List<BlockPos> blocks = new ArrayList<>();
		for (int x = 0; x <= 7; x++)
			for (int y = 1; y <= 6; y++)
				for (int z = 0; z <= 5; z++)
					if (!helper.getBlockState(new BlockPos(x, y, z))
						.isAir())
						blocks.add(helper.absolutePos(new BlockPos(x, y, z)));
		return PackedDesign.capture(helper.getLevel(), blocks);
	}

	private static BlockPos inDesign(PackedDesign design, net.minecraft.world.level.block.Block block) {
		for (PackedDesign.Entry entry : design.entries())
			if (entry.state()
				.is(block))
				return PackedEngine.CORNER.offset(entry.offset());
		throw new IllegalStateException("No " + block + " in the design");
	}

	private static double opening(GameTestHelper helper, PackedEngineBlockEntity pack, PackedDesign design) {
		PackedEngine running = pack.engine();
		helper.assertTrue(running != null, "The pack should be running");
		return ((ThrottleBlockEntity) running.level()
			.getBlockEntity(inDesign(design, CEBlocks.THROTTLE.get()))).opening();
	}

	/** A controller against the casing's south side, set to {@code target}. */
	private static PackControllerBlockEntity controller(GameTestHelper helper, PackedEngineBlockEntity pack, ControlTarget target) {
		BlockPos at = south(pack);
		helper.getLevel()
			.setBlockAndUpdate(at, CEPackBlocks.PACK_CONTROLLER.getDefaultState()
				.setValue(PackControllerBlock.FACING, Direction.NORTH));
		PackControllerBlockEntity controller = (PackControllerBlockEntity) helper.getLevel()
			.getBlockEntity(at);
		controller.target.setValue(target.ordinal());
		return controller;
	}

	private static BlockPos south(PackedEngineBlockEntity pack) {
		return pack.casing()
			.corner(pack.getBlockPos())
			.relative(Direction.SOUTH, pack.casing()
				.cells()
				.getZ());
	}

	/** A lever on the controller's far face. */
	private static void lever(GameTestHelper helper, BlockPos controller, boolean on) {
		BlockState lever = Blocks.LEVER.defaultBlockState()
			.setValue(LeverBlock.FACE, AttachFace.WALL)
			.setValue(LeverBlock.FACING, Direction.SOUTH)
			.setValue(LeverBlock.POWERED, on);
		helper.assertTrue(lever.canSurvive(helper.getLevel(), controller.south()), "A lever stays on a Pack Controller");
		helper.getLevel()
			.setBlockAndUpdate(controller.south(), lever);
	}

	@GameTest(template = "empty", batch = "pack-signals", timeoutTicks = 200)
	public static void aPackControllerOpensAThrottleBuriedInTheDesign(GameTestHelper helper) {
		PackedDesign design = design(helper);
		PackedEngineBlockEntity pack = PackUnpackGameTests.runningPack(helper, design, PackSize.THIRD);
		PackControllerBlockEntity controller = controller(helper, pack, ControlTarget.THROTTLE);
		double[] idle = new double[1];
		helper.runAfterDelay(20, () -> {
			idle[0] = opening(helper, pack, design);
			helper.assertTrue(controller.parts() == 1, "It works the one throttle: " + controller.parts());
			lever(helper, controller.getBlockPos(), true);
		});
		helper.runAfterDelay(30, () -> {
			helper.assertTrue(opening(helper, pack, design) > idle[0], "The lever opens the throttle");
			lever(helper, controller.getBlockPos(), false);
		});
		helper.runAfterDelay(40, () -> {
			helper.assertTrue(opening(helper, pack, design) == idle[0], "Without the signal it idles again");
			lever(helper, controller.getBlockPos(), true);
		});
		helper.runAfterDelay(50, () -> {
			// Taken away: the signal goes with it
			helper.getLevel()
				.removeBlock(controller.getBlockPos(), false);
		});
		helper.runAfterDelay(70, () -> {
			helper.assertTrue(opening(helper, pack, design) == idle[0], "With the controller gone it idles");
			helper.succeed();
		});
	}

	@GameTest(template = "empty", batch = "pack-signals", timeoutTicks = 200)
	public static void aPackControllerWorksOnlyTheKindItIsSetTo(GameTestHelper helper) {
		PackedDesign design = design(helper);
		PackedEngineBlockEntity pack = PackUnpackGameTests.runningPack(helper, design, PackSize.THIRD);
		PackControllerBlockEntity controller = controller(helper, pack, ControlTarget.FUEL_CUT);
		BlockPos cam = inDesign(design, CEBlocks.CAM_LOBE.get());
		double[] idle = new double[1];
		helper.runAfterDelay(20, () -> {
			idle[0] = opening(helper, pack, design);
			helper.assertTrue(controller.parts() > 0, "The camshaft line is there to cut");
			lever(helper, controller.getBlockPos(), true);
		});
		helper.runAfterDelay(30, () -> {
			helper.assertTrue(Signals.bestNeighbour(pack.engine()
				.level(), cam) == 15, "The camshaft is given the signal");
			helper.assertTrue(opening(helper, pack, design) == idle[0], "The throttle is not");
			controller.target.setValue(ControlTarget.SUPERCHARGER.ordinal());
		});
		helper.runAfterDelay(40, () -> {
			helper.assertTrue(Signals.bestNeighbour(pack.engine()
				.level(), cam) == 0, "Set to another kind, it lets the camshaft go");
			helper.assertTrue(controller.parts() == 0, "The design has no supercharger: " + controller.parts());
			helper.succeed();
		});
	}

	@GameTest(template = "empty", batch = "pack-signals", timeoutTicks = 200)
	public static void aBrokenPackLetsItsControllerGo(GameTestHelper helper) {
		PackedDesign design = design(helper);
		PackedEngineBlockEntity pack = PackUnpackGameTests.runningPack(helper, design, PackSize.THIRD);
		PackControllerBlockEntity controller = controller(helper, pack, ControlTarget.THROTTLE);
		helper.runAfterDelay(20, () -> {
			helper.assertTrue(controller.parts() == 1, "It works the one throttle: " + controller.parts());
			helper.getLevel()
				.destroyBlock(pack.getBlockPos(), false);
		});
		helper.runAfterDelay(30, () -> {
			helper.assertTrue(controller.parts() < 0, "No pack takes it up any more: " + controller.parts());
			helper.succeed();
		});
	}

	@GameTest(template = "empty", batch = "pack-signals", timeoutTicks = 200)
	public static void redstoneStoodAgainstAPackItselfReachesNothingInside(GameTestHelper helper) {
		PackedDesign design = design(helper);
		PackedEngineBlockEntity pack = PackUnpackGameTests.runningPack(helper, design, PackSize.THIRD);
		double[] idle = new double[1];
		helper.runAfterDelay(20, () -> {
			idle[0] = opening(helper, pack, design);
			helper.getLevel()
				.setBlockAndUpdate(south(pack), Blocks.REDSTONE_BLOCK.defaultBlockState());
		});
		helper.runAfterDelay(30, () -> {
			helper.assertTrue(opening(helper, pack, design) == idle[0], "Only a Pack Controller takes redstone in");
			helper.succeed();
		});
	}
}
