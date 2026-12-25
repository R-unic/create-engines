package com.createengines.client.designer;

import java.util.ArrayList;
import java.util.List;

import com.createengines.content.pack.designer.DesignerEditor;
import com.createengines.content.pack.designer.DesignerGrid;

import net.minecraft.core.BlockPos;

/**
 * A straight row being drawn with the mouse: the click that began it, repeated along one axis as far as it has been dragged.
 * Nothing is asked of the server until the button is let go, so the row can be drawn longer, shorter or another way first.
 */
final class DesignerRow {

	/** The click the row repeats. */
	final DesignerEditor.Aim aim;
	/** The cell the first of the row goes in, or the block it is used on. */
	final BlockPos from;
	/** Where on the screen the button went down. */
	final double x, y;
	/** Cells from the first to the last, all along one axis. */
	private BlockPos offset = BlockPos.ZERO;

	DesignerRow(DesignerEditor.Aim aim, BlockPos from, double x, double y) {
		this.aim = aim;
		this.from = from;
		this.x = x;
		this.y = y;
	}

	/** Draws the row on to where the mouse is now, held inside the designer. */
	void to(DesignerCamera camera, double mouseX, double mouseY) {
		int[] steps = camera.along(mouseX - x, mouseY - y);
		offset = new BlockPos(kept(steps[0], from.getX(), DesignerGrid.WIDTH), kept(steps[1], from.getY(), DesignerGrid.HEIGHT),
			kept(steps[2], from.getZ(), DesignerGrid.DEPTH));
	}

	private static int kept(int steps, int from, int size) {
		return Math.max(-from, Math.min(size - 1 - from, steps));
	}

	/** How many cells long it is. */
	int length() {
		return Math.abs(offset.getX()) + Math.abs(offset.getY()) + Math.abs(offset.getZ()) + 1;
	}

	/** The cell the last of the row is asked for by: as far from the click's own cell as the row is long. */
	BlockPos to() {
		return aim.cell()
			.offset(offset);
	}

	/** Every cell of the row, the first first. */
	List<BlockPos> cells() {
		int steps = length() - 1;
		List<BlockPos> cells = new ArrayList<>();
		for (int i = 0; i <= steps; i++)
			cells.add(from.offset(Integer.signum(offset.getX()) * i, Integer.signum(offset.getY()) * i, Integer.signum(offset.getZ()) * i));
		return cells;
	}
}
