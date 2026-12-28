package com.createengines.gametest;

import com.createengines.CreateEngines;
import com.createengines.content.crankshaft.CrankshaftBlock;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.content.differential.SummingDifferentialBlockEntity;
import com.createengines.mixin.KineticFlickerAccess;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEDrivelineBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.DirectionalAxisKineticBlock;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * A summing differential's power is its capacity times its speed, so it must never offer one input's torque at another
 * moment's, or another source's, speed. Cranks are held by hand, as in {@link SummingLoadGameTests}.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class SummingSpeedGameTests {

	private static final BlockPos DIFF = new BlockPos(3, 1, 3);
	private static final BlockPos A = DIFF.west();
	private static final BlockPos B = DIFF.east();
	private static final BlockPos OUT = DIFF.north();

	/** A weak, fast source on an engine's line spins it up; the engine's torque is not worth more for that. */
	@GameTest(template = "empty", timeoutTicks = 300)
	public static void anEngineSpunFasterByAnotherSourceGivesNoMore(GameTestHelper helper) {
		build(helper, 20, 80, 10, 1000);
		// Two to one, so the two cranks are not one engine
		BlockPos cog = A.west()
			.above()
			.south();
		helper.setBlock(A.west(), AllBlocks.LARGE_COGWHEEL.getDefaultState()
			.setValue(BlockStateProperties.AXIS, Axis.X));
		helper.setBlock(cog, AllBlocks.COGWHEEL.getDefaultState()
			.setValue(BlockStateProperties.AXIS, Axis.X));
		crank(helper, cog.east(), -160, 1);
		helper.runAtTickTime(150, () -> {
			CrankshaftBlockEntity a = helper.getBlockEntity(A);
			SummingDifferentialBlockEntity diff = helper.getBlockEntity(DIFF);
			helper.assertTrue(Math.abs(Math.abs(a.getTheoreticalSpeed()) - 80) < 0.01f, "Spun up: " + a.getTheoreticalSpeed());
			float line = a.getOrCreateNetwork()
				.calculateCapacity();
			// Half of the output comes from each side
			float asked = offered(diff) / 2;
			helper.assertTrue(asked > 0 && asked <= line, "The line makes " + line + " SU, asked for up to " + asked);
			helper.succeed();
		});
	}

	/** A drop too small to send on leaves the output a little fast: it offers what the inputs make, not that much more. */
	@GameTest(template = "empty", timeoutTicks = 300)
	public static void anOutputHeldAtItsSpeedOffersNoMore(GameTestHelper helper) {
		build(helper, 100, 100, 10, 10);
		helper.runAtTickTime(100, () -> hold(helper, 97, 10));
		helper.runAtTickTime(150, () -> {
			SummingDifferentialBlockEntity diff = helper.getBlockEntity(DIFF);
			helper.assertTrue(Math.abs(diff.getGeneratedSpeed()) == 100, "Not worth sending: " + diff.getGeneratedSpeed());
			helper.assertTrue(offered(diff) > 0 && offered(diff) <= 2 * 97 * 10 + 0.5f, "In 1940, offers " + offered(diff));
			helper.succeed();
		});
	}

	/** Inputs geared down while the output's line is flickering: the change waits, and the torque must not run at the old speed. */
	@GameTest(template = "empty", timeoutTicks = 300)
	public static void anOutputWaitingToSlowOffersNoMore(GameTestHelper helper) {
		build(helper, 100, 100, 10, 10);
		for (int tick = 100; tick < 150; tick++)
			helper.runAtTickTime(tick, () -> ((KineticFlickerAccess) helper.getBlockEntity(OUT)).createEngines$setTally(100));
		helper.runAtTickTime(101, () -> hold(helper, 10, 100));
		helper.runAtTickTime(140, () -> {
			SummingDifferentialBlockEntity diff = helper.getBlockEntity(DIFF);
			helper.assertTrue(Math.abs(diff.getGeneratedSpeed()) == 100, "Still waiting: " + diff.getGeneratedSpeed());
			helper.assertTrue(offered(diff) > 0 && offered(diff) <= 2 * 10 * 100 + 0.5f, "In 2000, offers " + offered(diff));
			helper.succeed();
		});
	}

	/** Inputs that stop between two looks stop giving at once, whichever phase of the look it is. */
	@GameTest(template = "empty", timeoutTicks = 300)
	public static void inputsThatStopGiveNothingMore(GameTestHelper helper) {
		build(helper, 40, 40, 100, 100);
		float[] before = new float[4];
		float[] after = new float[4];
		for (int i = 0; i < before.length; i++) {
			int at = 60 + i * 43;
			int stop = i;
			helper.runAtTickTime(at, () -> {
				before[stop] = offered(helper.getBlockEntity(DIFF));
				hold(helper, 0, 100);
			});
			helper.runAtTickTime(at + 2, () -> after[stop] = offered(helper.getBlockEntity(DIFF)));
			helper.runAtTickTime(at + 15, () -> hold(helper, 40, 100));
		}
		helper.runAtTickTime(240, () -> {
			for (int i = 0; i < before.length; i++)
				helper.assertTrue(before[i] > 0 && after[i] == 0, "Stop " + i + ": from " + before[i] + " to " + after[i]);
			helper.succeed();
		});
	}

	/** An input overloaded between two looks, as when the strong source on its line lets go, stops giving at once too. */
	@GameTest(template = "empty", timeoutTicks = 300)
	public static void inputsThatWeakenGiveNothingMore(GameTestHelper helper) {
		build(helper, 40, 40, 100, 100);
		float[] after = new float[4];
		for (int i = 0; i < after.length; i++) {
			int at = 60 + i * 43;
			int drop = i;
			helper.runAtTickTime(at, () -> hold(helper, 40, 1));
			helper.runAtTickTime(at + 3, () -> after[drop] = offered(helper.getBlockEntity(DIFF)));
			helper.runAtTickTime(at + 15, () -> hold(helper, 40, 100));
		}
		helper.runAtTickTime(240, () -> {
			for (int i = 0; i < after.length; i++)
				helper.assertTrue(after[i] <= 2 * 40 + 0.5f, "Drop " + i + ": in 80, offers " + after[i]);
			helper.succeed();
		});
	}

	/** What a differential adds to its output's network, SU. */
	private static float offered(SummingDifferentialBlockEntity diff) {
		KineticBlockEntity source = diff;
		return source.calculateAddedStressCapacity() * Math.abs(source.getGeneratedSpeed());
	}

	private static void hold(GameTestHelper helper, float speed, float capacity) {
		for (BlockPos side : new BlockPos[] {A, B})
			((CrankshaftBlockEntity) helper.getBlockEntity(side)).holdForTests(speed, capacity);
	}

	/** A differential with its output north into a shaft and a press, and a held crank at each side. */
	private static void build(GameTestHelper helper, float speedA, float speedB, float capacityA, float capacityB) {
		helper.setBlock(DIFF, CEDrivelineBlocks.SUMMING_DIFFERENTIAL.getDefaultState()
			.setValue(DirectionalAxisKineticBlock.FACING, Direction.NORTH)
			.setValue(DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE, true));
		helper.setBlock(OUT, AllBlocks.SHAFT.getDefaultState()
			.setValue(BlockStateProperties.AXIS, Axis.Z));
		helper.setBlock(OUT.north(), AllBlocks.MECHANICAL_PRESS.getDefaultState()
			.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
		crank(helper, A, speedA, capacityA);
		crank(helper, B, speedB, capacityB);
	}

	private static void crank(GameTestHelper helper, BlockPos at, float speed, float capacity) {
		helper.setBlock(at, CEBlocks.CRANKSHAFT.getDefaultState()
			.setValue(CrankshaftBlock.AXIS, Axis.X));
		((CrankshaftBlockEntity) helper.getBlockEntity(at)).holdForTests(speed, capacity);
	}
}
