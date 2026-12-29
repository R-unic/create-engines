package com.createengines.content.radiator;

import org.jetbrains.annotations.Nullable;

import com.createengines.compat.sable.PropWash;
import com.createengines.compat.sable.SableCompat;
import com.createengines.engine.sim.Tuning;
import com.simibubi.create.content.kinetics.fan.EncasedFanBlock;
import com.simibubi.create.content.kinetics.fan.EncasedFanBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/** The air a radiator finds about it, or a packed engine about its casing: a fan or a propeller blowing, and its own speed. */
public final class AirAbout {

	/** Faster than this, blocks a second, is a teleport and not a flight. */
	private static final double TELEPORT_SPEED = 200;

	/**
	 * What blows from one side.
	 *
	 * @param rpm  the speed of the fan or propeller, 0 for none
	 * @param wash whether it is a Sable propeller's wash, not an Encased Fan
	 */
	public record Blow(double rpm, boolean wash) {
		static final Blow NONE = new Blow(0, false);
	}

	/** Where something was when last asked, for its speed. */
	private @Nullable Vec3 last;

	/** The Encased Fan or propeller blowing straight at {@code pos} from {@code side} through clear air. */
	static Blow inLine(Level level, BlockPos pos, Direction side) {
		for (int distance = 1; distance <= RadiatorBlockEntity.FAN_REACH; distance++) {
			BlockPos at = pos.relative(side, distance);
			if (!level.isLoaded(at))
				break;
			BlockState state = level.getBlockState(at);
			if (state.isAir())
				continue;
			if (state.getBlock() instanceof EncasedFanBlock
				&& state.getValue(BlockStateProperties.FACING) == side.getOpposite()
				&& level.getBlockEntity(at) instanceof EncasedFanBlockEntity fan
				&& fan.getSpeed() != 0 && fan.getAirFlowDirection() == side.getOpposite())
				return new Blow(Math.abs(fan.getSpeed()), false);
			double rpm = SableCompat.propWashRpm(level.getBlockEntity(at), side.getOpposite());
			return rpm > 0 ? new Blow(rpm, true) : Blow.NONE;
		}
		return Blow.NONE;
	}

	/**
	 * The wash of a propeller on {@code side} that is not in line with {@code pos} but whose air is as wide as to reach it (a
	 * Propeller Bearing's sails blow a disc): the propeller is up to {@link RadiatorBlockEntity#FAN_REACH} blocks off and up to
	 * {@link PropWash#MAX_SPREAD} across, and the air between it and {@code pos} must be clear. 0 with none, or without Sable.
	 */
	static double besideLine(Level level, BlockPos pos, Direction side) {
		if (!SableCompat.installed() || !Tuning.propWash)
			return 0;
		double best = 0;
		int spread = PropWash.MAX_SPREAD;
		Direction.Axis main = side.getAxis();
		Direction first = Direction.get(Direction.AxisDirection.POSITIVE,
			main == Direction.Axis.X ? Direction.Axis.Y : Direction.Axis.X);
		Direction second = Direction.get(Direction.AxisDirection.POSITIVE,
			main == Direction.Axis.Z ? Direction.Axis.Y : Direction.Axis.Z);
		// Hundreds of cells are looked at, so they are one position, moved
		BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
		for (int distance = 1; distance <= RadiatorBlockEntity.FAN_REACH; distance++) {
			BlockPos column = pos.relative(side, distance);
			if (!level.isLoaded(column))
				break;
			for (int a = -spread; a <= spread; a++)
				for (int b = -spread; b <= spread; b++) {
					if (a == 0 && b == 0)
						continue;
					at.set(column)
						.move(first, a)
						.move(second, b);
					if (!level.isLoaded(at) || !level.getBlockState(at)
						.hasBlockEntity())
						continue;
					BlockEntity entity = level.getBlockEntity(at);
					double rpm = SableCompat.propWashRpm(entity, side.getOpposite());
					if (rpm > best && PropWash.reaches(a, b, SableCompat.propWashRadius(entity)))
						best = rpm;
				}
			// Everything straight out from here to the propeller's distance has to be clear, so the first block ends it
			if (!level.getBlockState(column)
				.isAir())
				break;
		}
		return best;
	}

	/** The strongest fan or propeller that reaches {@code pos} from {@code side}, RPM; 0 with none. */
	public static double blowingFrom(Level level, BlockPos pos, Direction side) {
		return Math.max(inLine(level, pos, side).rpm(), besideLine(level, pos, side));
	}

	/**
	 * How fast a moving structure has carried {@code pos} since the last call, {@code ticks} ago, blocks a second; 0 off one.
	 */
	public double speed(Level level, BlockPos pos, int ticks) {
		if (!SableCompat.onStructure(level, pos)) {
			last = null;
			return 0;
		}
		Vec3 now = SableCompat.worldPosition(level, pos);
		Vec3 before = last;
		last = now;
		if (before == null || ticks <= 0)
			return 0;
		double moved = now.distanceTo(before) * 20 / ticks;
		return moved > TELEPORT_SPEED ? 0 : moved;
	}
}
