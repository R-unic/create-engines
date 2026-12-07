package com.createengines.forge.shim;

import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;

/** 1.21 reads a block position by its key, and says when there is none. */
public final class NbtCompat {

	private NbtCompat() {
	}

	public static Optional<BlockPos> readBlockPos(CompoundTag tag, String key) {
		return tag.contains(key, Tag.TAG_COMPOUND) ? Optional.of(NbtUtils.readBlockPos(tag.getCompound(key))) : Optional.empty();
	}
}
