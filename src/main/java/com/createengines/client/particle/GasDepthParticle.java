package com.createengines.client.particle;

import com.createengines.content.effects.ParticleLayerOrder;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.world.phys.Vec3;

/**
 * The depth of one {@link GasParticle} ({@link ParticleLayerOrder#GAS_DEPTH}). The game draws a particle once, in one
 * layer, so the second pass over a puff is a particle of its own, which goes where its puff goes and with it.
 */
final class GasDepthParticle extends Particle {

	private final GasParticle puff;

	GasDepthParticle(ClientLevel level, GasParticle puff) {
		super(level, 0, 0, 0);
		this.puff = puff;
		follow();
		// A tick past the puff's own, in case the engine dropped the puff without ending it
		lifetime = puff.getLifetime() + 1;
	}

	@Override
	public void tick() {
		if (!puff.isAlive() || age++ >= lifetime) {
			remove();
			return;
		}
		follow();
	}

	/** Keeps to the puff: where it is, is where the game looks to decide whether this is in sight at all. */
	private void follow() {
		Vec3 at = puff.where();
		setPos(at.x, at.y, at.z);
	}

	@Override
	public void render(VertexConsumer buffer, Camera camera, float partialTick) {
		if (puff.isAlive())
			puff.renderBehind(buffer, camera, partialTick);
	}

	@Override
	public ParticleRenderType getRenderType() {
		return ParticleLayer.GAS_DEPTH;
	}
}
