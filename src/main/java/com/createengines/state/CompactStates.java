package com.createengines.state;

import java.lang.ref.WeakReference;
import java.util.LinkedHashMap;
import java.util.Map;

import com.google.common.collect.Table;

import net.minecraft.world.level.block.state.properties.Property;

/**
 * Heap saving for this mod's block states. Vanilla gives every state a table of its own, with its own key maps, of the
 * states one value away from it: about 99 MB over the mod's 53,000 states, most of it the pipes, cylinders and rotor
 * housing. Each is replaced, as soon as it is built, by a {@link NeighbourTable} that reads the same answers from one grid
 * per block. No state, property or saved value changes. Only this mod's blocks are touched, and nothing at all with
 * FerriteCore installed, which does this for every block (see {@code MixinGate}).
 */
public final class CompactStates {

	private static final String OURS = "com.createengines.";

	/** The grid of the block whose states are being built: a state definition fills all its states one after another. */
	private record Last(WeakReference<Map<?, ?>> states, StateGrid<Property<?>, ?> grid) {
	}

	private static final ThreadLocal<Last> LAST = new ThreadLocal<>();

	private CompactStates() {
	}

	/**
	 * The table a state is to keep.
	 *
	 * @param owner   the block or fluid the state is of
	 * @param own     the state's values
	 * @param states  every state of the owner, under its values
	 * @param vanilla the table vanilla has just built, returned unchanged for anything that is not ours
	 */
	public static <S> Table<Property<?>, Comparable<?>, S> compact(Object owner, Map<Property<?>, Comparable<?>> own,
		Map<Map<Property<?>, Comparable<?>>, S> states, Table<Property<?>, Comparable<?>, S> vanilla) {
		if (vanilla == null || vanilla.isEmpty() || !owner.getClass()
			.getName()
			.startsWith(OURS))
			return vanilla;
		StateGrid<Property<?>, S> grid = grid(own, states);
		return new NeighbourTable<>(grid, grid.indexOf(own));
	}

	@SuppressWarnings("unchecked")
	private static <S> StateGrid<Property<?>, S> grid(Map<Property<?>, Comparable<?>> own,
		Map<Map<Property<?>, Comparable<?>>, S> states) {
		Last last = LAST.get();
		if (last != null && last.states.get() == states)
			return (StateGrid<Property<?>, S>) last.grid;
		Map<Property<?>, java.util.Collection<?>> values = new LinkedHashMap<>();
		for (Property<?> property : own.keySet())
			values.put(property, property.getPossibleValues());
		StateGrid<Property<?>, S> grid = new StateGrid<>(values, states);
		LAST.set(new Last(new WeakReference<>(states), grid));
		return grid;
	}
}
