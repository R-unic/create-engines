package com.createengines.content.airflow;

import java.util.EnumSet;
import java.util.Set;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/**
 * A manifold a wrench has locked to the direction it runs in: other manifolds join it at the two ends of that run and
 * never at its sides, so two runs stay apart however they are built. Heads, openings and everything else still join any
 * side.
 */
public enum RunLock implements StringRepresentable {

	NONE("none", null), X("x", Direction.Axis.X), Y("y", Direction.Axis.Y), Z("z", Direction.Axis.Z);

	public static final EnumProperty<RunLock> PROPERTY = EnumProperty.create("lock", RunLock.class);

	private final String name;
	private final Direction.@Nullable Axis axis;

	RunLock(String name, Direction.@Nullable Axis axis) {
		this.name = name;
		this.axis = axis;
	}

	@Override
	public String getSerializedName() {
		return name;
	}

	/** Whether no other manifold may join on the {@code side} face. */
	public boolean shuts(Direction side) {
		return axis != null && side.getAxis() != axis;
	}

	/** The lock of a pipe turned with a structure. */
	RunLock turned(Rotation rotation) {
		if (rotation != Rotation.CLOCKWISE_90 && rotation != Rotation.COUNTERCLOCKWISE_90)
			return this;
		return this == X ? Z : this == Z ? X : this;
	}

	/**
	 * What the pipe at {@code pos} would lock to: the way it runs through other manifolds, or with none on it the way it
	 * runs at all. {@link #NONE} where it runs no single way (a bend, a cross, a pipe with no open end).
	 */
	static RunLock of(BlockGetter level, BlockPos pos, BlockState state) {
		Set<Direction> ends = EnumSet.noneOf(Direction.class);
		Set<Direction> toPipes = EnumSet.noneOf(Direction.class);
		for (Direction direction : Direction.values()) {
			if (!state.getValue(ManifoldBlock.CONNECTIONS.get(direction)))
				continue;
			ends.add(direction);
			if (level.getBlockState(pos.relative(direction))
				.getBlock() instanceof ManifoldBlock)
				toPipes.add(direction);
		}
		return along(toPipes.isEmpty() ? ends : toPipes);
	}

	/** The one axis with both its ends among {@code ends}, or the axis they are all on. */
	private static RunLock along(Set<Direction> ends) {
		RunLock through = NONE;
		int runs = 0;
		for (RunLock lock : new RunLock[] {X, Y, Z})
			if (ends.stream()
				.filter(end -> end.getAxis() == lock.axis)
				.count() == 2) {
				through = lock;
				runs++;
			}
		if (runs > 0)
			return runs == 1 ? through : NONE;
		for (RunLock lock : new RunLock[] {X, Y, Z})
			if (!ends.isEmpty() && ends.stream()
				.allMatch(end -> end.getAxis() == lock.axis))
				return lock;
		return NONE;
	}
}
