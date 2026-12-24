package com.createengines.content.pack.designer;

import com.createengines.content.pack.PackedEngine;

import net.minecraft.core.BlockPos;

/**
 * The space the Benchtop Designer's editor builds in (benchtop designer, docs/ROADMAP-3.0.md, stage 2): a box of cells, counted from
 * {@code 0,0,0} on its floor. A cell is at {@link #at} in the designer's design level, where a pack's design also runs.
 */
public final class DesignerGrid {

	public static final int WIDTH = 16;
	public static final int HEIGHT = 10;
	public static final int DEPTH = 16;

	private DesignerGrid() {
	}

	/** Whether a player may put a block in this cell. */
	public static boolean holds(BlockPos cell) {
		return cell.getX() >= 0 && cell.getX() < WIDTH && cell.getY() >= 0 && cell.getY() < HEIGHT && cell.getZ() >= 0
			&& cell.getZ() < DEPTH;
	}

	/** Where a cell is in the design level. */
	public static BlockPos at(BlockPos cell) {
		return PackedEngine.CORNER.offset(cell);
	}

	/** The cell of a place in the design level. */
	public static BlockPos cellOf(BlockPos at) {
		return at.subtract(PackedEngine.CORNER);
	}
}
