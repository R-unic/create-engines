package com.createengines.gametest;

import static com.createengines.gametest.EngineRigs.placePipe;

import com.createengines.CreateEngines;
import com.createengines.content.airflow.ManifoldBlock;
import com.createengines.content.airflow.ManifoldBlockEntity;
import com.createengines.content.airflow.PortOpeningBlock;
import com.createengines.content.airflow.RunLock;
import com.createengines.content.airflow.RunLockedBlockEntity;
import com.createengines.content.blueprint.BlueprintBuilder;
import com.createengines.content.blueprint.BlueprintRecorder;
import com.createengines.content.blueprint.BlueprintSchematic;
import com.createengines.content.blueprint.BlueprintTurner;
import com.createengines.content.blueprint.EngineFittings;
import com.createengines.engine.blueprint.Blueprint;
import com.createengines.registry.CEBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.contraptions.StructureTransform;

import java.util.List;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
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

		helper.assertTrue(RunLock.X.turned(Rotation.CLOCKWISE_90) == RunLock.Z, "A lock should turn with its pipe");
		helper.assertTrue(RunLock.X.turned(Rotation.CLOCKWISE_180) == RunLock.X, "Half a turn keeps the axis");
		helper.succeed();
	}

	/** Every kind of pipe can be locked, so every one needs somewhere to keep it. */
	@GameTest(template = "empty")
	public static void everyManifoldHasSomewhereToKeepALock(GameTestHelper helper) {
		int pipes = 0;
		for (Block block : BuiltInRegistries.BLOCK) {
			if (!(block instanceof ManifoldBlock))
				continue;
			pipes++;
			helper.assertTrue(block instanceof EntityBlock entity
				&& entity.newBlockEntity(BlockPos.ZERO, block.defaultBlockState()) instanceof RunLockedBlockEntity,
				block + " cannot keep a lock");
		}
		helper.assertTrue(pipes > 4, "Only " + pipes + " pipes looked at");
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void aLockIsSavedSentAndTakenOff(GameTestHelper helper) {
		run(helper);
		helper.assertTrue(!held(helper, MIDDLE).saveWithoutMetadata(helper.getLevel()
			.registryAccess())
			.contains("RunLock"), "An unlocked pipe should save nothing for it");
		wrench(helper, MIDDLE, Direction.UP);
		CompoundTag saved = held(helper, MIDDLE).saveWithFullMetadata(helper.getLevel()
			.registryAccess());
		ManifoldBlockEntity loaded = (ManifoldBlockEntity) ((EntityBlock) helper.getBlockState(MIDDLE)
			.getBlock()).newBlockEntity(helper.absolutePos(MIDDLE), helper.getBlockState(MIDDLE));
		loaded.loadWithComponents(saved, helper.getLevel()
			.registryAccess());
		helper.assertTrue(loaded.runLock() == RunLock.X, "The lock should be saved");

		wrench(helper, MIDDLE, Direction.UP);
		// A client that had the lock must be told it is gone, which saying nothing would not do
		CompoundTag sent = held(helper, MIDDLE).getUpdateTag(helper.getLevel()
			.registryAccess());
		loaded.loadWithComponents(sent, helper.getLevel()
			.registryAccess());
		helper.assertTrue(loaded.runLock() == RunLock.NONE, "Unlocking should be sent");
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void aContraptionTurnsTheLockWithThePipe(GameTestHelper helper) {
		run(helper);
		wrench(helper, MIDDLE, Direction.UP);
		new StructureTransform(BlockPos.ZERO, Direction.Axis.Y, Rotation.CLOCKWISE_90, Mirror.NONE).apply(held(helper, MIDDLE));
		// The pipes have not been turned here, so the stored lock is what is read back, not the one put right from them
		helper.assertTrue("z".equals(held(helper, MIDDLE).saveWithoutMetadata(helper.getLevel()
			.registryAccess())
			.getString("RunLock")), "A quarter turn should turn the lock");
		helper.succeed();
	}

	/** A structure block, WorldEdit or a turning Sable structure turns block states and nothing else. */
	@GameTest(template = "empty")
	public static void aRunTurnedWithoutItsDataStaysLockedAlongItsRun(GameTestHelper helper) {
		run(helper);
		wrench(helper, MIDDLE, Direction.UP);
		CompoundTag saved = held(helper, MIDDLE).saveWithoutMetadata(helper.getLevel()
			.registryAccess());
		BlockState turned = helper.getBlockState(MIDDLE)
			.rotate(Rotation.CLOCKWISE_90);
		for (BlockPos pos : new BlockPos[] {MIDDLE.west(), MIDDLE, MIDDLE.east()})
			helper.setBlock(pos, Blocks.AIR);
		// Stood up along Z as a tool would: states first, no neighbour updates, then the data
		for (BlockPos pos : new BlockPos[] {MIDDLE.north(), MIDDLE, MIDDLE.south()})
			helper.getLevel()
				.setBlock(helper.absolutePos(pos), turned, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		held(helper, MIDDLE).loadWithComponents(saved, helper.getLevel()
			.registryAccess());
		assertLock(helper, MIDDLE, RunLock.Z);
		place(helper, MIDDLE.east());
		assertEnd(helper, MIDDLE, Direction.EAST, false);
		assertEnd(helper, MIDDLE, Direction.NORTH, true);
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void aBlueprintKeepsAndTurnsTheLock(GameTestHelper helper) {
		run(helper);
		wrench(helper, MIDDLE, Direction.UP);
		BlockPos at = helper.absolutePos(MIDDLE);
		String id = "create_engines:exhaust_manifold";
		Map<String, Integer> dials = BlueprintRecorder.dials(helper.getLevel(), at, id);
		helper.assertTrue(Integer.valueOf(RunLock.X.ordinal()).equals(dials.get(EngineFittings.RUN_LOCK)), "Recorded: " + dials);
		Blueprint.Part part = new Blueprint.Part(0, 0, 0, id, Map.of(), dials);
		Blueprint blueprint = new Blueprint("pipe", "test", List.of(part));
		Blueprint turned = BlueprintTurner.turn(blueprint, Rotation.CLOCKWISE_90, Mirror.NONE);
		helper.assertTrue(turned.parts()
			.get(0)
			.dials()
			.get(EngineFittings.RUN_LOCK) == RunLock.Z.ordinal(), "A turned blueprint should turn the lock");
		CompoundTag structure = BlueprintSchematic.structure(turned);
		String written = structure.getList("blocks", Tag.TAG_COMPOUND)
			.getCompound(0)
			.getCompound("nbt")
			.getString("RunLock");
		helper.assertTrue("z".equals(written), "A schematic should carry the lock, not " + written);

		BlockPos other = MIDDLE.south(2);
		helper.setBlock(other, BlueprintBuilder.stateOf(part));
		BlueprintBuilder.setDials(helper.getLevel(), helper.absolutePos(other), part);
		assertLock(helper, other, RunLock.X);
		helper.succeed();
	}

	private static BlockEntity held(GameTestHelper helper, BlockPos pos) {
		return helper.getLevel()
			.getBlockEntity(helper.absolutePos(pos));
	}

	private static RunLock locked(GameTestHelper helper, BlockPos pos) {
		return RunLock.at(helper.getLevel(), helper.absolutePos(pos));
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
		RunLock is = locked(helper, pos);
		helper.assertTrue(is == lock, "The pipe at " + pos + " should be locked " + lock + ", not " + is);
	}
}
