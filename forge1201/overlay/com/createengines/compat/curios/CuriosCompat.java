package com.createengines.compat.curios;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;

/** Curios is not wired up on the port yet: every answer is the main build's for a game without it. */
public final class CuriosCompat {

	public static final String MOD_ID = "curios";

	private CuriosCompat() {
	}

	public static boolean installed() {
		return false;
	}

	public static boolean wears(LivingEntity wearer, Item item) {
		return false;
	}
}
