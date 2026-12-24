package com.createengines.content.pack.bench;

import com.createengines.registry.CEMenus;
import com.createengines.registry.CEPackBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.items.SlotItemHandler;

/**
 * The Engine Bench's screen, as the server knows it: the bench's stash, the player's inventory and the stack on the cursor, which
 * is what an edit of the build uses. The edits themselves come as {@link BenchAction}s.
 */
public class EngineBenchMenu extends AbstractContainerMenu {

	/** Where the slots sit, from the screen's corner: the player's inventory below the view, the bench's stash beside it. */
	public static final int PLAYER_X = 8;
	public static final int PLAYER_Y = 158;
	public static final int STASH_X = 180;
	public static final int STASH_Y = 158;
	public static final int STASH_COLUMNS = 5;

	private final EngineBenchBlockEntity bench;

	public EngineBenchMenu(MenuType<?> type, int id, Inventory inventory, EngineBenchBlockEntity bench) {
		super(type, id);
		this.bench = bench;
		for (int slot = 0; slot < EngineBenchBlockEntity.STASH_SLOTS; slot++)
			addSlot(new SlotItemHandler(bench.stash(), slot, STASH_X + slot % STASH_COLUMNS * 18, STASH_Y + slot / STASH_COLUMNS * 18));
		for (int row = 0; row < 3; row++)
			for (int column = 0; column < 9; column++)
				addSlot(new Slot(inventory, 9 + row * 9 + column, PLAYER_X + column * 18, PLAYER_Y + row * 18));
		for (int column = 0; column < 9; column++)
			addSlot(new Slot(inventory, column, PLAYER_X + column * 18, PLAYER_Y + 58));
	}

	/** The client's copy, from the bench the server named. */
	public static EngineBenchMenu client(MenuType<EngineBenchMenu> type, int id, Inventory inventory, BlockPos pos) {
		BlockEntity found = inventory.player.level()
			.getBlockEntity(pos);
		if (!(found instanceof EngineBenchBlockEntity bench))
			throw new IllegalStateException("No engine bench at " + pos);
		return new EngineBenchMenu(type, id, inventory, bench);
	}

	/** The server's, for the player who opened the bench. */
	public static EngineBenchMenu server(int id, Inventory inventory, EngineBenchBlockEntity bench) {
		return new EngineBenchMenu(CEMenus.ENGINE_BENCH.get(), id, inventory, bench);
	}

	public EngineBenchBlockEntity bench() {
		return bench;
	}

	@Override
	public boolean stillValid(Player player) {
		BlockPos pos = bench.getBlockPos();
		return !bench.isRemoved() && player.level()
			.getBlockState(pos)
			.is(CEPackBlocks.ENGINE_BENCH.get())
			&& player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64;
	}

	@Override
	public void broadcastChanges() {
		super.broadcastChanges();
		if (bench.getLevel() != null && !bench.getLevel().isClientSide)
			bench.watch();
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		Slot slot = slots.get(index);
		if (!slot.hasItem())
			return ItemStack.EMPTY;
		ItemStack moving = slot.getItem();
		ItemStack before = moving.copy();
		int stash = EngineBenchBlockEntity.STASH_SLOTS;
		boolean moved = index < stash ? moveItemStackTo(moving, stash, slots.size(), true)
			: moveItemStackTo(moving, 0, stash, false);
		if (!moved)
			return ItemStack.EMPTY;
		if (moving.isEmpty())
			slot.set(ItemStack.EMPTY);
		else
			slot.setChanged();
		return before;
	}
}
