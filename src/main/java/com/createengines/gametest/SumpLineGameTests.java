package com.createengines.gametest;

import static com.createengines.gametest.EngineRigs.*;

import java.util.List;

import com.createengines.CreateEngines;
import com.createengines.content.sump.SumpBlockEntity;
import com.createengines.content.sump.SumpJoin;
import com.createengines.content.sump.SumpLine;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEFluids;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Oil sumps set end to end: how they join, and that a line's tanks are one. */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class SumpLineGameTests {

	private static final BlockPos FIRST = new BlockPos(1, 1, 1);

	/** Three pans in a row join end to end; a fourth beside the row stays out of it, and breaking one splits it. */
	@GameTest(template = "empty")
	public static void pansInARowJoinAndSplit(GameTestHelper helper) {
		for (int i = 0; i < 3; i++)
			place(helper, FIRST.east(i));
		assertJoins(helper, FIRST, "e");
		assertJoins(helper, FIRST.east(), "ew");
		assertJoins(helper, FIRST.east(2), "w");

		place(helper, FIRST.south());
		assertJoins(helper, FIRST.south(), "");
		assertJoins(helper, FIRST, "e");
		place(helper, FIRST.south().east());
		assertJoins(helper, FIRST.south(), "e");
		assertJoins(helper, FIRST.south().east(), "w");
		assertJoins(helper, FIRST.east(), "ew");

		helper.setBlock(FIRST.east(), Blocks.AIR.defaultBlockState());
		assertJoins(helper, FIRST, "");
		assertJoins(helper, FIRST.east(2), "");

		BlockState turned = CEBlocks.SUMP.getDefaultState()
			.setValue(SumpJoin.EAST, true)
			.rotate(Rotation.CLOCKWISE_90);
		helper.assertTrue(turned.getValue(SumpJoin.SOUTH) && !turned.getValue(SumpJoin.EAST),
			"A turned pan keeps its join on the side that was turned there");
		helper.succeed();
	}

	/**
	 * A pan set with joins it has nothing for (a part of a schematic) keeps them until a neighbour changes, and a line
	 * whose end pan carries such a join still levels.
	 */
	@GameTest(template = "empty")
	public static void aPanKeepsTheJoinsItIsSetWith(GameTestHelper helper) {
		helper.setBlock(FIRST.east(), CEBlocks.SUMP.getDefaultState()
			.setValue(SumpJoin.WEST, true)
			.setValue(SumpJoin.EAST, true));
		assertJoins(helper, FIRST.east(), "ew");
		place(helper, FIRST.east(2));
		assertJoins(helper, FIRST.east(2), "w");
		pan(helper, FIRST.east(2)).tank()
			.fill(oil(600), FluidAction.EXECUTE);
		helper.runAfterDelay(3, () -> {
			helper.assertTrue(amount(helper, FIRST.east(), SumpLine.OIL) == 300, "The two pans level");
			helper.succeed();
		});
	}

	/** A line is filled, read and drained as one tank, stands at one level, and a pan broken out takes its share. */
	@GameTest(template = "empty")
	public static void aLineOfPansSharesItsTanks(GameTestHelper helper) {
		for (int i = 0; i < 3; i++)
			place(helper, FIRST.east(i));
		IFluidHandler end = helper.getLevel()
			.getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(FIRST.east(2)), null);
		helper.assertTrue(end.getTankCapacity(0) == 3 * SumpBlockEntity.CAPACITY, "Three pans hold three pans of oil");
		helper.assertTrue(end.fill(oil(1200), FluidAction.SIMULATE) == 1200, "The line has room for more than one pan");
		helper.assertTrue(end.fill(oil(1200), FluidAction.EXECUTE) == 1200, "The line takes it");
		for (int i = 0; i < 3; i++)
			helper.assertTrue(amount(helper, FIRST.east(i), SumpLine.OIL) == 400, "Every pan stands at one level");
		helper.assertTrue(end.getFluidInTank(0)
			.getAmount() == 1200, "Any pan answers for the whole line");
		helper.assertTrue(end.fill(new FluidStack(CEFluids.PLANT_OIL.get()
			.getSource(), 100), FluidAction.EXECUTE) == 0, "A line holds one oil, like one tank");

		BlockState state = helper.getBlockState(FIRST);
		int signal = state.getAnalogOutputSignal(helper.getLevel(), helper.absolutePos(FIRST));
		helper.assertTrue(signal == com.createengines.engine.sim.TankSignal.of(1200, 3000),
			"A comparator reads the line, got " + signal);

		pan(helper, FIRST).usedTank()
			.fill(new FluidStack(CEFluids.USED_OIL.get()
				.getSource(), 90), FluidAction.EXECUTE);
		helper.runAfterDelay(3, () -> {
			for (int i = 0; i < 3; i++)
				helper.assertTrue(amount(helper, FIRST.east(i), SumpLine.USED) == 30, "A line levels itself");
			helper.assertTrue(end.drain(75, FluidAction.EXECUTE)
				.getAmount() == 75, "Used oil comes out of every pan");
			helper.assertTrue(end.getFluidInTank(1)
				.getAmount() == 15, "The rest stays");
			helper.setBlock(FIRST.east(2), Blocks.AIR.defaultBlockState());
			helper.assertTrue(amount(helper, FIRST, SumpLine.OIL) + amount(helper, FIRST.east(), SumpLine.OIL) == 800,
				"The pans left keep their shares");
			helper.succeed();
		});
	}

	/** A pan saved before pans joined looks for its line when it is loaded, and keeps what it held. */
	@GameTest(template = "empty")
	public static void anOldSaveOfPansJoinsOnLoading(GameTestHelper helper) {
		for (int i = 0; i < 2; i++)
			place(helper, FIRST.east(i));
		for (int i = 0; i < 2; i++)
			helper.getLevel()
				.setBlock(helper.absolutePos(FIRST.east(i)), CEBlocks.SUMP.getDefaultState(),
					Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		assertJoins(helper, FIRST, "");
		SumpBlockEntity pan = pan(helper, FIRST);
		var registries = helper.getLevel()
			.registryAccess();
		CompoundTag saved = pan.saveWithFullMetadata(registries);
		helper.assertTrue(saved.getBoolean("Lined"), "A new pan has nothing to look for");
		saved.remove("Lined");
		pan.loadWithComponents(saved, registries);
		pan.initialize();
		assertJoins(helper, FIRST, "e");
		assertJoins(helper, FIRST.east(), "w");
		helper.succeed();
	}

	/** A line stops at its longest, and the next pan starts a line of its own. */
	@GameTest(template = "empty_large")
	public static void aLineOfPansHasALongestLength(GameTestHelper helper) {
		for (int i = 0; i < SumpJoin.MAX_LENGTH + 2; i++)
			place(helper, FIRST.east(i));
		assertJoins(helper, FIRST.east(SumpJoin.MAX_LENGTH - 1), "w");
		assertJoins(helper, FIRST.east(SumpJoin.MAX_LENGTH), "e");
		helper.assertTrue(SumpLine.of(pan(helper, FIRST))
			.size() == SumpJoin.MAX_LENGTH, "The first line is full");
		helper.succeed();
	}

	/** One pan against the engine puts the whole line on it, so oil piped into the far end reaches it. */
	@GameTest(template = "empty")
	public static void anEngineUsesTheWholeLine(GameTestHelper helper) {
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true, false);
		BlockPos touching = new BlockPos(3, 1, 2);
		for (int i = 0; i < 3; i++)
			place(helper, touching.south(i));
		pan(helper, touching.south(2)).fluidCapability()
			.fill(oil(900), FluidAction.EXECUTE);
		helper.succeedWhen(() -> {
			for (int i = 0; i < 3; i++)
				helper.assertTrue(pan(helper, touching.south(i)).onEngine(), "Every pan of the line is on the engine");
			helper.assertTrue(summary(helper).state()
				.turning(), "The engine should be turning");
		});
	}

	private static void place(GameTestHelper helper, BlockPos at) {
		helper.setBlock(at, CEBlocks.SUMP.getDefaultState());
	}

	private static SumpBlockEntity pan(GameTestHelper helper, BlockPos at) {
		return helper.getBlockEntity(at);
	}

	private static int amount(GameTestHelper helper, BlockPos at, int kind) {
		return SumpLine.tank(pan(helper, at), kind)
			.getFluidAmount();
	}

	private static FluidStack oil(int amount) {
		return new FluidStack(CEFluids.ENGINE_OIL.get()
			.getSource(), amount);
	}

	/** That the pan at {@code at} is joined on exactly the sides named, by their first letters. */
	private static void assertJoins(GameTestHelper helper, BlockPos at, String sides) {
		BlockState state = helper.getBlockState(at);
		for (Direction side : List.of(Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST))
			helper.assertTrue(SumpJoin.joined(state, side) == sides.contains(side.getSerializedName()
				.substring(0, 1)), "The pan at " + at + " should be joined on '" + sides + "', is " + state);
	}
}
