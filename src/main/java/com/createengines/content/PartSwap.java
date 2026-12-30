package com.createengines.content;

import java.util.List;

import com.createengines.content.battery.BatteryBlockEntity;
import com.createengines.content.cylinder.CylinderBlock;
import com.createengines.content.cylinder.CylinderBlockEntity;
import com.createengines.content.head.CylinderHeadBlock;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.createengines.content.rotor.RotorHousingBlockEntity;
import com.createengines.content.turbo.TurbochargerBlockEntity;
import com.createengines.engine.LoadedBlocks;
import com.createengines.engine.sim.Wear;
import com.createengines.registry.CEItems;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Puts a new part where a worn, broken or missing one is, in one step: the held one is spent and the old one is handed back as
 * worn as it was. It is how a Packed Engine is serviced without being opened, so what comes off a full engine in two or three
 * moves (break the turbo, place a new one) is one click there, at the same cost. Server only; the caller has checked that the
 * part held is one the block has a use for.
 */
public final class PartSwap {

	private PartSwap() {
	}

	/** A piston into a cylinder, in place of the one fitted if there is one. Its rings stay on the new one. */
	public static void piston(Level level, BlockPos pos, ItemStack held, Player player) {
		if (!(LoadedBlocks.blockEntity(level, pos) instanceof CylinderBlockEntity body))
			return;
		BlockState state = body.getBlockState();
		ItemStack old = state.getValue(CylinderBlock.HAS_PISTON)
			? WearService.withWear(CylinderBlock.pistonStack(state), body.pistonWear())
			: ItemStack.EMPTY;
		PartInstallation.Slot slot = CylinderBlock.pistonSlot();
		BlockState next = slot.filledWith(slot.emptied(state), held);
		if (next == null)
			return;
		double carried = WearService.wearOf(held);
		level.setBlockAndUpdate(pos, next);
		body.unseize();
		body.dropHiddenWreck();
		body.resetPiston();
		body.fitPiston(carried);
		exchange(player, held, old);
	}

	/** A connecting rod of any kind into a cylinder, in place of the one fitted if there is one. */
	public static void rod(Level level, BlockPos pos, ItemStack held, Player player) {
		Wear.Rod kind = WearService.rodOf(held);
		if (kind == null || !(LoadedBlocks.blockEntity(level, pos) instanceof CylinderBlockEntity body))
			return;
		BlockState state = body.getBlockState();
		ItemStack old = state.getValue(CylinderBlock.HAS_ROD)
			? WearService.withWear(WearService.itemFor(body.rodKind()), body.rodWear())
			: ItemStack.EMPTY;
		double carried = WearService.wearOf(held);
		level.setBlockAndUpdate(pos, state.setValue(CylinderBlock.HAS_ROD, true));
		body.dropHiddenWreck();
		body.resetRod();
		body.setRodKind(kind);
		body.fitRod(carried);
		exchange(player, held, old);
	}

	/** A spark plug or plasma system in place of the one in a head or rotor housing. */
	public static void plug(Level level, BlockPos pos, ItemStack held, Player player) {
		boolean plasma = CEItems.PLASMA_INJECTION_SYSTEM.isIn(held);
		double carried = WearService.wearOf(held);
		BlockEntity entity = LoadedBlocks.blockEntity(level, pos);
		ItemStack old;
		if (entity instanceof CylinderHeadBlockEntity head) {
			BlockState state = head.getBlockState();
			old = plugItem(state.getValue(CylinderHeadBlock.PLASMA), head.plugWear());
			level.setBlockAndUpdate(pos, state.setValue(CylinderHeadBlock.PLASMA, plasma));
			head.fitPlug(carried);
		} else if (entity instanceof RotorHousingBlockEntity housing) {
			old = plugItem(housing.hasPlasma(), housing.plugWear());
			housing.setPlasma(plasma);
			housing.fitPlug(carried);
		} else
			return;
		exchange(player, held, old);
	}

	private static ItemStack plugItem(boolean plasma, double wear) {
		return WearService.withWear(plasma ? CEItems.PLASMA_INJECTION_SYSTEM.asStack() : CEItems.SPARK_PLUG.asStack(), wear);
	}

	/**
	 * A new cylinder head, turbocharger or battery of the same kind over a broken or worn one. The new one takes over what the
	 * old one held and how it was set up; the old one comes back as breaking it would have dropped it.
	 *
	 * @param world the world the loot is rolled in, at {@code site}
	 */
	public static void block(Level level, BlockPos pos, ItemStack held, Player player, ServerLevel world, BlockPos site) {
		BlockEntity entity = LoadedBlocks.blockEntity(level, pos);
		if (entity == null)
			return;
		List<ItemStack> old = Block.getDrops(entity.getBlockState(), world, site, entity, player, ItemStack.EMPTY);
		double carried = WearService.wearOf(held);
		if (entity instanceof CylinderHeadBlockEntity head)
			head.replaceHead();
		else if (entity instanceof TurbochargerBlockEntity turbo) {
			turbo.restore();
			turbo.addWear(carried);
		} else if (entity instanceof BatteryBlockEntity battery) {
			battery.restore();
			battery.fitWear(carried);
		} else
			return;
		if (player.isCreative())
			return;
		held.shrink(1);
		old.forEach(player.getInventory()::placeItemBackInInventory);
	}

	/** Spends one of the held part, then hands the old one over: in that order, so it cannot land on the stack being spent. */
	private static void exchange(Player player, ItemStack held, ItemStack old) {
		if (player.isCreative())
			return;
		held.shrink(1);
		if (!old.isEmpty())
			player.getInventory()
				.placeItemBackInInventory(old);
	}
}
