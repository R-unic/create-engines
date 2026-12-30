package com.createengines.content.sump;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * How oil sumps in a row join into one long pan. A pan joins the pans at its two ends along one horizontal axis, never round
 * a corner, so two rows side by side stay two lines. A line is at most {@link #MAX_LENGTH} pans long. The joins are kept in
 * the blockstate, one flag to a side, which is what draws the model.
 */
public final class SumpJoin {

	/** The most pans in one line, so that walking a line stays cheap. */
	public static final int MAX_LENGTH = 16;

	public static final BooleanProperty NORTH = BlockStateProperties.NORTH;
	public static final BooleanProperty EAST = BlockStateProperties.EAST;
	public static final BooleanProperty SOUTH = BlockStateProperties.SOUTH;
	public static final BooleanProperty WEST = BlockStateProperties.WEST;

	private SumpJoin() {
	}

	/** The flag for a horizontal {@code side}. */
	public static BooleanProperty flag(Direction side) {
		return switch (side) {
			case NORTH -> NORTH;
			case EAST -> EAST;
			case SOUTH -> SOUTH;
			case WEST -> WEST;
			default -> throw new IllegalArgumentException("A sump only joins sideways, not " + side);
		};
	}

	/** Whether {@code state} is a sump joined on {@code side}. */
	public static boolean joined(BlockState state, Direction side) {
		return state.getBlock() instanceof SumpBlock && state.getValue(flag(side));
	}

	/** The axis of the line a sump's state is part of, or null for a pan on its own. */
	public static Direction.@Nullable Axis axis(BlockState state) {
		if (joined(state, Direction.WEST) || joined(state, Direction.EAST))
			return Direction.Axis.X;
		return joined(state, Direction.NORTH) || joined(state, Direction.SOUTH) ? Direction.Axis.Z : null;
	}

	/** The end of {@code axis} a line is counted from: west or north. */
	public static Direction start(Direction.Axis axis) {
		return axis == Direction.Axis.X ? Direction.WEST : Direction.NORTH;
	}

	/**
	 * The state a pan at {@code pos} should have: joined along the axis it already uses, else the {@code preferred} one (the
	 * face it was placed against), else whichever has a pan to join. A neighbour that is in a line the other way is left
	 * alone, and so is one that would make the line too long. A side whose neighbour is not loaded keeps what it had.
	 */
	public static BlockState connect(Function<BlockPos, BlockState> world, Predicate<BlockPos> loaded, BlockPos pos,
		BlockState state, Direction.@Nullable Axis preferred) {
		List<Direction.Axis> order = new ArrayList<>();
		for (Direction.Axis axis : new Direction.Axis[] {axis(state), preferred, Direction.Axis.X, Direction.Axis.Z})
			if (axis != null && axis != Direction.Axis.Y && !order.contains(axis))
				order.add(axis);
		for (Direction.Axis axis : order) {
			BlockState next = along(world, loaded, pos, state, axis);
			if (axis(next) != null)
				return next;
		}
		return along(world, loaded, pos, state, order.get(0));
	}

	/** The state with the pans at the ends along {@code axis} joined, and nothing the other way. */
	private static BlockState along(Function<BlockPos, BlockState> world, Predicate<BlockPos> loaded, BlockPos pos,
		BlockState state, Direction.Axis axis) {
		BlockState result = state.setValue(NORTH, false)
			.setValue(EAST, false)
			.setValue(SOUTH, false)
			.setValue(WEST, false);
		int length = 1;
		Direction start = start(axis);
		for (Direction side : new Direction[] {start, start.getOpposite()}) {
			BlockPos beside = pos.relative(side);
			if (!loaded.test(beside)) {
				result = result.setValue(flag(side), state.getValue(flag(side)));
				continue;
			}
			BlockState neighbour = world.apply(beside);
			if (!(neighbour.getBlock() instanceof SumpBlock))
				continue;
			Direction.Axis theirs = axis(neighbour);
			if (theirs != null && theirs != axis)
				continue;
			int beyond = 1 + count(world, loaded, beside, side);
			if (length + beyond > MAX_LENGTH)
				continue;
			length += beyond;
			result = result.setValue(flag(side), true);
		}
		return result;
	}

	/** How many pans are joined on from the one at {@code pos}, going {@code side}. */
	private static int count(Function<BlockPos, BlockState> world, Predicate<BlockPos> loaded, BlockPos pos, Direction side) {
		int count = 0;
		BlockPos at = pos;
		while (count < MAX_LENGTH && joined(world.apply(at), side)) {
			BlockPos next = at.relative(side);
			if (!loaded.test(next) || !joined(world.apply(next), side.getOpposite()))
				break;
			at = next;
			count++;
		}
		return count;
	}

	/**
	 * Every pan of the line the one at {@code pos} is in, from its west or north end. Two pans are in one line only when each
	 * is joined towards the other. {@code world} gives air for what is not loaded.
	 */
	public static List<BlockPos> line(Function<BlockPos, BlockState> world, BlockPos pos) {
		Direction.Axis axis = axis(world.apply(pos));
		if (axis == null)
			return List.of(pos);
		Direction start = start(axis);
		BlockPos first = pos;
		for (int i = 1; i < MAX_LENGTH && linked(world, first, start); i++)
			first = first.relative(start);
		List<BlockPos> line = new ArrayList<>();
		line.add(first);
		for (BlockPos at = first; line.size() < MAX_LENGTH && linked(world, at, start.getOpposite()); ) {
			at = at.relative(start.getOpposite());
			line.add(at);
		}
		return line;
	}

	/** A pan an engine touches brings its whole line, whose tanks are one with it: adds each new one to both sets. */
	public static void addLine(Function<BlockPos, BlockState> world, BlockPos pos, Set<BlockPos> sumps, Set<BlockPos> members) {
		for (BlockPos pan : line(world, pos))
			if (sumps.add(pan.immutable()))
				members.add(pan.immutable());
	}

	/** Whether the pan at {@code pos} and the one on its {@code side} are each joined towards the other. */
	public static boolean linked(Function<BlockPos, BlockState> world, BlockPos pos, Direction side) {
		return joined(world.apply(pos), side) && joined(world.apply(pos.relative(side)), side.getOpposite());
	}
}
