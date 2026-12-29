package com.createengines.gametest;

import static com.createengines.gametest.EngineRigs.placePipe;

import com.createengines.CreateEngines;
import com.createengines.content.airflow.ManifoldBlock;
import com.createengines.content.airflow.PortOpeningBlock;
import com.createengines.content.airflow.RunLock;
import com.createengines.registry.CEBlocks;
import com.simibubi.create.AllItems;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** A wrench locking a manifold to its run, so that pipes beside it never join its sides. */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class ManifoldLockGameTests {

	/** The middle of a run of three exhaust pipes along X. */
	private static final BlockPos MIDDLE = new BlockPos(2, 1, 2);

	@GameTest(template = "empty")
	public static void aPipePlacedBesideALockedRunStaysApart(GameTestHelper helper) {
		run(helper);
		helper.assertTrue(wrench(helper, MIDDLE, Direction.UP).consumesAction(), "A wrench on a bare side should lock");
		assertLock(helper, MIDDLE, RunLock.X);

		BlockPos beside = MIDDLE.south();
		place(helper, beside);
		assertEnd(helper, MIDDLE, Direction.SOUTH, false);
		assertEnd(helper, beside, Direction.NORTH, false);
		// The ends of the run are as they were, and an unlocked pipe still takes a neighbour at its side
		assertEnd(helper, MIDDLE, Direction.EAST, true);
		assertEnd(helper, MIDDLE, Direction.WEST, true);
		place(helper, MIDDLE.west()
			.south());
		assertEnd(helper, MIDDLE.west(), Direction.SOUTH, true);

		// Nothing to restore towards the locked side: the other pipe's wrench does not force it open either
		wrench(helper, beside, Direction.NORTH);
		assertEnd(helper, MIDDLE, Direction.SOUTH, false);
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void lockingCutsTheSidesAndUnlockingLetsThemBeRestored(GameTestHelper helper) {
		run(helper);
		BlockPos beside = MIDDLE.south();
		place(helper, beside);
		assertEnd(helper, MIDDLE, Direction.SOUTH, true);

		wrench(helper, MIDDLE, Direction.UP);
		assertLock(helper, MIDDLE, RunLock.X);
		assertEnd(helper, MIDDLE, Direction.SOUTH, false);
		assertEnd(helper, beside, Direction.NORTH, false);
		assertEnd(helper, MIDDLE, Direction.EAST, true);

		// The first click on the shut side unlocks, the next joins the two again
		wrench(helper, MIDDLE, Direction.SOUTH);
		assertLock(helper, MIDDLE, RunLock.NONE);
		assertEnd(helper, MIDDLE, Direction.SOUTH, false);
		wrench(helper, MIDDLE, Direction.SOUTH);
		assertEnd(helper, MIDDLE, Direction.SOUTH, true);
		assertEnd(helper, beside, Direction.NORTH, true);
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void aLockedPipeStillTakesAnOpeningAtItsSide(GameTestHelper helper) {
		run(helper);
		wrench(helper, MIDDLE, Direction.UP);
		helper.setBlock(MIDDLE.south(), CEBlocks.EXHAUST_OUTLET.getDefaultState()
			.setValue(PortOpeningBlock.FACING, Direction.SOUTH));
		assertEnd(helper, MIDDLE, Direction.SOUTH, true);
		assertLock(helper, MIDDLE, RunLock.X);

		// The wrench still cuts and restores that side, and the lock stays
		wrench(helper, MIDDLE, Direction.SOUTH);
		assertEnd(helper, MIDDLE, Direction.SOUTH, false);
		wrench(helper, MIDDLE, Direction.SOUTH);
		assertEnd(helper, MIDDLE, Direction.SOUTH, true);
		assertLock(helper, MIDDLE, RunLock.X);
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void onlyTheSideOfAStraightRunLocks(GameTestHelper helper) {
		run(helper);
		// The end of the run has nothing on it: clicking past it does nothing
		BlockPos end = MIDDLE.east();
		helper.assertTrue(wrench(helper, end, Direction.EAST) == InteractionResult.FAIL, "An end of a run should not lock it");
		assertLock(helper, end, RunLock.NONE);
		// A bend runs no single way
		place(helper, end.south());
		wrench(helper, end, Direction.UP);
		assertLock(helper, end, RunLock.NONE);

		BlockState locked = helper.getBlockState(MIDDLE)
			.setValue(RunLock.PROPERTY, RunLock.X);
		helper.assertTrue(locked.rotate(Rotation.CLOCKWISE_90)
			.getValue(RunLock.PROPERTY) == RunLock.Z, "A lock should turn with its pipe");
		helper.assertTrue(locked.rotate(Rotation.CLOCKWISE_180)
			.getValue(RunLock.PROPERTY) == RunLock.X, "Half a turn keeps the axis");
		helper.succeed();
	}

	/** Three exhaust pipes in a row along X, with nothing else around them. */
	private static void run(GameTestHelper helper) {
		for (BlockPos pos : new BlockPos[] {MIDDLE.west(), MIDDLE, MIDDLE.east()}) {
			helper.setBlock(pos.below(), Blocks.AIR);
			place(helper, pos);
		}
	}

	private static void place(GameTestHelper helper, BlockPos pos) {
		helper.setBlock(pos, placePipe(helper, CEBlocks.EXHAUST_MANIFOLD.get(), pos));
	}

	private static InteractionResult wrench(GameTestHelper helper, BlockPos pos, Direction side) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack wrench = AllItems.WRENCH.asStack();
		player.setItemInHand(InteractionHand.MAIN_HAND, wrench);
		BlockPos at = helper.absolutePos(pos);
		Vec3 hit = Vec3.atCenterOf(at)
			.add(Vec3.atLowerCornerOf(side.getNormal())
				.scale(0.2));
		BlockState state = helper.getBlockState(pos);
		return ((ManifoldBlock) state.getBlock()).onWrenched(state, new UseOnContext(helper.getLevel(), player,
			InteractionHand.MAIN_HAND, wrench, new BlockHitResult(hit, side, at, false)));
	}

	private static void assertEnd(GameTestHelper helper, BlockPos pos, Direction side, boolean open) {
		helper.assertTrue(helper.getBlockState(pos)
			.getValue(ManifoldBlock.CONNECTIONS.get(side)) == open,
			"The pipe at " + pos + " should be " + (open ? "open " : "shut ") + side);
	}

	private static void assertLock(GameTestHelper helper, BlockPos pos, RunLock lock) {
		RunLock is = helper.getBlockState(pos)
			.getValue(RunLock.PROPERTY);
		helper.assertTrue(is == lock, "The pipe at " + pos + " should be locked " + lock + ", not " + is);
	}
}
