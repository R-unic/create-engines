package com.createengines.client.designer;

import java.util.Locale;

import org.jetbrains.annotations.Nullable;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.Direction;

/**
 * Which way is which, in the view's bottom right corner, so "Shaft: East" can be found however the view is turned or zoomed. The
 * side the output shaft leaves by is lit. It is drawn flat, as a compass lies, not tilted with the sheet: tilted, its letters run
 * into each other. The corner keeps it clear of the designer's messages above and the words about a block below.
 */
final class DesignerCompass {

	/** How far a letter stands from the middle, pixels: enough that no two touch at any turn. */
	private static final int REACH = 9;
	private static final int HALF = REACH + 6;
	/** Left under it for the line about the block pointed at. */
	private static final int ABOVE = 14;

	private DesignerCompass() {
	}

	/** @param right the view's right edge, {@code bottom} the bottom of what of it is seen */
	static void render(GuiGraphics graphics, Font font, DesignerCamera camera, int right, int bottom, @Nullable Direction shaft) {
		int midX = right - HALF - 2, midY = bottom - HALF - ABOVE;
		graphics.fill(midX - HALF, midY - HALF, midX + HALF, midY + HALF, 0xB0141216);
		graphics.fill(midX - 1, midY - 1, midX + 1, midY + 1, DesignerSkin.DIM);
		double turn = Math.toRadians(camera.yaw());
		for (Direction side : Direction.Plane.HORIZONTAL) {
			double across = (side.getStepX() * Math.cos(turn) + side.getStepZ() * Math.sin(turn)) * REACH;
			double down = (side.getStepZ() * Math.cos(turn) - side.getStepX() * Math.sin(turn)) * REACH;
			String letter = side.getName()
				.substring(0, 1)
				.toUpperCase(Locale.ROOT);
			graphics.drawString(font, letter, (int) Math.round(midX + across - font.width(letter) / 2.0 + 0.5),
				(int) Math.round(midY + down - 3.5), side == shaft ? DesignerSkin.GOOD : DesignerSkin.BRASS, false);
		}
	}
}
