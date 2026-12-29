package com.createengines.client;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * How somebody in the film gets up to what is over their head, and down again: they jump and put a block under their feet, and dig
 * themselves down when they are done, as every player does. Part of {@link ShowcaseRunFilm}.
 */
final class ShowcaseRunFilmPillar {

	/** How far off the middle of the block they may stand before they jump. */
	private static final double OFF = 0.2;

	private final ShowcaseRunFilmActor actor;
	private final ShowcaseRunFilmDeeds deeds;

	ShowcaseRunFilmPillar(ShowcaseRunFilmActor actor, ShowcaseRunFilmDeeds deeds) {
		this.actor = actor;
		this.deeds = deeds;
	}

	/** One tick of the way up, with the pillar's foot there; true when they stand on so many blocks. */
	boolean up(ServerLevel level, BlockPos foot, ItemStack block, int count) {
		int built = built(level, foot, count);
		if (built >= count && actor.onGround()) {
			actor.walk(Vec3.ZERO, false);
			return true;
		}
		actor.setItemSlot(EquipmentSlot.MAINHAND, block);
		BlockPos next = foot.above(built);
		settle(next);
		if (built >= count)
			return false;
		if (actor.onGround()) {
			if (off(next) < OFF && actor.on(20))
				actor.hop();
		} else if (actor.getY() > next.getY() + 1.02) {
			BlockHitResult hit = ShowcaseRunFilmReach.against(level, actor.getEyePosition(), next, Direction.DOWN, false);
			if (hit != null)
				deeds.put(level, next, hit, false);
		}
		return false;
	}

	/** One tick of the way down; true when the pillar is gone and they stand on the ground. */
	boolean down(ServerLevel level, BlockPos foot, int count) {
		int built = built(level, foot, count);
		settle(foot.above(Math.max(0, built - 1)));
		if (!actor.onGround())
			return false;
		if (built == 0)
			return true;
		deeds.dig(level, foot.above(built - 1));
		return false;
	}

	private static int built(ServerLevel level, BlockPos foot, int count) {
		int built = 0;
		while (built < count && !level.getBlockState(foot.above(built))
			.canBeReplaced())
			built++;
		return built;
	}

	/** Eyes down, and a small step back to the middle. */
	private void settle(BlockPos on) {
		actor.lookAt(new Vec3(on.getX() + 0.55, on.getY(), on.getZ() + 0.45));
		Vec3 way = new Vec3(on.getX() + 0.5 - actor.getX(), 0, on.getZ() + 0.5 - actor.getZ());
		boolean steps = actor.onGround() && way.length() > OFF * 0.7;
		actor.sneak(steps);
		if (steps)
			actor.thread(way.normalize(), false);
		else
			actor.walk(Vec3.ZERO, false);
	}

	private double off(BlockPos on) {
		return Math.hypot(on.getX() + 0.5 - actor.getX(), on.getZ() + 0.5 - actor.getZ());
	}
}
