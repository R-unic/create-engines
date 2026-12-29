package com.createengines.engine;

import net.minecraft.core.BlockPos;

/**
 * A level that hands blocks a redstone signal with no redstone stood against them, as a packed engine's design is handed what
 * its Pack Controllers receive. {@link Signals} reads it with the neighbours'.
 */
public interface Wiring {

	/** The signal handed to the block at {@code pos}, 0 for none. */
	int wired(BlockPos pos);
}
