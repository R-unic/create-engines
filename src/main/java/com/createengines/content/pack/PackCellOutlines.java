package com.createengines.content.pack;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Each casing cell's outline with its fittings, joined once. A cell's outline is asked for by every particle and player against
 * it, every tick, and joining two shapes rebuilds them box by box, which for a whole engine stopped a client dead once its
 * exhaust smoked. The design's shape and the fittings' are each made once for a look, so a joined one stands while both are the
 * very shapes it was made from. Asked from any thread.
 */
final class PackCellOutlines {

	private record Joined(VoxelShape design, VoxelShape fittings, VoxelShape both) {
	}

	private final Map<BlockPos, Joined> cells = new ConcurrentHashMap<>();

	/** {@code design} and {@code fittings} together, for the casing's cell at {@code cell}. */
	VoxelShape join(BlockPos cell, VoxelShape design, VoxelShape fittings) {
		if (fittings.isEmpty())
			return design;
		Joined known = cells.get(cell);
		if (known == null || known.design != design || known.fittings != fittings) {
			known = new Joined(design, fittings, Shapes.or(design, fittings));
			cells.put(cell.immutable(), known);
		}
		return known.both;
	}
}
