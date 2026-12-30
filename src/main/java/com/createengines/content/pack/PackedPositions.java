package com.createengines.content.pack;

import java.util.function.UnaryOperator;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;

/**
 * The positions a block entity saves about its own structure (benchtop designer, docs/ROADMAP-3.0.md, stage 4): a multiblock
 * tank's, vault's, vessel's or silo's {@code Controller} and {@code LastKnownPos}, and a belt's {@code Controller}. Create and the
 * mods built on it save them as absolute positions, so a design keeps them counted from its lowest corner, as it keeps every
 * block, and they are turned back wherever it is set down. A position outside the design's box is left as it is.
 */
final class PackedPositions {

	private static final String[] KEYS = {"Controller", "LastKnownPos"};

	private PackedPositions() {
	}

	/** {@code data} with the positions inside the box at {@code corner} counted from that corner. */
	static CompoundTag relative(CompoundTag data, BlockPos corner, BlockPos size) {
		return move(data, corner, BlockPos.ZERO, size);
	}

	/** {@code data} from {@link #relative} with its positions counted in the level again, the box's lowest corner at {@code corner}. */
	static CompoundTag absolute(CompoundTag data, BlockPos corner, BlockPos size) {
		return move(data, BlockPos.ZERO, corner, size);
	}

	/** Moves each position within {@code size} of {@code from} to the same place within {@code to}; a copy, if anything moves. */
	private static CompoundTag move(CompoundTag data, BlockPos from, BlockPos to, BlockPos size) {
		return each(data, from, size, offset -> offset.offset(to));
	}

	/** {@code data} from {@link #relative} with each position inside the box of {@code size} where {@code place} puts it. */
	static CompoundTag mapped(CompoundTag data, BlockPos size, UnaryOperator<BlockPos> place) {
		return each(data, BlockPos.ZERO, size, place);
	}

	/** Each position within {@code size} of {@code from} rewritten from its offset; a copy, if anything moves. */
	private static CompoundTag each(CompoundTag data, BlockPos from, BlockPos size, UnaryOperator<BlockPos> to) {
		CompoundTag moved = data;
		for (String key : KEYS) {
			if (!data.contains(key))
				continue;
			BlockPos saved = NbtUtils.readBlockPos(data, key)
				.orElse(null);
			if (saved == null)
				continue;
			BlockPos offset = saved.subtract(from);
			if (offset.getX() < 0 || offset.getY() < 0 || offset.getZ() < 0 || offset.getX() >= size.getX()
				|| offset.getY() >= size.getY() || offset.getZ() >= size.getZ())
				continue;
			if (moved == data)
				moved = data.copy();
			moved.put(key, NbtUtils.writeBlockPos(to.apply(offset)));
		}
		return moved;
	}
}
