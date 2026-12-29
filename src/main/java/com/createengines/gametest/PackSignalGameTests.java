package com.createengines.gametest;

import java.util.ArrayList;
import java.util.List;

import com.createengines.CreateEngines;
import com.createengines.content.airflow.ThrottleBlockEntity;
import com.createengines.content.pack.PackSize;
import com.createengines.content.pack.PackedDesign;
import com.createengines.content.pack.PackedEngine;
import com.createengines.content.pack.PackedEngineBlockEntity;
import com.createengines.registry.CEBlocks;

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

/** Redstone on a face of a packed engine reaches the design's blocks on that face (benchtop designer, stage 5). */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class PackSignalGameTests {

	/** North of the crank's throw, on the design's north face: carried by the engine, so it packs. */
	private static final BlockPos THROTTLE = new BlockPos(2, 2, 1);

	/** The test engine with a throttle on its north face, as a design. */
	private static PackedDesign design(GameTestHelper helper) {
		return design(helper, List.of());
	}

	/** {@link #design(GameTestHelper)} with blocks carried beyond the throttle to its north and east, so it is on no face. */
	private static PackedDesign buriedDesign(GameTestHelper helper) {
		return design(helper, List.of(TestEngine.AIR_INTAKE.north(), TestEngine.THROW.east()));
	}

	private static PackedDesign design(GameTestHelper helper, List<BlockPos> carried) {
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		helper.setBlock(TestEngine.MOTOR, Blocks.AIR);
		helper.setBlock(THROTTLE, CEBlocks.THROTTLE.getDefaultState());
		carried.forEach(pos -> helper.setBlock(pos, Blocks.IRON_BLOCK));
		List<BlockPos> blocks = new ArrayList<>();
		for (int x = 0; x <= 7; x++)
			for (int y = 1; y <= 6; y++)
				for (int z = 0; z <= 5; z++)
					if (!helper.getBlockState(new BlockPos(x, y, z))
						.isAir())
						blocks.add(helper.absolutePos(new BlockPos(x, y, z)));
		return PackedDesign.capture(helper.getLevel(), blocks);
	}

	private static double opening(GameTestHelper helper, PackedEngineBlockEntity pack, PackedDesign design) {
		PackedEngine running = pack.engine();
		helper.assertTrue(running != null, "The pack should be running");
		for (PackedDesign.Entry entry : design.entries())
			if (entry.state()
				.is(CEBlocks.THROTTLE.get()))
				return ((ThrottleBlockEntity) running.level()
					.getBlockEntity(PackedEngine.CORNER.offset(entry.offset()))).opening();
		helper.fail("No throttle in the design");
		return 0;
	}

	@GameTest(template = "empty", batch = "pack-signals", timeoutTicks = 200)
	public static void aLeverOnAPackOpensTheThrottle(GameTestHelper helper) {
		PackedDesign design = design(helper);
		PackedEngineBlockEntity pack = PackUnpackGameTests.runningPack(helper, design, PackSize.HALF);
		BlockPos corner = pack.casing()
			.corner(pack.getBlockPos());
		BlockState lever = Blocks.LEVER.defaultBlockState()
			.setValue(LeverBlock.FACE, AttachFace.WALL)
			.setValue(LeverBlock.FACING, Direction.NORTH);
		double[] idle = new double[1];
		helper.runAfterDelay(10, () -> {
			idle[0] = opening(helper, pack, design);
			// Every cell of the north face holds a lever, however little of it the miniature fills
			for (int x = 0; x < pack.casing()
				.cells()
				.getX(); x++)
				for (int y = 0; y < pack.casing()
					.cells()
					.getY(); y++)
					helper.assertTrue(lever.canSurvive(helper.getLevel(), corner.offset(x, y, -1)),
						"A lever stays on the cell " + x + ", " + y);
			helper.getLevel()
				.setBlockAndUpdate(corner.north(), lever.setValue(LeverBlock.POWERED, true));
		});
		helper.runAfterDelay(20, () -> {
			helper.assertTrue(helper.getLevel()
				.getBlockState(corner.north())
				.is(Blocks.LEVER), "The lever is still there");
			helper.assertTrue(opening(helper, pack, design) > idle[0], "The lever opens the throttle");
			helper.getLevel()
				.removeBlock(corner.north(), false);
			helper.succeed();
		});
	}

	@GameTest(template = "empty", batch = "pack-signals", timeoutTicks = 200)
	public static void aThrottleBuriedInTheDesignTakesASignalOnAnyFace(GameTestHelper helper) {
		PackedDesign design = buriedDesign(helper);
		PackedEngineBlockEntity pack = PackUnpackGameTests.runningPack(helper, design, PackSize.HALF);
		BlockPos south = pack.casing()
			.corner(pack.getBlockPos())
			.relative(Direction.SOUTH, pack.casing()
				.cells()
				.getZ());
		double[] idle = new double[1];
		helper.runAfterDelay(10, () -> {
			idle[0] = opening(helper, pack, design);
			helper.getLevel()
				.setBlockAndUpdate(south, Blocks.REDSTONE_BLOCK.defaultBlockState());
		});
		helper.runAfterDelay(20, () -> {
			helper.assertTrue(opening(helper, pack, design) > idle[0],
				"A buried throttle opens to a signal: " + opening(helper, pack, design) + " from " + idle[0]);
			helper.getLevel()
				.removeBlock(south, false);
		});
		helper.runAfterDelay(30, () -> {
			helper.assertTrue(opening(helper, pack, design) == idle[0], "Without the signal it idles again");
			helper.succeed();
		});
	}

	@GameTest(template = "empty", batch = "pack-signals", timeoutTicks = 200)
	public static void aSignalOnAPackFaceOpensTheThrottleOnThatFace(GameTestHelper helper) {
		PackedDesign design = design(helper);
		PackedEngineBlockEntity pack = PackUnpackGameTests.runningPack(helper, design, PackSize.HALF);
		BlockPos corner = pack.casing()
			.corner(pack.getBlockPos());
		// Against the casing's north face, and against its south one, which the throttle is not on
		BlockPos north = corner.relative(Direction.NORTH);
		BlockPos south = corner.relative(Direction.SOUTH, pack.casing()
			.cells()
			.getZ());
		double[] idle = new double[1];
		helper.runAfterDelay(10, () -> {
			idle[0] = opening(helper, pack, design);
			helper.getLevel()
				.setBlockAndUpdate(south, Blocks.REDSTONE_BLOCK.defaultBlockState());
		});
		helper.runAfterDelay(20, () -> {
			helper.assertTrue(opening(helper, pack, design) == idle[0],
				"A signal on another face leaves the throttle at idle: " + opening(helper, pack, design));
			helper.getLevel()
				.removeBlock(south, false);
			helper.getLevel()
				.setBlockAndUpdate(north, Blocks.REDSTONE_BLOCK.defaultBlockState());
		});
		helper.runAfterDelay(30, () -> {
			helper.assertTrue(opening(helper, pack, design) > idle[0],
				"A signal on the throttle's face opens it: " + opening(helper, pack, design) + " from " + idle[0]);
			helper.getLevel()
				.removeBlock(north, false);
		});
		helper.runAfterDelay(40, () -> {
			helper.assertTrue(opening(helper, pack, design) == idle[0], "Without the signal it idles again");
			helper.succeed();
		});
	}
}
