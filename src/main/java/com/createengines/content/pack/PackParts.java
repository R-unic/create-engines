package com.createengines.content.pack;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.ToDoubleFunction;

import com.createengines.content.alternator.AlternatorBlockEntity;
import com.createengines.content.battery.BatteryBlockEntity;
import com.createengines.content.blackbox.BlackBoxBlockEntity;
import com.createengines.content.radiator.RadiatorBlockEntity;
import com.simibubi.create.content.kinetics.fan.EncasedFanBlockEntity;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * The parts of a design that do something of their own each tick, which no server gives a design level: the radiators, batteries
 * and Black Boxes tick, the alternators work, and what the alternators and fans take from the shaft is added up. A radiator
 * with a clear line out of the design also has the air outside the pack.
 */
final class PackParts {

	/** A radiator and the faces of the design it sees out of. */
	private record Cooler(RadiatorBlockEntity radiator, Set<Direction> open) {
	}

	private final List<AlternatorBlockEntity> alternators = new ArrayList<>();
	private final List<EncasedFanBlockEntity> fans = new ArrayList<>();
	private final List<SmartBlockEntity> ticked = new ArrayList<>();
	private final List<Cooler> coolers = new ArrayList<>();

	PackParts(Level design, List<BlockPos> blocks) {
		for (BlockPos pos : blocks) {
			BlockEntity part = design.getBlockEntity(pos);
			if (part instanceof AlternatorBlockEntity alternator)
				alternators.add(alternator);
			else if (part instanceof EncasedFanBlockEntity fan)
				fans.add(fan);
			else if (part instanceof BatteryBlockEntity battery)
				ticked.add(battery);
			else if (part instanceof BlackBoxBlockEntity box)
				ticked.add(box);
			else if (part instanceof RadiatorBlockEntity radiator) {
				ticked.add(radiator);
				coolers.add(new Cooler(radiator, open(design, blocks, pos)));
			}
		}
	}

	/** The sides on which there is only air from {@code pos} to the edge of the design. */
	private static Set<Direction> open(Level design, List<BlockPos> blocks, BlockPos pos) {
		Set<Direction> open = EnumSet.noneOf(Direction.class);
		for (Direction side : Direction.values()) {
			// How far the design reaches beyond the block on this side
			int reach = 0;
			for (BlockPos other : blocks)
				reach = Math.max(reach, (other.get(side.getAxis()) - pos.get(side.getAxis())) * side.getAxisDirection()
					.getStep());
			boolean clear = true;
			for (int distance = 1; clear && distance <= reach; distance++)
				clear = design.getBlockState(pos.relative(side, distance))
					.isAir();
			if (clear)
				open.add(side);
		}
		return open;
	}

	/**
	 * One tick of each, after the engine's own.
	 *
	 * @param ratios each drive block's speed as a multiple of the crank's
	 * @return the stress the alternators and fans ask for each RPM of the crank
	 */
	float tick(Map<BlockPos, Float> ratios) {
		float asked = 0;
		// By index: an iterator would be an allocation each tick
		for (int i = 0; i < alternators.size(); i++) {
			AlternatorBlockEntity alternator = alternators.get(i);
			alternator.work();
			asked += alternator.calculateStressApplied() * Math.abs(ratios.getOrDefault(alternator.getBlockPos(), 0f));
		}
		for (int i = 0; i < fans.size(); i++) {
			EncasedFanBlockEntity fan = fans.get(i);
			asked += fan.calculateStressApplied() * Math.abs(ratios.getOrDefault(fan.getBlockPos(), 0f));
		}
		for (int i = 0; i < ticked.size(); i++)
			ticked.get(i)
				.tick();
		return asked;
	}

	/** Whether the air outside the pack is of any use to it. */
	boolean cooled() {
		return !coolers.isEmpty();
	}

	/**
	 * The air outside the pack.
	 *
	 * @param blowing the fan speed that reaches each face of the casing, RPM
	 * @param speed   how fast the pack is carried, blocks a second
	 */
	void air(ToDoubleFunction<Direction> blowing, double speed) {
		for (Cooler cooler : coolers) {
			double best = 0;
			for (Direction side : cooler.open())
				best = Math.max(best, blowing.applyAsDouble(side));
			cooler.radiator()
				.outsideAir(best, speed);
		}
	}
}
