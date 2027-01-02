package com.createengines.content.pack;

import org.jetbrains.annotations.Nullable;

import com.createengines.compat.sable.SableCompat;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Which block of a design a player is on, looking at its miniature. A pack's outline is made of the design's own shapes at
 * its size, but rounded out to pixels, so the block is the one the line of sight goes into from there ({@link PackSight}):
 * both sides work it out for themselves, and nothing has to be sent.
 */
public final class PackAim {

	private PackAim() {
	}

	/**
	 * The design's block, counted from its lowest corner, that someone whose eye is at {@code eye} is on, having struck
	 * {@code pack} at {@code point} on {@code face}; null where that is no part of the design (a fitting, an empty casing).
	 */
	public static @Nullable BlockPos cell(PackedEngineBlockEntity pack, Vec3 eye, Vec3 point, Direction face) {
		PackView view = pack.view();
		PackCasing casing = pack.casing();
		if (view == null || casing == null || pack.getLevel() == null)
			return null;
		Vec3 origin = casing.origin(pack.getBlockPos(), pack.size());
		int divisor = pack.size()
			.divisor();
		Vec3 toward = point.subtract(SableCompat.structurePosition(pack.getLevel(), pack.getBlockPos(), eye));
		Vec3 into = Vec3.atLowerCornerOf(face.getNormal())
			.reverse();
		// Only a look that goes into the face struck is a look: a use a machine or another mod makes up need not be
		if (toward.dot(into) <= 0)
			toward = into;
		toward = toward.normalize();
		Vec3 from = point.subtract(origin)
			.scale(divisor);
		return view.seenAt(new double[] {from.x, from.y, from.z}, new double[] {toward.x, toward.y, toward.z},
			divisor / PackOutline.GRID);
	}

	/** Where in the world the design's block {@code cell} is drawn, with its lowest corner drawn at {@code origin}. */
	public static AABB box(Vec3 origin, int divisor, BlockPos cell) {
		double size = 1.0 / divisor;
		double x = origin.x + cell.getX() * size;
		double y = origin.y + cell.getY() * size;
		double z = origin.z + cell.getZ() * size;
		return new AABB(x, y, z, x + size, y + size, z + size);
	}
}
