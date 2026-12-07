package com.createengines.forge.shim;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.Capability;

/** A neighbour's capability. NeoForge caches it; here it is looked up each time, from a loaded chunk only. */
public final class BlockCapabilityCache<T, C> {

	private final Capability<T> capability;
	private final ServerLevel level;
	private final BlockPos pos;
	private final Direction side;

	private BlockCapabilityCache(Capability<T> capability, ServerLevel level, BlockPos pos, Direction side) {
		this.capability = capability;
		this.level = level;
		this.pos = pos;
		this.side = side;
	}

	public static <T> BlockCapabilityCache<T, Direction> create(Capability<T> capability, ServerLevel level, BlockPos pos,
		Direction side) {
		return new BlockCapabilityCache<>(capability, level, pos, side);
	}

	public static <T> T get(Level level, Capability<T> capability, BlockPos pos, Direction side) {
		if (!level.isLoaded(pos))
			return null;
		BlockEntity be = level.getBlockEntity(pos);
		return be == null ? null : be.getCapability(capability, side)
			.orElse(null);
	}

	public ServerLevel level() {
		return level;
	}

	public T getCapability() {
		return get(level, capability, pos, side);
	}
}
