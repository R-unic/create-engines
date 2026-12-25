package com.createengines.client.designer;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** The look of the designer's screen: a dark bench in a brass frame, with sunk slots and panes. Drawn, not a texture, so it is sharp at any size. */
final class DesignerSkin {

	static final int TEXT = 0xFFE9E1CD;
	static final int DIM = 0xFFA39B8B;
	static final int GOOD = 0xFF9BD17A;
	static final int WARN = 0xFFF0C060;
	static final int BAD = 0xFFF08070;

	static final int BRASS = 0xFFC9A25A;
	static final int BRASS_LIGHT = 0xFFEBCB85;
	static final int BRASS_DARK = 0xFF7D5C2B;
	private static final int EDGE = 0xFF17130E;
	private static final int BENCH = 0xFF36322F;
	private static final int BENCH_LIGHT = 0xFF4A4540;
	private static final int SUNK = 0xFF1C1B1E;
	private static final int SUNK_DARK = 0xFF121114;
	private static final int SUNK_LIGHT = 0xFF57514A;

	private DesignerSkin() {
	}

	/** The whole panel: a brass frame with a rivet in each corner. */
	static void frame(GuiGraphics graphics, int x, int y, int width, int height) {
		int right = x + width, bottom = y + height;
		graphics.fill(x, y, right, bottom, EDGE);
		graphics.fill(x + 1, y + 1, right - 1, bottom - 1, BRASS_DARK);
		graphics.fill(x + 1, y + 1, right - 2, bottom - 2, BRASS_LIGHT);
		graphics.fill(x + 2, y + 2, right - 2, bottom - 2, BRASS);
		graphics.fill(x + 3, y + 3, right - 3, bottom - 3, EDGE);
		graphics.fill(x + 4, y + 4, right - 4, bottom - 4, BENCH_LIGHT);
		graphics.fill(x + 5, y + 5, right - 4, bottom - 4, BENCH);
	}

	/** A pane let into the bench. */
	static void sunk(GuiGraphics graphics, int x, int y, int width, int height) {
		graphics.fill(x - 1, y - 1, x + width + 1, y + height + 1, SUNK_LIGHT);
		graphics.fill(x - 1, y - 1, x + width, y + height, SUNK_DARK);
		graphics.fill(x, y, x + width, y + height, SUNK);
	}

	/** A slot round the item at {@code x, y}; the stash's are edged in brass, to tell them from the player's own. */
	static void slot(GuiGraphics graphics, int x, int y, boolean stash) {
		graphics.fill(x - 1, y - 1, x + 17, y + 17, stash ? BRASS_DARK : SUNK_LIGHT);
		graphics.fill(x - 1, y - 1, x + 16, y + 16, SUNK_DARK);
		graphics.fill(x, y, x + 16, y + 16, 0xFF2A282B);
	}

	/** A line of text cut to {@code width} pixels, with dots where it was cut. */
	static void cut(GuiGraphics graphics, Font font, Component text, int x, int y, int width, int colour) {
		String whole = text.getString();
		if (font.width(whole) > width)
			whole = font.plainSubstrByWidth(whole, Math.max(0, width - font.width("..."))) + "...";
		graphics.drawString(font, whole, x, y, colour, false);
	}
}
