package com.createengines.compat.pipesnphysics;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Queue;
import java.util.Set;

import com.simibubi.create.content.fluids.FluidPropagator;
import com.simibubi.create.content.fluids.FluidTransportBehaviour;
import com.simibubi.create.content.fluids.PipeConnection;
import com.simibubi.create.content.fluids.pipes.valve.FluidValveBlock;
import com.simibubi.create.content.fluids.pump.PumpBlock;
import com.simibubi.create.content.fluids.pump.PumpBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Whether a running pump is sucking on the pipes at one face of a block. A pump pulls through its back whichever way it spins,
 * so the Mechanical Pumps wanted are those whose back is towards the block along the line; another mod's pump is found by the
 * suction it puts on the line. Only loaded blocks are read.
 */
public final class PumpedLine {

	/** Blocks of line followed before giving up: well past a pump's reach, and it bounds what one question costs. */
	private static final int LIMIT = 128;

	private PumpedLine() {}

	/** A block of the line and the way the walk was going when it got there. */
	private record Step(BlockPos pos, Direction going) {}

	/** Whether a pipe, or a pump, joins any face of the block at {@code pos} but its underside. */
	public static boolean pipedBeside(Level level, BlockPos pos) {
		for (Direction side : Direction.values()) {
			BlockPos beside = pos.relative(side);
			if (side == Direction.DOWN || !level.isLoaded(beside))
				continue;
			FluidTransportBehaviour pipe = FluidPropagator.getPipe(level, beside);
			if (pipe != null && pipe.canHaveFlowToward(level.getBlockState(beside), side.getOpposite()))
				return true;
		}
		return false;
	}

	public static boolean sucksFrom(Level level, BlockPos from, Direction side) {
		Queue<Step> open = new ArrayDeque<>();
		Set<BlockPos> seen = new HashSet<>();
		seen.add(from);
		seen.add(from.relative(side));
		open.add(new Step(from.relative(side), side));
		while (!open.isEmpty() && seen.size() <= LIMIT) {
			Step step = open.remove();
			if (!level.isLoaded(step.pos()))
				continue;
			BlockState state = level.getBlockState(step.pos());
			if (level.getBlockEntity(step.pos()) instanceof PumpBlockEntity pump) {
				// The line beyond a pump is another line
				if (pump.getSpeed() != 0 && state.getValue(PumpBlock.FACING) == step.going())
					return true;
				continue;
			}
			FluidTransportBehaviour pipe = FluidPropagator.getPipe(level, step.pos());
			Direction back = step.going()
				.getOpposite();
			if (pipe == null || !pipe.canHaveFlowToward(state, back)
				|| state.getBlock() instanceof FluidValveBlock && !state.getValue(FluidValveBlock.ENABLED))
				continue;
			// A pump that is not Create's (Power Grid's electric one) is known by what it writes on the line: pressure inwards
			PipeConnection entry = pipe.getConnection(back);
			if (entry != null && entry.getPressure()
				.getFirst() > 0)
				return true;
			for (Direction next : FluidPropagator.getPipeConnections(state, pipe))
				if (next != back && seen.add(step.pos()
					.relative(next)))
					open.add(new Step(step.pos()
						.relative(next), next));
		}
		return false;
	}
}
