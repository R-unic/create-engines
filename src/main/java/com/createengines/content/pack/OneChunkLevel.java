package com.createengines.content.pack;

import net.createmod.catnip.levelWrappers.SchematicChunkSource;
import net.createmod.catnip.levelWrappers.SchematicLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkAccess;

/**
 * A level a design is held or seen in, which builds its stand-in chunk once. A {@link SchematicLevel} builds a whole new chunk,
 * with a level inside it, for every question put to its chunks ({@code isLoaded}, {@code hasChunk}, {@code getChunk}), and a
 * pack's renderers ask one of every cylinder every frame: the garbage of it stalled the game. The chunk holds nothing and has no
 * place of its own, so one answers them all.
 */
public class OneChunkLevel extends SchematicLevel {

	public OneChunkLevel(BlockPos corner, Level template) {
		super(corner, template);
		setChunkSource(new OneChunk(this));
	}

	private static final class OneChunk extends SchematicChunkSource {

		/** Volatile: a client's mesh threads ask too. Two that ask at once may each build one, and either serves. */
		private volatile ChunkAccess stand;

		private OneChunk(Level level) {
			super(level);
		}

		@Override
		public ChunkAccess getChunk(int x, int z) {
			ChunkAccess made = stand;
			if (made == null)
				stand = made = super.getChunk(x, z);
			return made;
		}
	}
}
