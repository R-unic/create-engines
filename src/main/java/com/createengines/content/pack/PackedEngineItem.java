package com.createengines.content.pack;

import java.util.Map;

import org.jetbrains.annotations.Nullable;

import com.createengines.content.BuildPermission;
import com.createengines.registry.CEComponents;
import com.createengines.registry.CELang;
import com.createengines.registry.CEPackBlocks;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Packed Engine item (benchtop designer, docs/ROADMAP-3.0.md). A pack with a design bigger than one block is put down as a
 * whole: its casing stands on the clicked block and reaches away from the player, the pack itself goes to the casing's shaft
 * cell, and nothing is placed unless every cell is free and the player may build there.
 */
public class PackedEngineItem extends BlockItem {

	public PackedEngineItem(Block block, Properties properties) {
		super(block, properties);
	}

	/** The casing's parts are this item too: what a pick, or anything asking for a block's item, gets for any cell. */
	@Override
	public void registerBlocks(Map<Block, Item> blocks, Item item) {
		super.registerBlocks(blocks, item);
		blocks.put(CEPackBlocks.PACKED_PART.get(), item);
	}

	@Override
	public void removeFromBlockToItemMap(Map<Block, Item> blocks, Item item) {
		super.removeFromBlockToItemMap(blocks, item);
		blocks.remove(CEPackBlocks.PACKED_PART.get());
	}

	@Override
	public InteractionResult place(BlockPlaceContext context) {
		PackCasing casing = casingOf(context);
		if (casing == null || casing.volume() == 1)
			return super.place(context);
		Player player = context.getPlayer();
		Level level = context.getLevel();
		BlockPos at = casing.cornerAt(context.getClickedPos(), context.getHorizontalDirection(), context.getClickedFace())
			.offset(casing.shaft());
		if (casing.volume() > PackSize.MAX_CELLS)
			return InteractionResult.FAIL;
		for (BlockPos pos : casing.positions(at))
			if (level.isOutsideBuildHeight(pos) || !level.getBlockState(pos)
				.canBeReplaced() || !level.isUnobstructed(level.getBlockState(pos), pos, net.minecraft.world.phys.shapes.CollisionContext.empty())
				|| !level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, new net.minecraft.world.phys.AABB(pos))
					.isEmpty()
				|| player instanceof ServerPlayer && !BuildPermission.mayBuild(player, level, pos)) {
				if (player != null && !level.isClientSide)
					player.displayClientMessage(CELang.translate("pack.place.blocked", casing.cells()
						.getX(), casing.cells()
							.getY(), casing.cells()
								.getZ())
						.component()
						.withStyle(ChatFormatting.RED), true);
				return InteractionResult.FAIL;
			}
		return super.place(BlockPlaceContext.at(context, at, context.getClickedFace()));
	}

	@Override
	protected boolean placeBlock(BlockPlaceContext context, BlockState state) {
		PackCasing casing = casingOf(context);
		if (casing != null && casing.face() != null)
			state = state.setValue(PackedEngineBlock.FACING, casing.face());
		return super.placeBlock(context, state);
	}

	/** The casing of the design the held item carries, or null if it holds none that reads. */
	private static @Nullable PackCasing casingOf(BlockPlaceContext context) {
		ItemStack held = context.getItemInHand();
		CompoundTag packed = held.get(CEComponents.PACKED_DESIGN.get());
		if (packed == null || !packed.contains("Design", Tag.TAG_COMPOUND))
			return null;
		int saved = packed.getInt("PackSize");
		PackSize size = saved >= 0 && saved < PackSize.values().length ? PackSize.values()[saved] : PackSize.HALF;
		try {
			HolderLookup.Provider registries = context.getLevel()
				.registryAccess();
			return PackCasing.load(packed, PackedDesign.load(packed.getCompound("Design"), registries), size);
		} catch (IllegalArgumentException e) {
			return null;
		}
	}
}
