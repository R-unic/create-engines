package com.createengines.content.pack.designer;

import java.util.ArrayList;
import java.util.List;

import net.createmod.catnip.levelWrappers.SchematicLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Hand-ported: the calls the designer makes into a block as a player's hand would. 1.20.1 has one {@code use} for a held stack and
 * an empty hand, and a block item carries its block entity's data as a tag. Keep the rest in step with the main build's file.
 */
final class DesignerHands {

	private DesignerHands() {
	}

	/** The held stack used on a block; whether the block took the use. */
	static boolean use(Player player, SchematicLevel design, BlockState state, BlockHitResult hit) {
		return state.use(design, player, InteractionHand.MAIN_HAND, hit)
			.consumesAction();
	}

	/** An empty hand used on a block; whether the block took the use. */
	static boolean useEmpty(Player player, SchematicLevel design, BlockState state, BlockHitResult hit) {
		return state.use(design, player, InteractionHand.MAIN_HAND, hit)
			.consumesAction();
	}

	/** What a block item puts into the block it has just placed: its own data, and the block's own setup. */
	static void placed(Player player, SchematicLevel design, BlockPos at, BlockItem item, ItemStack held) {
		BlockItem.updateCustomBlockEntityTag(design, player, at, held);
		item.getBlock()
			.setPlacedBy(design, at, design.getBlockState(at), player, held);
	}

	/**
	 * Breaks the block at {@code at} of the design and gives what breaking it in the world would drop: its loot and whatever parts
	 * and contents it sheds as it goes. {@code origin} is the designer in the world, for the loot's place.
	 */
	static List<ItemStack> breakOff(ServerLevel world, SchematicLevel design, BlockPos at, BlockPos origin, Player player) {
		BlockState state = design.getBlockState(at);
		List<ItemStack> drops = new ArrayList<>(Block.getDrops(state, world, origin, design.getBlockEntity(at), player, ItemStack.EMPTY));
		design.getEntityList()
			.clear();
		state.onRemove(design, at, Blocks.AIR.defaultBlockState(), false);
		design.setBlock(at, Blocks.AIR.defaultBlockState(), 3);
		for (Entity shed : design.getEntityList())
			if (shed instanceof ItemEntity item)
				drops.add(item.getItem());
		design.getEntityList()
			.clear();
		return drops;
	}
}
