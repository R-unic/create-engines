package com.createengines.forge.shim;

import net.minecraftforge.eventbus.api.Event;

/** NeoForge's frame event; {@link ShimEvents} posts it from Forge's render tick. */
public abstract class RenderFrameEvent extends Event {

	private float partialTick;

	public float getPartialTick() {
		return partialTick;
	}

	public static class Pre extends RenderFrameEvent {
		public Pre() {
		}

		Pre(float partialTick) {
			((RenderFrameEvent) this).partialTick = partialTick;
		}
	}
}
