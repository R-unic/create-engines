package com.createengines.gametest;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A Bits 'n' Bobs chain between two cogwheels, put on as that mod's placing packet does it, through reflection so that the
 * tests compile without the mod. Its 1.20.1 build is an older line with its own chain code, where the chain replaces the two
 * cogwheels with chain blocks.
 */
final class BitsChain {

	private static final String PACKAGE = "com.kipti.bnb.content.kinetics.cogwheel_chain.";
	private static final String PACKAGE_1201 = "com.kipti.bnb.content.cogwheel_chain.";

	private BitsChain() {
	}

	/** A chain loop round the small cogwheels at {@code first} and {@code second} of the test area, which turn about X. */
	static void place(GameTestHelper helper, BlockPos first, BlockPos second) {
		try {
			Level level = helper.getLevel();
			BlockPos a = helper.absolutePos(first);
			BlockPos b = helper.absolutePos(second);
			if (old()) {
				placeOld(level, a, b);
				return;
			}
			Class<?> placing = Class.forName(PACKAGE + "graph.PlacingCogwheelChain");
			Class<?> type = Class.forName(PACKAGE + "types.CogwheelChainType");
			Object chainType = ((java.util.function.Supplier<?>) Class.forName(PACKAGE + "types.BnbCogwheelChainTypes")
				.getField("CHAIN")
				.get(null)).get();
			Object loop = placing.getConstructor(BlockPos.class, Direction.Axis.class, boolean.class, boolean.class)
				.newInstance(a, Direction.Axis.X, false, false);
			placing.getMethod("tryAddNode", BlockPos.class, BlockState.class, type)
				.invoke(loop, b, level.getBlockState(b), chainType);
			placing.getMethod("tryCompleteLoop")
				.invoke(loop);
			List<?> path = (List<?>) Class.forName(PACKAGE + "graph.CogwheelChainPathfinder")
				.getMethod("buildChainPath", placing)
				.invoke(null, loop);
			Class<?> chain = Class.forName(PACKAGE + "graph.CogwheelChain");
			Object made = chain.getConstructor(List.class, type, Item.class)
				.newInstance(path, chainType, Items.CHAIN);
			chain.getMethod("placeInLevel", Level.class, placing, boolean.class)
				.invoke(made, level, loop, true);
		} catch (ReflectiveOperationException e) {
			throw new AssertionError("Bits 'n' Bobs would not place a chain", e);
		}
	}

	private static boolean old() {
		try {
			Class.forName(PACKAGE + "types.BnbCogwheelChainTypes");
			return false;
		} catch (ClassNotFoundException e) {
			return true;
		}
	}

	private static void placeOld(Level level, BlockPos a, BlockPos b) throws ReflectiveOperationException {
		Class<?> placing = Class.forName(PACKAGE_1201 + "graph.PlacingCogwheelChain");
		Object loop = placing.getConstructor(BlockPos.class, Direction.Axis.class, boolean.class, boolean.class)
			.newInstance(a, Direction.Axis.X, false, false);
		placing.getMethod("tryAddNode", BlockPos.class, BlockState.class)
			.invoke(loop, b, level.getBlockState(b));
		placing.getMethod("canBuildChainIfLooping")
			.invoke(loop);
		List<?> path = (List<?>) Class.forName(PACKAGE_1201 + "graph.CogwheelChainPathfinder")
			.getMethod("buildChainPath", placing)
			.invoke(null, loop);
		Class<?> chain = Class.forName(PACKAGE_1201 + "graph.CogwheelChain");
		chain.getMethod("placeInLevel", Level.class, placing)
			.invoke(chain.getConstructor(List.class)
				.newInstance(path), level, loop);
	}

	/** Whether the cogwheel at {@code at} still holds a chain, as its saved data says. */
	static boolean kept(GameTestHelper helper, BlockPos at) {
		var entity = helper.getLevel()
			.getBlockEntity(helper.absolutePos(at));
		return entity != null && entity.saveWithoutMetadata(helper.getLevel()
			.registryAccess())
			.toString()
			.contains("Chain");
	}
}
