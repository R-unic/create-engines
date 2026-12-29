package com.createengines.content.pack;

import java.util.function.BiConsumer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/** The layer of cells outside each face of a pack's casing, where what serves the pack stands. */
final class PackSides {

	private PackSides() {
	}

	/** Each cell beside the casing, with the face of the casing it is on. The position is moved from one call to the next. */
	static void each(PackedEngineBlockEntity pack, BiConsumer<BlockPos, Direction> at) {
		PackCasing casing = pack.casing();
		if (casing == null || casing.volume() > PackSize.MAX_CELLS)
			return;
		BlockPos corner = casing.corner(pack.getBlockPos());
		BlockPos cells = casing.cells();
		BlockPos.MutableBlockPos probe = new BlockPos.MutableBlockPos();
		for (Direction face : Direction.values()) {
			Direction.Axis axis = face.getAxis();
			int out = face.getAxisDirection() == Direction.AxisDirection.POSITIVE ? axis.choose(cells.getX(), cells.getY(), cells.getZ())
				: -1;
			int wide = axis == Direction.Axis.X ? 1 : cells.getX();
			int tall = axis == Direction.Axis.Y ? 1 : cells.getY();
			int deep = axis == Direction.Axis.Z ? 1 : cells.getZ();
			for (int x = 0; x < wide; x++)
				for (int y = 0; y < tall; y++)
					for (int z = 0; z < deep; z++)
						at.accept(probe.set(corner.getX() + (axis == Direction.Axis.X ? out : x),
							corner.getY() + (axis == Direction.Axis.Y ? out : y), corner.getZ() + (axis == Direction.Axis.Z ? out : z)), face);
		}
	}
}
