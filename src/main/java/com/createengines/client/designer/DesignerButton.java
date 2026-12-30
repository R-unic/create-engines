package com.createengines.client.designer;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import org.jetbrains.annotations.Nullable;

import com.simibubi.create.foundation.gui.AllIcons;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

/** A button of the designer's screen: a word or one of Create's icons, lit while what it stands for is chosen, with a hint. */
final class DesignerButton extends AbstractButton {

	private final Runnable press;
	private final @Nullable AllIcons icon;
	private final Supplier<Component> hint;
	private BooleanSupplier usable = () -> true;
	private BooleanSupplier chosen = () -> false;
	private BooleanSupplier there = () -> true;
	/** A picture of pixels drawn in place of the word, a row to each string, or null. */
	private String @Nullable [] art;

	DesignerButton(int x, int y, int width, int height, Component text, @Nullable AllIcons icon, Supplier<Component> hint, Runnable press) {
		super(x, y, width, height, text);
		this.icon = icon;
		this.hint = hint;
		this.press = press;
	}

	/** Greyed out while this says no. */
	DesignerButton when(BooleanSupplier usable) {
		this.usable = usable;
		return this;
	}

	/** Lit while this says yes. */
	DesignerButton lit(BooleanSupplier chosen) {
		this.chosen = chosen;
		return this;
	}

	/** There at all only while this says yes. */
	DesignerButton shown(BooleanSupplier when) {
		this.there = when;
		visible = when.getAsBoolean();
		return this;
	}

	/** Draws these pixels in place of its word, {@code #} for each one lit; the word is still read out. */
	DesignerButton art(String[] rows) {
		art = rows;
		return this;
	}

	/** Shows or hides it as {@link #shown} says now; a hidden button draws nothing and takes no click. */
	void check() {
		visible = there.getAsBoolean();
	}

	Component hint() {
		return hint.get();
	}

	boolean under(double mouseX, double mouseY) {
		return visible && mouseX >= getX() && mouseX < getX() + width && mouseY >= getY() && mouseY < getY() + height;
	}

	@Override
	public void onPress() {
		press.run();
	}

	@Override
	protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		active = usable.getAsBoolean();
		boolean lit = chosen.getAsBoolean(), over = active && isHoveredOrFocused();
		int x = getX(), y = getY(), right = x + width, bottom = y + height;
		int light = lit ? DesignerSkin.BRASS_LIGHT : over ? DesignerSkin.BRASS : active ? 0xFF6F675D : 0xFF433F3A;
		int dark = lit ? DesignerSkin.BRASS_DARK : active ? 0xFF2A2623 : 0xFF2C2927;
		int face = lit ? 0xFFA07C3C : over ? 0xFF5E564C : active ? 0xFF4D4740 : 0xFF38342F;
		graphics.fill(x, y, right, bottom, 0xFF17130E);
		graphics.fill(x + 1, y + 1, right - 1, bottom - 1, dark);
		graphics.fill(x + 1, y + 1, right - 2, bottom - 2, light);
		graphics.fill(x + 2, y + 2, right - 2, bottom - 2, face);
		if (icon != null) {
			if (!active)
				graphics.setColor(0.45f, 0.45f, 0.45f, 1);
			icon.render(graphics, x + (width - 16) / 2, y + (height - 16) / 2);
			graphics.setColor(1, 1, 1, 1);
			return;
		}
		Font font = Minecraft.getInstance().font;
		int colour = !active ? 0xFF7C756B : lit ? 0xFFFFF6DC : DesignerSkin.TEXT;
		if (art != null) {
			int left = x + (width - art[0].length()) / 2, top = y + (height - art.length) / 2;
			for (int row = 0; row < art.length; row++)
				for (int column = 0; column < art[row].length(); column++)
					if (art[row].charAt(column) == '#')
						graphics.fill(left + column, top + row, left + column + 1, top + row + 1, colour);
			return;
		}
		int room = width - 4, wide = Math.min(room, font.width(getMessage()));
		DesignerSkin.cut(graphics, font, getMessage(), x + (width - wide + 1) / 2, y + (height - 8) / 2, room, colour);
	}

	@Override
	protected void updateWidgetNarration(NarrationElementOutput narration) {
		defaultButtonNarrationText(narration);
	}
}
