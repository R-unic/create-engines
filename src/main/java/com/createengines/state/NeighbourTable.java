package com.createengines.state;

import java.util.Collection;
import java.util.Map;
import java.util.Set;

import com.google.common.collect.ImmutableTable;
import com.google.common.collect.Table;

import net.minecraft.world.level.block.state.properties.Property;

/**
 * One block state's table of neighbouring states, read out of the block's {@link StateGrid} instead of stored: the state
 * holds only where it stands. {@link #get} is all the game asks of it. The other reads spell the table out afresh, for
 * another mod that looks, and it cannot be written.
 */
final class NeighbourTable<S> implements Table<Property<?>, Comparable<?>, S> {

	private final StateGrid<Property<?>, S> grid;
	private final int index;

	NeighbourTable(StateGrid<Property<?>, S> grid, int index) {
		this.grid = grid;
		this.index = index;
	}

	@Override
	public S get(Object property, Object value) {
		return grid.neighbour(index, property, value);
	}

	private Table<Property<?>, Comparable<?>, S> spelled() {
		ImmutableTable.Builder<Property<?>, Comparable<?>, S> table = ImmutableTable.builder();
		for (Property<?> property : grid.keys())
			for (Object value : grid.values(property)) {
				S neighbour = grid.neighbour(index, property, value);
				if (neighbour != null)
					table.put(property, (Comparable<?>) value, neighbour);
			}
		return table.build();
	}

	@Override
	public boolean contains(Object property, Object value) {
		return get(property, value) != null;
	}

	@Override
	public boolean containsRow(Object property) {
		return spelled().containsRow(property);
	}

	@Override
	public boolean containsColumn(Object value) {
		return spelled().containsColumn(value);
	}

	@Override
	public boolean containsValue(Object state) {
		return spelled().containsValue(state);
	}

	@Override
	public boolean isEmpty() {
		return spelled().isEmpty();
	}

	@Override
	public int size() {
		return spelled().size();
	}

	@Override
	public Map<Comparable<?>, S> row(Property<?> property) {
		return spelled().row(property);
	}

	@Override
	public Map<Property<?>, S> column(Comparable<?> value) {
		return spelled().column(value);
	}

	@Override
	public Set<Cell<Property<?>, Comparable<?>, S>> cellSet() {
		return spelled().cellSet();
	}

	@Override
	public Set<Property<?>> rowKeySet() {
		return spelled().rowKeySet();
	}

	@Override
	public Set<Comparable<?>> columnKeySet() {
		return spelled().columnKeySet();
	}

	@Override
	public Collection<S> values() {
		return spelled().values();
	}

	@Override
	public Map<Property<?>, Map<Comparable<?>, S>> rowMap() {
		return spelled().rowMap();
	}

	@Override
	public Map<Comparable<?>, Map<Property<?>, S>> columnMap() {
		return spelled().columnMap();
	}

	@Override
	public boolean equals(Object other) {
		return other == this || other instanceof Table<?, ?, ?> table && cellSet().equals(table.cellSet());
	}

	@Override
	public int hashCode() {
		return cellSet().hashCode();
	}

	@Override
	public String toString() {
		return spelled().toString();
	}

	@Override
	public S put(Property<?> property, Comparable<?> value, S state) {
		throw new UnsupportedOperationException();
	}

	@Override
	public void putAll(Table<? extends Property<?>, ? extends Comparable<?>, ? extends S> table) {
		throw new UnsupportedOperationException();
	}

	@Override
	public S remove(Object property, Object value) {
		throw new UnsupportedOperationException();
	}

	@Override
	public void clear() {
		throw new UnsupportedOperationException();
	}
}
