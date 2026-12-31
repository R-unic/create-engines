package com.createengines.gametest;

import java.util.ArrayList;
import java.util.List;

import com.createengines.CreateEngines;
import com.createengines.content.alternator.AlternatorBlockEntity;
import com.createengines.content.battery.BatteryBlockEntity;
import com.createengines.content.pack.PackSize;
import com.createengines.content.pack.PackedDesign;
import com.createengines.content.pack.PackedEngine;
import com.createengines.content.pack.PackedEngineBlockEntity;
import com.createengines.engine.EngineState;
import com.createengines.engine.sim.Balance;
import com.createengines.registry.CEPackBlocks;
import com.simibubi.create.content.kinetics.KineticNetwork;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * What a pack's own alternator takes is stress on its shaft: the capacity it offers is its engine's, however often the
 * alternator switches, and whether or not the engine can carry it.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class PackLoadGameTests {

	private static final BlockPos PACK = new BlockPos(12, 2, 2);
	/** Long enough for the engine to be running and rated. */
	private static final int SETTLED = 200;
	private static final int WATCHED = 400;

	@GameTest(template = "empty_large", batch = "pack-load", timeoutTicks = 900)
	public static void aPacksCapacityHoldsWhileItsAlternatorSwitches(GameTestHelper helper) {
		watch(helper, false);
	}

	/** An alternator asking more than the whole engine makes takes all of it, and no more: it never stops anything. */
	@GameTest(template = "empty_large", batch = "pack-load-weak", timeoutTicks = 900)
	public static void anAlternatorBiggerThanItsPackNeverZeroesItsCapacity(GameTestHelper helper) {
		Balance.alternatorStress = 10;
		watch(helper, true);
	}

	/** The spark test engine, its battery full, without the starter and motor under it. */
	private static PackedDesign design(GameTestHelper helper) {
		TestEngine.buildSpark(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		((BatteryBlockEntity) helper.getBlockEntity(TestEngine.BATTERY)).charge(BatteryBlockEntity.CAPACITY);
		helper.setBlock(TestEngine.STARTER, Blocks.AIR);
		helper.setBlock(TestEngine.STARTER_POWER, Blocks.AIR);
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

	/**
	 * Runs a pack and holds it, each tick, to offering its engine's whole rating with its alternator's draw as stress.
	 *
	 * @param outweighed the alternator asks more than the engine makes
	 */
	private static void watch(GameTestHelper helper, boolean outweighed) {
		PackedDesign design = design(helper);
		helper.setBlock(PACK, CEPackBlocks.PACKED_ENGINE.getDefaultState()
			.setValue(DirectionalKineticBlock.FACING, Direction.EAST));
		PackedEngineBlockEntity pack = (PackedEngineBlockEntity) helper.getBlockEntity(PACK);
		pack.pack(design, PackSize.FIFTH);
		PackRigs.starter(helper, pack, TestEngine.MOTOR_RPM);
		boolean[] drew = new boolean[2];
		String[] failed = new String[1];
		long from = helper.getTick() + SETTLED;
		// At speed a plug fires again before the alternator has given up on a full battery, so for it to let go the sparks have to
		// stop taking charge half way through
		if (!outweighed)
			helper.runAfterDelay(SETTLED + WATCHED / 2, () -> Balance.sparkCost = 0);
		EveryTick.run(helper, () -> {
			if (helper.getTick() < from || failed[0] != null)
				return;
			PackedEngine engine = pack.engine();
			AlternatorBlockEntity alternator = PackRigs.inside(pack.design(), engine, AlternatorBlockEntity.class);
			float ratio = Math.abs(engine.ports()
				.ratio());
			float made = engine.crank()
				.publishedCapacity() / ratio;
			float asked = alternator.calculateStressApplied() / ratio;
			float offered = pack.calculateAddedStressCapacity();
			float taken = pack.calculateStressApplied();
			drew[asked > 0 ? 1 : 0] = true;
			float speed = Math.abs(pack.getTheoreticalSpeed());
			KineticNetwork line = pack.getOrCreateNetwork();
			// The alternator switches after the pack has told its line, which hears of it the next tick
			boolean counted = taken == 0 || Math.abs(taken - (outweighed ? made : asked)) < 0.01f;
			if (made <= 0 || Math.abs(offered - made) > 0.01f || !counted || pack.isOverStressed() || alternator.isOverStressed()
				|| engine.crank()
					.isOverStressed()
				|| Math.abs(line.calculateCapacity() - offered * speed) > 0.1f
				|| Math.abs(line.calculateStress() - taken * speed) > 0.1f)
				failed[0] = "at tick " + helper.getTick() + ": engine " + made + ", offered " + offered + ", alternator " + asked
					+ ", taken " + taken + ", overstressed " + pack.isOverStressed() + "/" + alternator.isOverStressed();
		});
		helper.runAfterDelay(SETTLED + WATCHED, () -> {
			PackedEngine engine = pack.engine();
			float perCrank = PackRigs.inside(pack.design(), engine, AlternatorBlockEntity.class)
				.calculateStressApplied();
			float rating = engine.crank()
				.publishedCapacity();
			Balance.reset();
			helper.assertTrue(failed[0] == null, failed[0]);
			helper.assertTrue(pack.summary()
				.state() == EngineState.RUNNING, "The pack should be running: " + pack.summary());
			helper.assertTrue(drew[1] && (outweighed || drew[0]),
				"The alternator should have drawn" + (outweighed ? "" : " and let go") + ": " + drew[0] + "/" + drew[1]);
			helper.assertTrue(!outweighed || rating < 20, "The rig's alternator should outweigh the engine: " + rating + " " + perCrank);
			helper.succeed();
		});
	}
}
