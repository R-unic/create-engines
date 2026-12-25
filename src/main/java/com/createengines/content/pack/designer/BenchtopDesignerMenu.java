package com.createengines.content.pack.designer;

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
 * The Benchtop Designer's screen, as the server knows it: the designer's stash, the player's inventory and the stack on the cursor, which
 * is what an edit of the build uses. The edits themselves come as {@link DesignerAction}s.
 */
public class BenchtopDesignerMenu extends AbstractContainerMenu {

	/** Where the slots sit, from the screen's corner: the player's inventory below the view, the designer's stash beside it. */
	public static final int PLAYER_X = 8;
	public static final int PLAYER_Y = 158;
	public static final int STASH_X = 223;
	public static final int STASH_Y = 158;
	public static final int STASH_COLUMNS = 5;

	private final BenchtopDesignerBlockEntity designer;
	/** On the server: what this screen builds a draft with. */
	private final DesignerDraft draft = new DesignerDraft();
	/** On the client: the player's slots are under the draft's parts. */
	private boolean pocketsHidden;

	public BenchtopDesignerMenu(MenuType<?> type, int id, Inventory inventory, BenchtopDesignerBlockEntity designer) {
		super(type, id);
		this.designer = designer;
		for (int slot = 0; slot < BenchtopDesignerBlockEntity.STASH_SLOTS; slot++)
			addSlot(new SlotItemHandler(designer.stash(), slot, STASH_X + slot % STASH_COLUMNS * 18, STASH_Y + slot / STASH_COLUMNS * 18));
		for (int row = 0; row < 3; row++)
			for (int column = 0; column < 9; column++)
				addSlot(pocket(inventory, 9 + row * 9 + column, PLAYER_X + column * 18, PLAYER_Y + row * 18));
		for (int column = 0; column < 9; column++)
			addSlot(pocket(inventory, column, PLAYER_X + column * 18, PLAYER_Y + 58));
	}

	private Slot pocket(Inventory inventory, int slot, int x, int y) {
		return new Slot(inventory, slot, x, y) {
			@Override
			public boolean isActive() {
				return !pocketsHidden;
			}
		};
	}

	/** On the client: hides the player's slots, or shows them again. */
	public void hidePockets(boolean hidden) {
		pocketsHidden = hidden;
	}

	DesignerDraft draft() {
		return draft;
	}

	/** The client's copy, from the designer the server named. */
	public static BenchtopDesignerMenu client(MenuType<BenchtopDesignerMenu> type, int id, Inventory inventory, BlockPos pos) {
		BlockEntity found = inventory.player.level()
			.getBlockEntity(pos);
		if (!(found instanceof BenchtopDesignerBlockEntity designer))
			throw new IllegalStateException("No benchtop designer at " + pos);
		return new BenchtopDesignerMenu(type, id, inventory, designer);
	}

	/** The server's, for the player who opened the designer. */
	public static BenchtopDesignerMenu server(int id, Inventory inventory, BenchtopDesignerBlockEntity designer) {
		return new BenchtopDesignerMenu(CEMenus.BENCHTOP_DESIGNER.get(), id, inventory, designer);
	}

	public BenchtopDesignerBlockEntity designer() {
		return designer;
	}

	@Override
	public boolean stillValid(Player player) {
		BlockPos pos = designer.getBlockPos();
		return !designer.isRemoved() && player.level()
			.getBlockState(pos)
			.is(CEPackBlocks.BENCHTOP_DESIGNER.get())
			&& player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64;
	}

	@Override
	public void broadcastChanges() {
		super.broadcastChanges();
		if (designer.getLevel() != null && !designer.getLevel().isClientSide)
			designer.watch();
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		Slot slot = slots.get(index);
		if (!slot.hasItem())
			return ItemStack.EMPTY;
		ItemStack moving = slot.getItem();
		ItemStack before = moving.copy();
		int stash = BenchtopDesignerBlockEntity.STASH_SLOTS;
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
