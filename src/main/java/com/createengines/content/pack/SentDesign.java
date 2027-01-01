package com.createengines.content.pack;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;

/**
 * A design as it goes to a client in a block entity's tag: packed into one compressed array of bytes. A client reads the tag that
 * comes with a chunk under a quota of 2 MiB of memory, which every compound and string counts against, and is disconnected over
 * it (and again on every join). A full Benchtop Designer, or a very large pack, is well over that as plain NBT; as bytes it is a
 * few tens of kilobytes. Only what is sent: nothing is saved in this form.
 */
public final class SentDesign {

	private SentDesign() {
	}

	/** Puts {@code design} into {@code tag} under {@code key}. */
	public static void put(CompoundTag tag, String key, CompoundTag design) {
		ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		try {
			NbtIo.writeCompressed(design, bytes);
		} catch (IOException e) {
			throw new UncheckedIOException("A byte array does not fail to write", e);
		}
		tag.putByteArray(key, bytes.toByteArray());
	}

	/** What {@link #put} put under {@code key}; empty when there is nothing there or it cannot be read. */
	public static CompoundTag get(CompoundTag tag, String key) {
		byte[] bytes = tag.getByteArray(key);
		if (bytes.length == 0)
			return new CompoundTag();
		try {
			return NbtIo.readCompressed(new ByteArrayInputStream(bytes), NbtAccounter.unlimitedHeap());
		} catch (IOException e) {
			return new CompoundTag();
		}
	}
}
