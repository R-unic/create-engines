package com.createengines.state;

import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The states of one block as a grid with an axis for each property, so the state that differs from another in one value is
 * a fixed step away from it. One grid serves all the block's states. Pure Java, so it is tested.
 *
 * @param <K> what names an axis (a block state property)
 * @param <S> a state
 */
final class StateGrid<K, S> {

	/** How far apart two states one value apart are, and where each value stands on the axis. */
	private record Axis(int stride, Map<Object, Integer> ordinals) {
	}

	private final Map<K, Axis> axes = new HashMap<>();
	private final Object[] states;

	/**
	 * @param values every axis with its values
	 * @param states every state, under the values it has
	 */
	StateGrid(Map<K, ? extends Collection<?>> values, Map<? extends Map<K, ?>, S> states) {
		int size = 1;
		for (Map.Entry<K, ? extends Collection<?>> axis : values.entrySet()) {
			Map<Object, Integer> ordinals = new LinkedHashMap<>();
			for (Object value : axis.getValue())
				ordinals.put(value, ordinals.size());
			axes.put(axis.getKey(), new Axis(size, ordinals));
			size = Math.multiplyExact(size, ordinals.size());
		}
		if (size != states.size())
			throw new IllegalArgumentException(states.size() + " states do not fill a grid of " + size);
		this.states = new Object[size];
		for (Map.Entry<? extends Map<K, ?>, S> state : states.entrySet())
			this.states[indexOf(state.getKey())] = state.getValue();
	}

	/** Where the state with these values stands. */
	int indexOf(Map<K, ?> own) {
		int index = 0;
		for (Map.Entry<K, Axis> axis : axes.entrySet())
			index += axis.getValue().stride * axis.getValue().ordinals.get(own.get(axis.getKey()));
		return index;
	}

	/**
	 * The state that differs from the one at {@code from} only in having {@code value} on {@code key}, or null where there
	 * is none: no such axis, no such value on it, or the value the state already has.
	 */
	@SuppressWarnings("unchecked")
	S neighbour(int from, Object key, Object value) {
		Axis axis = axes.get(key);
		if (axis == null)
			return null;
		Integer wanted = axis.ordinals.get(value);
		if (wanted == null)
			return null;
		int held = from / axis.stride % axis.ordinals.size();
		return held == wanted ? null : (S) states[from + (wanted - held) * axis.stride];
	}

	/** The axes, in no particular order. */
	Collection<K> keys() {
		return axes.keySet();
	}

	/** The values of one axis, in order. */
	List<Object> values(K key) {
		return List.copyOf(axes.get(key).ordinals.keySet());
	}
}
