package com.createengines.content.pack;

import java.util.HashMap;
import java.util.Map;

import org.jetbrains.annotations.Nullable;

import com.createengines.engine.Wiring;
import com.simibubi.create.Create;

import net.createmod.catnip.levelWrappers.SchematicLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A design level whose blocks may be replaced after they are placed, as on the bench. {@link SchematicLevel} keeps a block
 * entity by its position in the level but clears it by its offset from the corner, so it never clears one: a tank put where a
 * pump was would keep the pump's block entity, join no pipe and count as loose.
 */
public class DesignLevel extends SchematicLevel implements Wiring {

	/** Where its sounds and particles come out, or null for a level nobody is to notice, such as one only being measured. */
	private @Nullable DesignOutlet outlet;
	/** The world a pack stands in and the block it is in it; both null for a design that stands nowhere. */
	private @Nullable Level world;
	private @Nullable BlockPos site;

	/** The signals the pack's controllers hand its blocks. Not saved. */
	private final Map<BlockPos, Integer> wires = new HashMap<>();

	public DesignLevel(BlockPos corner, Level world) {
		super(corner, world);
	}

	/** All of a design is here. The inherited answer asks a chunk source that builds a new chunk for every question. */
	@Override
	public boolean isLoaded(BlockPos pos) {
		return !isOutsideBuildHeight(pos);
	}

	@Override
	public int wired(BlockPos pos) {
		return wires.isEmpty() ? 0 : wires.getOrDefault(pos, 0);
	}

	/** Hands the blocks at {@code parts} a signal; {@link #unwire} first. */
	void wire(Iterable<BlockPos> parts, int signal) {
		for (BlockPos pos : parts)
			wires.put(pos.immutable(), signal);
	}

	void unwire() {
		wires.clear();
	}

	/** Where the parts of this design are, for one that asks about its surroundings. */
	void standsAt(Level world, BlockPos site) {
		this.world = world;
		this.site = site;
	}

	public @Nullable Level world() {
		return world;
	}

	public @Nullable BlockPos site() {
		return site;
	}

	/** From here on what is heard in this level is heard in the world through {@code outlet}; null for nothing more. */
	public void open(@Nullable DesignOutlet outlet) {
		this.outlet = outlet;
	}

	@Override
	public void playSound(@Nullable Player except, double x, double y, double z, SoundEvent sound, SoundSource source, float volume,
		float pitch) {
		playSeededSound(except, x, y, z, Holder.direct(sound), source, volume, pitch, 0);
	}

	@Override
	public void playSeededSound(@Nullable Player except, double x, double y, double z, Holder<SoundEvent> sound, SoundSource source,
		float volume, float pitch, long seed) {
		if (outlet != null)
			outlet.sound(x, y, z, sound, source, volume, pitch);
	}

	/**
	 * Call when this level is done with. Create keeps a table of every level's rotation networks for as long as the game runs, and
	 * takes a level out of it only when a world unloads, so each pack and each measuring would stay in memory with all its blocks.
	 */
	public void forget() {
		Create.TORQUE_PROPAGATOR.onUnloadWorld(this);
	}

	/** Particles from the server, in the world or, for a block of a design, where the design stands in it. */
	public static void burst(Level level, ParticleOptions particle, double x, double y, double z, int count, double wide, double tall,
		double deep, double speed) {
		if (level instanceof ServerLevel server)
			server.sendParticles(particle, x, y, z, count, wide, tall, deep, speed);
		else if (level instanceof DesignLevel design && design.outlet != null)
			design.outlet.particles(particle, x, y, z, count, wide, tall, deep, speed);
	}

	@Override
	public boolean setBlock(BlockPos pos, BlockState state, int flags) {
		boolean set = super.setBlock(pos, state, flags);
		BlockEntity held = blockEntities.get(pos);
		if (held == null)
			return set;
		if (held.getType()
			.isValid(state)) {
			// Create's propagation reads the entity's copy of the state
			held.setBlockState(state);
		} else {
			held.setRemoved();
			blockEntities.remove(pos);
			renderedBlockEntities.remove(held);
		}
		return set;
	}
}
