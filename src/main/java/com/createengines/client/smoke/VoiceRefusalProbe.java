package com.createengines.client.smoke;

import com.createengines.registry.CESounds;
import com.createengines.smoke.SmokeReport;

import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Part of {@link ThreadChurnAudit}: refuses the engine voices for a moment, as a mod that culls far sounds does while it
 * still goes by where the camera was before a teleport, and times how soon a note is back. Such a mod judges a voice by
 * where it is when played, so none may be started at the world's origin, as the shared voice once was.
 */
final class VoiceRefusalProbe {

	/** Ticks every engine voice is refused for. */
	private static final int REFUSING = 10;
	/** Ticks from the first refusal within which a note is to be playing again. */
	private static final int BACK_WITHIN = 40;

	private int since = -1;
	private int refused;
	private int atOrigin;
	private int backAfter = -1;
	private final java.util.function.Consumer<PlaySoundEvent> refuse = this::refuse;

	private void refuse(PlaySoundEvent event) {
		var sound = event.getOriginalSound();
		if (!sound.getLocation()
			.equals(CESounds.ENGINE_NOTE.get()
				.getLocation()))
			return;
		if (sound.getX() == 0 && sound.getY() == 0 && sound.getZ() == 0)
			atOrigin++;
		if (since < REFUSING) {
			refused++;
			event.setSound(null);
		}
	}

	/** Stops every sound, so the engines must start their voices again, and refuses those for a while. */
	void begin() {
		since = 0;
		NeoForge.EVENT_BUS.addListener(refuse);
		Minecraft.getInstance()
			.getSoundManager()
			.stop();
	}

	/** One tick after {@link #begin}, told how many notes are playing; returns whether it is done. */
	boolean tick(SmokeReport report, int notes) {
		if (since < 0 || Minecraft.getInstance()
			.isPaused())
			return false;
		since++;
		if (backAfter < 0 && since > REFUSING && notes > 0)
			backAfter = since;
		if (since < BACK_WITHIN)
			return false;
		NeoForge.EVENT_BUS.unregister(refuse);
		report.metric("thread churn: ticks until a refused note was back", backAfter, "");
		report.check("threads", "an engine note comes back soon after the sound engine refused it", refused > 0 && backAfter >= 0,
			refused == 0 ? "nothing was refused, so nothing was tried" : "none " + BACK_WITHIN + " ticks after, " + refused + " refused");
		report.check("threads", "no engine voice is started at the world's origin", atOrigin == 0, atOrigin + " were");
		since = -1;
		return true;
	}
}
