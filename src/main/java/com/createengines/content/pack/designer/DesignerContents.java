package com.createengines.content.pack.designer;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/** What a broken designer leaves behind: its stash, and every block of its build as breaking that block would, save a draft's. */
public final class DesignerContents {

	private DesignerContents() {
	}

	public static void spill(ServerLevel world, BenchtopDesignerBlockEntity designer) {
		BlockPos at = designer.getBlockPos();
		for (BlockPos block : designer.highestFirst())
			if (!designer.build()
				.draft()
				&& !designer.build()
				.level()
				.getBlockState(block)
				.isAir())
				for (ItemStack drop : DesignerLinks.breakOff(world, designer.build()
					.level(), block, at, null))
					Block.popResource(world, at, drop);
		designer.build()
			.clear();
		for (int slot = 0; slot < designer.stash()
			.getSlots(); slot++) {
			Block.popResource(world, at, designer.stash()
				.getStackInSlot(slot));
			designer.stash()
				.setStackInSlot(slot, ItemStack.EMPTY);
		}
	}
}
