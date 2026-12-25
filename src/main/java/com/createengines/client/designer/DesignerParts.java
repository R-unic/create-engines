package com.createengines.client.designer;

import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

import org.jetbrains.annotations.Nullable;

import com.createengines.content.pack.designer.DraftPalette;
import com.createengines.registry.CELang;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * The parts a draft is built from ({@link DraftPalette}), where the player's inventory otherwise is: a search box over a grid that
 * the wheel scrolls. The part clicked is the one built with until it is clicked again.
 */
final class DesignerParts {

	private static final int COLUMNS = 9, ROWS = 3, CELL = 18;
	/** From the corner of the area to the grid. */
	private static final int BELOW = 14;

	private final Consumer<@Nullable Item> chose;
	private @Nullable EditBox search;
	private int x, y;
	private String sought = "";
	private int scrolled;
	private ItemStack chosen = ItemStack.EMPTY;
	private List<ItemStack> found = List.of();
	private @Nullable String foundFor;

	DesignerParts(Consumer<@Nullable Item> chose) {
		this.chose = chose;
	}

	/** Puts it at a corner of the screen, and returns the search box for the screen to hold. */
	EditBox place(Font font, int atX, int atY) {
		x = atX;
		y = atY;
		EditBox box = new EditBox(font, x, y, COLUMNS * CELL, 12, CELang.translate("designer.screen.search")
			.component());
		box.setHint(CELang.translate("designer.screen.search")
			.component());
		box.setValue(sought);
		box.setResponder(typed -> {
			sought = typed;
			scrolled = 0;
		});
		search = box;
		// The tag that adds to the parts may have changed since it was last looked at
		foundFor = null;
		return box;
	}

	/** The part being built with, or an empty stack. */
	ItemStack held() {
		return chosen;
	}

	/** Picks a part, or with null none. */
	void choose(@Nullable Item item) {
		chosen = item == null ? ItemStack.EMPTY : new ItemStack(item);
		chose.accept(item);
	}

	private List<ItemStack> found() {
		if (!sought.equals(foundFor)) {
			foundFor = sought;
			String wanted = sought.toLowerCase(Locale.ROOT)
				.strip();
			found = DraftPalette.items()
				.stream()
				.map(ItemStack::new)
				.filter(stack -> stack.getHoverName()
					.getString()
					.toLowerCase(Locale.ROOT)
					.contains(wanted))
				.toList();
		}
		return found;
	}

	boolean holds(double mouseX, double mouseY) {
		return mouseX >= x && mouseX < x + COLUMNS * CELL && mouseY >= y + BELOW && mouseY < y + BELOW + ROWS * CELL;
	}

	/** The part under the mouse, or an empty stack. */
	private ItemStack at(double mouseX, double mouseY) {
		if (!holds(mouseX, mouseY))
			return ItemStack.EMPTY;
		int index = (scrolled + (int) (mouseY - y - BELOW) / CELL) * COLUMNS + (int) (mouseX - x) / CELL;
		return index < found().size() ? found().get(index) : ItemStack.EMPTY;
	}

	void click(double mouseX, double mouseY) {
		ItemStack clicked = at(mouseX, mouseY);
		if (!clicked.isEmpty())
			choose(ItemStack.isSameItem(clicked, chosen) ? null : clicked.getItem());
	}

	void scroll(double notches) {
		int rows = (found().size() + COLUMNS - 1) / COLUMNS;
		scrolled = Math.max(0, Math.min(rows - ROWS, scrolled - (int) Math.signum(notches)));
	}

	void render(GuiGraphics graphics, int mouseX, int mouseY) {
		List<ItemStack> parts = found();
		for (int cell = 0; cell < ROWS * COLUMNS; cell++) {
			int left = x + cell % COLUMNS * CELL + 1, top = y + BELOW + cell / COLUMNS * CELL + 1;
			DesignerSkin.slot(graphics, left, top, true);
			int index = scrolled * COLUMNS + cell;
			if (index >= parts.size())
				continue;
			ItemStack part = parts.get(index);
			if (ItemStack.isSameItem(part, chosen))
				graphics.fill(left - 1, top - 1, left + 17, top + 17, DesignerSkin.BRASS_LIGHT);
			graphics.renderItem(part, left, top);
			if (at(mouseX, mouseY) == part)
				graphics.fill(left, top, left + 16, top + 16, 200, 0x60FFFFFF);
		}
	}

	/** The name of the part under the mouse, or nothing. */
	List<Component> tooltip(double mouseX, double mouseY) {
		ItemStack under = at(mouseX, mouseY);
		return under.isEmpty() ? List.of() : List.of(under.getHoverName());
	}
}
