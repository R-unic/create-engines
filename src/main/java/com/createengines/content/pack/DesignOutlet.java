package com.createengines.content.pack;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Where what is heard and seen in a design level comes out in the world: nobody stands in a design level, so a rod thrown in a
 * packed engine, or a block set down in the Benchtop Designer, would pass in silence. Server only.
 *
 * @param world    the world the design stands in
 * @param from     the design's lowest corner in its own level
 * @param at       where that corner is in the world
 * @param scale    how big a block of the design is in the world
 * @param loudness how loud its sounds are beside the full-size block's
 * @param pitch    how much higher they are
 */
public record DesignOutlet(Level world, BlockPos from, Vec3 at, double scale, float loudness, float pitch) {

	private Vec3 out(double x, double y, double z) {
		return at.add(new Vec3(x - from.getX(), y - from.getY(), z - from.getZ()).scale(scale));
	}

	/** A sound made in the design, heard by everyone near: no client plays its own share of a design's sounds. */
	void sound(double x, double y, double z, Holder<SoundEvent> sound, SoundSource source, float volume, float pitch) {
		Vec3 heard = out(x, y, z);
		world.playSound(null, heard.x, heard.y, heard.z, sound.value(), source, volume * loudness, Math.min(2, pitch * this.pitch));
	}

	/** A burst made in the design: as wide and as fast as the design is big, and thinner, since a puff cannot be made smaller. */
	void particles(ParticleOptions particle, double x, double y, double z, int count, double wide, double tall, double deep, double speed) {
		if (!(world instanceof ServerLevel server))
			return;
		Vec3 seen = out(x, y, z);
		server.sendParticles(particle, seen.x, seen.y, seen.z, (int) Math.ceil(count * Math.sqrt(scale)), wide * scale, tall * scale,
			deep * scale, speed * scale);
	}
}
