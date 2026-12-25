package com.createengines.client.designer;

import com.createengines.content.pack.designer.DesignerGrid;
import com.createengines.registry.CELang;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** The strip beside the view with a notch to each layer, lowest at the bottom: a click works on that layer, the cap at the top on all. */
final class DesignerLayers {

	private static final int CAP = 12;

	private final int x, y, width, height;
	private final DesignerViewport view;

	DesignerLayers(int x, int y, int width, int height, DesignerViewport view) {
		this.x = x;
		this.y = y;
		this.width = width;
		this.height = height;
		this.view = view;
	}

	boolean holds(double mouseX, double mouseY) {
		return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
	}

	/** The layer a place on the strip stands for, or -1 for all. */
	private int layerAt(double mouseY) {
		double down = mouseY - y - CAP;
		if (down < 0)
			return -1;
		int from = (int) (down * DesignerGrid.HEIGHT / (height - CAP));
		return DesignerGrid.HEIGHT - 1 - Math.min(DesignerGrid.HEIGHT - 1, from);
	}

	void choose(double mouseY) {
		view.layer(layerAt(mouseY));
	}

	Component hint(double mouseY) {
		int layer = layerAt(mouseY);
		return (layer < 0 ? CELang.translate("designer.screen.all_layers") : CELang.translate("designer.screen.tip.layer", layer + 1))
			.component();
	}

	void render(GuiGraphics graphics) {
		DesignerSkin.sunk(graphics, x, y, width, height);
		boolean all = view.layer() < 0;
		graphics.fill(x + 1, y + 1, x + width - 1, y + CAP - 1, all ? DesignerSkin.BRASS : 0xFF4D4740);
		for (int layer = 0; layer < DesignerGrid.HEIGHT; layer++) {
			int room = height - CAP;
			int bottom = y + height - layer * room / DesignerGrid.HEIGHT, top = y + height - (layer + 1) * room / DesignerGrid.HEIGHT;
			boolean shown = all || layer <= view.layer();
			// A layer with blocks in it is filled across; an empty one is a thin mark
			int inset = view.uses(layer) ? 1 : 3;
			int colour = layer == view.layer() ? DesignerSkin.BRASS_LIGHT : shown ? DesignerSkin.BRASS_DARK : 0xFF3D3933;
			graphics.fill(x + inset, top + 1, x + width - inset, bottom - 1, colour);
		}
	}
}
