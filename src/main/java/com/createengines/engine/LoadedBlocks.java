package com.createengines.engine;

import org.jetbrains.annotations.Nullable;

import net.createmod.catnip.levelWrappers.SchematicLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;

/**
 * Block entity lookups that stay inside the chunks that are already loaded. A bare {@code Level.getBlockEntity} loads
 * the chunk it asks about, so an engine, a camshaft or a cable of parts that reaches across the edge of the loaded
 * area would keep pulling in chunks nobody is near, one lookup a tick.
 */
public final class LoadedBlocks {

	private LoadedBlocks() {
	}

	/**
	 * Whether the chunk holding {@code pos} is loaded, as {@code Level.isLoaded} says, but allocating nothing. The level's own
	 * answer goes through {@code ServerChunkCache.hasChunk}, which builds a {@code ChunkPos} (24 bytes) for every call: the JIT
	 * drops it only when it inlines the whole chain, so a block asking each tick allocated or not as the compiler happened to
	 * go (the alternator's allocation test failed now and then on it). A design level (a packed engine's) holds all of its blocks,
	 * and its chunk source builds a whole new chunk for every question put to it, so it is never asked.
	 */
	public static boolean isLoaded(Level level, BlockPos pos) {
		if (level.isOutsideBuildHeight(pos))
			return false;
		return level instanceof SchematicLevel || level.getChunkSource()
			.getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) != null;
	}

	/**
	 * The block entity at {@code pos}, or null if there is none or its chunk is not loaded. One chunk lookup, which
	 * answers both questions: asking {@code isLoaded} and then {@code getBlockEntity} looked the chunk up twice, and
	 * this runs a dozen times per engine per tick.
	 */
	public static @Nullable BlockEntity blockEntity(Level level, BlockPos pos) {
		if (level.isOutsideBuildHeight(pos))
			return null;
		// A design level has no chunks, holds everything in the design, and nothing in it can pull a chunk in
		if (level instanceof SchematicLevel)
			return level.getBlockEntity(pos);
		LevelChunk chunk = level.getChunkSource()
			.getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
		return chunk == null ? null : chunk.getBlockEntity(pos, LevelChunk.EntityCreationType.IMMEDIATE);
	}
}
