package com.createengines.mixin;

import java.util.Queue;
import java.util.function.BooleanSupplier;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.server.level.ChunkMap;

/**
 * Lets one pass over the chunks being unloaded run only what was queued when it began, so that a GameTest server cannot
 * spin in it for good.
 * <p>
 * A chunk on its way out that world generation still holds queues itself again, and generation needs the server thread to
 * finish its part. A game leaves the pass when the tick's time is up. A GameTest server ticks far faster than twenty a
 * second, so the time it counts from is always ahead of the clock and is never up, and while stopping the game gives no
 * limit at all: the thread then waits for work that only it can do. CI rows sat in that until Gradle killed them.
 * <p>
 * Applied on the GameTest runs alone ({@code com.createengines.MixinGate}): a game's chunk map is never touched.
 */
@Mixin(ChunkMap.class)
public abstract class GameTestUnloadMixin {

	/** What this pass has still to run; negative before its first look at the queue. */
	@Unique
	private int createengines$left;

	@Inject(method = "processUnloads", at = @At("HEAD"), require = 1)
	private void createengines$startPass(BooleanSupplier hasMoreTime, CallbackInfo ci) {
		createengines$left = -1;
	}

	@Redirect(method = "processUnloads", at = @At(value = "INVOKE", target = "Ljava/util/Queue;poll()Ljava/lang/Object;",
		remap = false), require = 1)
	private Object createengines$onlyWhatWasQueued(Queue<?> queue) {
		// Counted at the first look, after the chunks this pass drops have queued themselves
		if (createengines$left < 0)
			createengines$left = queue.size();
		if (createengines$left == 0)
			return null;
		createengines$left--;
		return queue.poll();
	}
}
