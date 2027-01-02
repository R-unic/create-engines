package com.createengines.gametest;

import java.util.ArrayList;
import java.util.List;

import com.createengines.CreateEngines;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.createengines.content.pack.PackSize;
import com.createengines.content.pack.PackedDesign;
import com.createengines.content.pack.PackedEngine;
import com.createengines.content.tool.TimingToolItem;
import com.createengines.engine.EngineState;
import com.createengines.engine.EngineSummary;
import com.createengines.engine.topology.FiringPlanner;

import com.simibubi.create.AllBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Benchtop designer, stage 1 (docs/ROADMAP-3.0.md): a design running as a packed engine, with the size applied. The packed
 * block that publishes what it offers comes after; here the runtime is ticked by hand, as the block will tick it.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class PackedEngineGameTests {

	private static final int TICKS = 400;

	static PackedDesign design(GameTestHelper helper) {
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		return capture(helper);
	}

	/** {@link #design} with a shaft out of its other end, geared up from the crank two to one. */
	private static PackedDesign gearedUp(GameTestHelper helper) {
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		helper.setBlock(new BlockPos(4, 2, 2), TestEngine.axisX(AllBlocks.LARGE_COGWHEEL.getDefaultState()));
		helper.setBlock(new BlockPos(4, 3, 3), TestEngine.axisX(AllBlocks.COGWHEEL.getDefaultState()));
		for (int x = 0; x < 4; x++)
			helper.setBlock(new BlockPos(x, 3, 3), TestEngine.axisX(AllBlocks.SHAFT.getDefaultState()));
		return capture(helper);
	}

	private static PackedDesign capture(GameTestHelper helper) {
		helper.setBlock(TestEngine.MOTOR, Blocks.AIR);
		List<BlockPos> blocks = new ArrayList<>();
		for (int x = 0; x <= 7; x++)
			for (int y = 1; y <= 6; y++)
				for (int z = 1; z <= 5; z++)
					if (!helper.getBlockState(new BlockPos(x, y, z))
						.isAir())
						blocks.add(helper.absolutePos(new BlockPos(x, y, z)));
		return PackedDesign.capture(helper.getLevel(), blocks);
	}

	private static PackedEngine run(GameTestHelper helper, PackedDesign design, PackSize size) {
		PackedEngine pack = PackedEngine.start(helper.getLevel(), helper.absolutePos(new BlockPos(0, 1, 0)), design, size);
		helper.assertTrue(pack != null, "The design should start at " + size);
		for (int i = 0; i < TICKS; i++)
			pack.tick();
		return pack;
	}

	@GameTest(template = "empty", batch = "pack-engine", timeoutTicks = 600)
	public static void aPackRunsAtEverySizeAndOffersLessAsItShrinks(GameTestHelper helper) {
		PackedDesign design = design(helper);
		float previous = Float.MAX_VALUE;
		for (PackSize size : PackSize.values()) {
			PackedEngine pack = run(helper, design, size);
			EngineSummary summary = pack.summary();
			helper.assertTrue(summary != null, "The engine should report a summary at " + size);
			helper.assertTrue(summary.state() == EngineState.RUNNING, "The engine should run at " + size + ": " + summary);
			float capacity = pack.capacity();
			helper.assertTrue(capacity > 0, "The pack should offer capacity at " + size + ": " + capacity);
			helper.assertTrue(capacity < previous, "The pack should offer less at " + size + " than the size above, " + capacity + " against " + previous);
			helper.assertTrue(pack.speed() != 0, "The pack should turn at " + size);
			previous = capacity;
		}
		helper.succeed();
	}

	/** Two coupled crank lines pack as the one engine they are, and both banks fire in the pack. */
	@GameTest(template = "empty", batch = "pack-engine", timeoutTicks = 600)
	public static void aCoupledEngineRunsPacked(GameTestHelper helper) {
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		TestEngine.addCoupledLine(helper.getLevel(), helper.absolutePos(BlockPos.ZERO));
		helper.runAtTickTime(2, () -> {
			TimingToolItem.apply(helper.getLevel(), helper.absolutePos(TestEngine.PRIMARY), FiringPlanner.Style.SMOOTH);
			PackedEngine pack = run(helper, capture(helper), PackSize.THIRD);
			EngineSummary summary = pack.summary();
			helper.assertTrue(summary != null && summary.state() == EngineState.RUNNING, "The coupled engine should run: " + summary);
			helper.assertTrue(summary.lines() == 2 && summary.firing() == 2, "on both lines: " + summary);
			secondLineTurns(helper, pack, 1);
			helper.succeed();
		});
	}

	/** A line geared to turn against the first does so in the pack too, where nothing but the pack's ratios turns it. */
	@GameTest(template = "empty", batch = "pack-engine", timeoutTicks = 600)
	public static void aCounterRotatingLineTurnsBackwardsPacked(GameTestHelper helper) {
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		TestEngine.addCounterRotatingLine(helper.getLevel(), helper.absolutePos(BlockPos.ZERO));
		helper.runAtTickTime(2, () -> {
			secondLineTurns(helper, run(helper, capture(helper), PackSize.THIRD), -1);
			helper.succeed();
		});
	}

	/** That the four crank blocks off the primary's line turn at its speed, {@code sense} saying which way. */
	private static void secondLineTurns(GameTestHelper helper, PackedEngine pack, int sense) {
		float primary = pack.crank()
			.getTheoreticalSpeed();
		helper.assertTrue(primary != 0, "The pack should turn");
		int cranks = 0;
		for (var part : pack.level()
			.getBlockEntities())
			if (part instanceof CrankshaftBlockEntity crank && crank.getBlockPos()
				.getZ() != pack.crank()
					.getBlockPos()
					.getZ()) {
				cranks++;
				helper.assertTrue(Math.abs(crank.getTheoreticalSpeed() - primary * sense) < 1e-3f,
					"The second line should turn at " + primary * sense + ": " + crank.getTheoreticalSpeed());
			}
		helper.assertTrue(cranks == 4, "The second line has four crank blocks: " + cranks);
	}

	@GameTest(template = "empty", batch = "pack-engine", timeoutTicks = 600)
	public static void aPackGearedDownOffersTheStressItsEngineMakes(GameTestHelper helper) {
		sameStress(helper, run(helper, design(helper), PackSize.THIRD), 0.5f);
		helper.succeed();
	}

	@GameTest(template = "empty", batch = "pack-engine", timeoutTicks = 600)
	public static void aPackGearedUpOffersTheStressItsEngineMakes(GameTestHelper helper) {
		sameStress(helper, run(helper, gearedUp(helper), PackSize.THIRD), 2);
		helper.succeed();
	}

	/** Gears change the speed a shaft turns at and nothing else: the stress on offer is the capacity times that speed. */
	private static void sameStress(GameTestHelper helper, PackedEngine pack, float gearing) {
		float ratio = Math.abs(pack.ports()
			.ratio());
		helper.assertTrue(Math.abs(ratio - gearing) < 1e-3f, "The rig's shaft should be geared " + gearing + ": " + ratio);
		float made = pack.crank()
			.publishedCapacity() * Math.abs(pack.crank()
				.getTheoreticalSpeed());
		float offered = pack.capacity() * Math.abs(pack.speed());
		helper.assertTrue(made > 0 && Math.abs(offered - made) < made * 1e-4f,
			"A pack geared " + gearing + " should offer the " + made + " SU its engine makes, not " + offered);
	}

	@GameTest(template = "empty", batch = "pack-engine", timeoutTicks = 600)
	public static void twoPacksOfOneDesignKeepTheirOwnFuel(GameTestHelper helper) {
		PackedDesign design = design(helper);
		PackedEngine first = PackedEngine.start(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), design, PackSize.THIRD);
		PackedEngine second = PackedEngine.start(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), design, PackSize.THIRD);
		helper.assertTrue(first != null && second != null, "Both packs start");
		helper.assertTrue(first.level() != second.level(), "Each pack has a level of its own");
		var head = headOf(first);
		int before = head.tank()
			.getFluidAmount();
		for (int i = 0; i < TICKS; i++)
			first.tick();
		helper.assertTrue(head.tank()
			.getFluidAmount() < before, "The running pack burns its fuel");
		helper.assertTrue(headOf(second).tank()
			.getFluidAmount() == before, "The pack that did not run keeps its fuel: " + headOf(second).tank()
				.getFluidAmount() + " of " + before);
		helper.succeed();
	}

	private static CylinderHeadBlockEntity headOf(PackedEngine pack) {
		for (var entity : pack.level()
			.getBlockEntities())
			if (entity instanceof CylinderHeadBlockEntity head)
				return head;
		throw new AssertionError("No head in the pack");
	}

	@GameTest(template = "empty", batch = "pack-engine")
	public static void aDesignWithNoEngineDoesNotStart(GameTestHelper helper) {
		helper.setBlock(BlockPos.ZERO, Blocks.STONE);
		PackedDesign stone = PackedDesign.capture(helper.getLevel(), List.of(helper.absolutePos(BlockPos.ZERO)));
		helper.assertTrue(PackedEngine.start(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), stone, PackSize.THIRD) == null,
			"A design with no engine in it does not start");
		helper.succeed();
	}
}
