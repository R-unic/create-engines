package com.createengines.content.pack;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Which block of a design a point on its miniature is. A pack's outline is made of the design's own shapes at its size, so
 * aiming at a part of the miniature hits a point that, scaled back up, lies on that part's block: nothing has to be sent.
 */
public final class PackAim {

	/** How far into the block a hit is taken, in blocks of the design: the point lies on a face, which two blocks share. */
	private static final double INTO = 0.01;

	private PackAim() {
	}

	/** The design's block, counted from its lowest corner, that a hit at {@code point} on {@code face} of a pack is on. */
	public static BlockPos cell(BlockPos casingCorner, int divisor, Vec3 point, Direction face) {
		return BlockPos.containing((point.x - casingCorner.getX()) * divisor - face.getStepX() * INTO,
			(point.y - casingCorner.getY()) * divisor - face.getStepY() * INTO,
			(point.z - casingCorner.getZ()) * divisor - face.getStepZ() * INTO);
	}

	/** Where in the world the design's block {@code cell} is drawn. */
	public static AABB box(BlockPos casingCorner, int divisor, BlockPos cell) {
		double size = 1.0 / divisor;
		double x = casingCorner.getX() + cell.getX() * size;
		double y = casingCorner.getY() + cell.getY() * size;
		double z = casingCorner.getZ() + cell.getZ() * size;
		return new AABB(x, y, z, x + size, y + size, z + size);
	}
}
