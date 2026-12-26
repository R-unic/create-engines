package com.createengines.compat.kubejs;

import net.minecraft.core.Direction;

/** How a blockstate turns a model built upright to face another way, as the mod's own cylinders and heads are turned. */
final class Turns {

	private Turns() {
	}

	static int x(Direction facing) {
		return facing == Direction.UP ? 0 : facing == Direction.DOWN ? 180 : 90;
	}

	static int y(Direction facing) {
		return facing.getAxis()
			.isVertical() ? 0 : ((int) facing.toYRot() + 180) % 360;
	}
}
