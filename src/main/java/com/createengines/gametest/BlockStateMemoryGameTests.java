package com.createengines.gametest;

import java.lang.reflect.Field;
import java.util.Map;

import com.createengines.CreateEngines;
import com.createengines.registry.CEBlocks;
import com.google.common.collect.Table;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateHolder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Property;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The mod's block states keep a small table of neighbouring states, and it answers as vanilla's did. */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class BlockStateMemoryGameTests {

	private static boolean ours(Block block) {
		return CreateEngines.MOD_ID.equals(BuiltInRegistries.BLOCK.getKey(block)
			.getNamespace());
	}

	/** Every value of every property of every state of the mod's blocks leads to the state with just that changed. */
	@GameTest(template = "empty")
	public static void everyBlockStateLeadsToItsNeighbours(GameTestHelper helper) {
		int checked = 0;
		for (Block block : BuiltInRegistries.BLOCK) {
			if (!ours(block))
				continue;
			for (BlockState state : block.getStateDefinition()
				.getPossibleStates()) {
				Map<Property<?>, Comparable<?>> own = state.getValues();
				for (Property<?> property : own.keySet())
					checked += checkProperty(state, property);
			}
		}
		helper.assertTrue(checked > 100_000, "Only " + checked + " neighbours checked");
		BlockState any = CEBlocks.CRANKSHAFT.getDefaultState();
		boolean refused = false;
		try {
			any.setValue(BlockStateProperties.WATERLOGGED, true);
		} catch (IllegalArgumentException e) {
			refused = true;
		}
		helper.assertTrue(refused, "A property the block does not have was accepted");
		helper.succeed();
	}

	private static <T extends Comparable<T>> int checkProperty(BlockState state, Property<T> property) {
		int checked = 0;
		for (T value : property.getPossibleValues()) {
			BlockState next = state.setValue(property, value);
			if (next.getBlock() != state.getBlock() || !next.getValue(property)
				.equals(value))
				throw new GameTestAssertException(state + ", " + property.getName() + " to " + value + " gave " + next);
			for (Property<?> other : state.getProperties())
				if (other != property && !next.getValue(other)
					.equals(state.getValue(other)))
					throw new GameTestAssertException(state + ", " + property.getName() + " to " + value + " moved " + other);
			checked++;
		}
		return checked;
	}

	/** The saving is there: the mixin found its target. With FerriteCore it stands aside and there is nothing to see. */
	@GameTest(template = "empty")
	public static void blockStatesKeepTheSmallTable(GameTestHelper helper) {
		if (ModList.get()
			.isLoaded("ferritecore")) {
			helper.succeed();
			return;
		}
		Field neighbours = neighbourField();
		int small = 0;
		for (Block block : BuiltInRegistries.BLOCK) {
			// A fluid block of vanilla's own class keeps vanilla's table: sixteen states, not worth reaching for
			if (!ours(block) || !block.getClass()
				.getName()
				.startsWith("com.createengines."))
				continue;
			for (BlockState state : block.getStateDefinition()
				.getPossibleStates()) {
				if (state.getProperties()
					.isEmpty())
					continue;
				Object table = read(neighbours, state);
				if (!table.getClass()
					.getName()
					.equals("com.createengines.state.NeighbourTable"))
					throw new GameTestAssertException(state + " keeps " + table.getClass()
						.getName());
				small++;
			}
		}
		helper.assertTrue(small > 50_000, "Only " + small + " states keep the small table");
		helper.succeed();
	}

	/** Found by type, as its name is not the same on every loader. */
	private static Field neighbourField() {
		for (Field field : StateHolder.class.getDeclaredFields())
			if (field.getType() == Table.class) {
				field.setAccessible(true);
				return field;
			}
		throw new GameTestAssertException("No table of neighbouring states in a state");
	}

	private static Object read(Field field, Object holder) {
		try {
			return field.get(holder);
		} catch (IllegalAccessException e) {
			throw new IllegalStateException(e);
		}
	}
}
