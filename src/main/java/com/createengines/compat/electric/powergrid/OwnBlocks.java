package com.createengines.compat.electric.powergrid;

import com.createengines.content.alternator.AlternatorBlockEntity;
import com.createengines.content.battery.BatteryBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BehaviourType;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;

/** Keeps this mod's blocks out of the places where Power Grid takes a neighbour's terminals for its own. */
public final class OwnBlocks {

	private OwnBlocks() {
	}

	/** The behaviour of the block at {@code pos}, or none where it is this mod's Battery or Alternator. */
	public static BlockEntityBehaviour behaviourOfOthers(BlockGetter level, BlockPos pos, BehaviourType<?> type) {
		var be = level.getBlockEntity(pos);
		if (be instanceof BatteryBlockEntity || be instanceof AlternatorBlockEntity)
			return null;
		return BlockEntityBehaviour.get(level, pos, type);
	}
}
