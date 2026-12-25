package com.createengines.content.pack.designer;

import net.createmod.catnip.levelWrappers.SchematicLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The middle button: puts more of the block pointed at in the hand. A creative player is given a stack; anyone else takes one from the
 * designer's stash or their own pockets, and what they held goes where it was.
 */
final class DesignerPick {

	private DesignerPick() {
	}

	static boolean pick(Player player, BenchtopDesignerBlockEntity designer, BlockPos cell, DesignerEditor.Hand hand) {
		// A draft's parts are picked on the screen, from its palette
		if (!DesignerGrid.holds(cell) || designer.build()
			.draft())
			return false;
		SchematicLevel design = designer.build()
			.level();
		BlockPos at = DesignerGrid.at(cell);
		if (!designer.build()
			.blocks()
			.contains(at))
			return false;
		BlockState state = design.getBlockState(at);
		// The plain item, not a copy of this block with what it holds
		ItemStack wanted = new ItemStack(state.getBlock()
			.asItem());
		if (wanted.isEmpty() || ItemStack.isSameItem(hand.get(), wanted))
			return false;
		if (player.isCreative()) {
			hand.set(wanted.copyWithCount(wanted.getMaxStackSize()));
			return true;
		}
		for (int slot = 0; slot < designer.stash()
			.getSlots(); slot++) {
			ItemStack held = designer.stash()
				.getStackInSlot(slot);
			if (ItemStack.isSameItem(held, wanted)) {
				designer.stash()
					.setStackInSlot(slot, hand.get());
				hand.set(held);
				return true;
			}
		}
		for (int slot = 0; slot < player.getInventory().items.size(); slot++) {
			ItemStack held = player.getInventory()
				.getItem(slot);
			if (ItemStack.isSameItem(held, wanted)) {
				player.getInventory()
					.setItem(slot, hand.get());
				hand.set(held);
				return true;
			}
		}
		return DesignerCommands.refuse(player, "designer.none_left", wanted.getHoverName());
	}
}
