package com.createengines.content.pack.bench;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/** What a broken bench leaves behind: its stash, and every block of its build as breaking that block would. */
public final class BenchContents {

	private BenchContents() {
	}

	public static void spill(ServerLevel world, EngineBenchBlockEntity bench) {
		BlockPos at = bench.getBlockPos();
		for (BlockPos block : bench.highestFirst())
			if (!bench.build()
				.level()
				.getBlockState(block)
				.isAir())
				for (ItemStack drop : BenchHands.breakOff(world, bench.build()
					.level(), block, at, null))
					Block.popResource(world, at, drop);
		bench.build()
			.clear();
		for (int slot = 0; slot < bench.stash()
			.getSlots(); slot++) {
			Block.popResource(world, at, bench.stash()
				.getStackInSlot(slot));
			bench.stash()
				.setStackInSlot(slot, ItemStack.EMPTY);
		}
	}
}
