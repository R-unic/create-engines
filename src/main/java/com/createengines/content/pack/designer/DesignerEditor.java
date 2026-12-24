package com.createengines.content.pack.designer;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

import org.slf4j.Logger;

import com.createengines.content.pack.PackRules;
import com.mojang.logging.LogUtils;
import com.simibubi.create.content.equipment.wrench.IWrenchable;

import net.createmod.catnip.levelWrappers.SchematicLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * One edit of a designer's build (benchtop designer, docs/ROADMAP-3.0.md, stage 2), on the server: the held stack used on a block or
 * placed as one, a part or a whole block taken out, a block turned. Parts move as they do in the world: a block is paid for by
 * the stack that placed it, and taking it out hands back what breaking it would, so nothing is made, lost or mended here.
 */
public final class DesignerEditor {

	private static final Logger LOGGER = LogUtils.getLogger();

	public enum Op {
		/** The held stack used on the aimed block, or placed against it. */
		USE,
		/** The aimed block taken out, parts and all. */
		TAKE_BLOCK,
		/** The last part fitted in the aimed block taken out, as a sneaking empty hand does. */
		TAKE_PART,
		/** The aimed block turned, as a wrench does. */
		TURN
	}

	/**
	 * What the player points at.
	 *
	 * @param cell   the block, or the empty cell of the floor
	 * @param face   the face pointed at
	 * @param within where on the block, each from 0 to 1
	 * @param yaw    the way the editor's camera looks, as a player's yaw
	 * @param pitch  and its pitch
	 */
	public record Aim(BlockPos cell, Direction face, Vec3 within, float yaw, float pitch) {
	}

	/** The stack in the player's hand on the designer: what the menu carries. */
	public interface Hand {
		ItemStack get();

		void set(ItemStack stack);
	}

	private DesignerEditor() {
	}

	/**
	 * Makes one edit. What comes out of the build goes to {@code back} (a creative player gets nothing back, as in the world).
	 *
	 * @param origin the designer's own place in the world
	 * @return whether anything may have changed
	 */
	public static boolean apply(Player player, ServerLevel world, BlockPos origin, DesignerBuild build, Op op, Aim aim, Hand hand,
		Consumer<ItemStack> back) {
		if (!DesignerGrid.holds(aim.cell()))
			return false;
		SchematicLevel design = build.level();
		BlockPos at = DesignerGrid.at(aim.cell());
		BlockState state = design.getBlockState(at);
		// The floor under the lowest block reads as dirt in a design level; only what stands here may be edited
		boolean stands = build.blocks()
			.contains(at);
		BlockHitResult hit = new BlockHitResult(Vec3.atLowerCornerOf(at)
			.add(aim.within()), aim.face(), at, false);
		try {
			boolean changed = switch (op) {
				case USE -> use(player, design, stands ? state : null, hit, aim, hand, back);
				case TAKE_BLOCK -> stands && takeOut(player, world, origin, design, at, back);
				case TAKE_PART -> stands && takePart(player, design, state, hit, back);
				case TURN -> stands && turn(player, design, state, hit);
			};
			if (changed)
				settle(player, world, origin, build, back);
			return changed;
		} catch (RuntimeException e) {
			// A block of another mod that cannot work outside the world must not take the server with it
			LOGGER.warn("The benchtop designer could not {} {} at {}", op, state, aim.cell(), e);
			return true;
		}
	}

	private static boolean use(Player player, SchematicLevel design, BlockState there, BlockHitResult hit, Aim aim, Hand hand,
		Consumer<ItemStack> back) {
		if (hand.get()
			.isEmpty())
			return false;
		if (there != null && withStack(player, hand, () -> DesignerHands.use(player, design, there, hit)))
			return true;
		if (!(hand.get()
			.getItem() instanceof BlockItem item))
			return false;
		ItemStack held = hand.get()
			.copy();
		DesignerPlaceContext context = new DesignerPlaceContext(design, player, held, hit, aim.yaw(), aim.pitch());
		if (!context.canPlace())
			return false;
		BlockPos target = context.getClickedPos();
		if (!DesignerGrid.holds(DesignerGrid.cellOf(target)))
			return false;
		BlockState placing = item.getBlock()
			.getStateForPlacement(context);
		if (placing == null || placing.is(PackRules.REFUSED) || !placing.canSurvive(design, target))
			return false;
		design.setBlock(target, placing, 3);
		DesignerHands.placed(player, design, target, item, held);
		if (!player.isCreative()) {
			held.shrink(1);
			hand.set(held);
		}
		return true;
	}

	/** Runs a use with the designer's stack in the player's own hand, then puts their own back; what is left goes back to the designer. */
	private static boolean withStack(Player player, Hand hand, BooleanSupplier use) {
		ItemStack own = player.getItemInHand(InteractionHand.MAIN_HAND);
		player.setItemInHand(InteractionHand.MAIN_HAND, hand.get()
			.copy());
		try {
			return use.getAsBoolean();
		} finally {
			hand.set(player.getItemInHand(InteractionHand.MAIN_HAND));
			player.setItemInHand(InteractionHand.MAIN_HAND, own);
		}
	}

	private static boolean takeOut(Player player, ServerLevel world, BlockPos origin, SchematicLevel design, BlockPos at,
		Consumer<ItemStack> back) {
		List<ItemStack> drops = DesignerHands.breakOff(world, design, at, origin, player);
		if (!player.isCreative())
			drops.forEach(back);
		return true;
	}

	private static boolean takePart(Player player, SchematicLevel design, BlockState state, BlockHitResult hit,
		Consumer<ItemStack> back) {
		ItemStack own = player.getItemInHand(InteractionHand.MAIN_HAND);
		boolean sneaking = player.isShiftKeyDown();
		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		player.setShiftKeyDown(true);
		List<ItemStack> handed = new ArrayList<>();
		boolean taken;
		try {
			taken = DesignerHands.useEmpty(player, design, state, hit);
		} finally {
			// The part goes to the player's inventory, and may land in the hand that was emptied for this
			ItemStack landed = player.getItemInHand(InteractionHand.MAIN_HAND);
			if (!landed.isEmpty())
				handed.add(landed);
			player.setItemInHand(InteractionHand.MAIN_HAND, own);
			player.setShiftKeyDown(sneaking);
		}
		handed.forEach(back);
		return taken;
	}

	private static boolean turn(Player player, SchematicLevel design, BlockState state, BlockHitResult hit) {
		if (state.getBlock() instanceof IWrenchable wrenchable) {
			wrenchable.onWrenched(state, new UseOnContext(design, player, InteractionHand.MAIN_HAND, player.getMainHandItem(), hit) {
			});
			return true;
		}
		BlockState turned = state.rotate(Rotation.CLOCKWISE_90);
		if (turned == state || !turned.canSurvive(design, hit.getBlockPos()))
			return false;
		design.setBlock(hit.getBlockPos(), turned, 3);
		return true;
	}

	/**
	 * A design level runs no neighbour updates, so after an edit every block is told of its neighbours here: pipes and chains
	 * join, and a block that has lost what held it up comes off and is handed back.
	 */
	private static void settle(Player player, ServerLevel world, BlockPos origin, DesignerBuild build, Consumer<ItemStack> back) {
		SchematicLevel design = build.level();
		for (BlockPos at : build.blocks()) {
			BlockState state = design.getBlockState(at);
			if (state.isAir())
				continue;
			BlockState settled = Block.updateFromNeighbourShapes(state, design, at);
			if (settled == state)
				continue;
			if (settled.isAir())
				takeOut(player, world, origin, design, at, back);
			else
				design.setBlock(at, settled, 3);
		}
	}
}
