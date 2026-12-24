package com.createengines.content.pack.designer;

import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Placing a block on the designer: a block turns itself by where its placer looks, and on the designer that is the way the editor's
 * camera looks into the design, not the way the player stands in the world.
 */
final class DesignerPlaceContext extends BlockPlaceContext {

	private final float yaw;
	private final float pitch;

	DesignerPlaceContext(Level design, Player player, ItemStack held, BlockHitResult hit, float yaw, float pitch) {
		super(design, player, InteractionHand.MAIN_HAND, held, hit);
		this.yaw = yaw;
		this.pitch = pitch;
	}

	@Override
	public Direction getHorizontalDirection() {
		return Direction.fromYRot(yaw);
	}

	@Override
	public float getRotation() {
		return yaw;
	}

	@Override
	public Direction getNearestLookingDirection() {
		return getNearestLookingDirections()[0];
	}

	@Override
	public Direction getNearestLookingVerticalDirection() {
		return pitch < 0 ? Direction.UP : Direction.DOWN;
	}

	@Override
	public Direction[] getNearestLookingDirections() {
		Vec3 look = Vec3.directionFromRotation(pitch, yaw);
		Direction[] sides = Direction.values();
		java.util.Arrays.sort(sides, java.util.Comparator.comparingDouble(side -> -(look.x * side.getStepX()
			+ look.y * side.getStepY() + look.z * side.getStepZ())));
		// As vanilla does: a block placed against a face would rather face that face than away from it
		if (!replacingClickedOnBlock()) {
			Direction against = getClickedFace();
			int at = 0;
			while (at < sides.length && sides[at] != against.getOpposite())
				at++;
			if (at > 0) {
				System.arraycopy(sides, 0, sides, 1, at);
				sides[0] = against.getOpposite();
			}
		}
		return sides;
	}
}
