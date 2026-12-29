package com.createengines.client;

import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * The hand on the mouse of one of the film's people. No two of its moves are alike: a flick is quick or lazy, goes in a slight bow, falls
 * short or a little past, and is put right after; and a look that rests is never quite still, nor quite on the thing. Part of
 * {@link ShowcaseRunFilm}.
 */
final class ShowcaseRunFilmMouse {

	/** Degrees off from which on it is a new flick, and not the same look going along with something. */
	private static final float FLICK = 7;

	private final RandomSource random;
	/** How quick the hand is; 1 is nobody in a hurry. */
	private final float haste;
	private Vec3 mark;
	private float yaw;
	private float pitch;
	private float fromYaw;
	private float fromPitch;
	private int flick;
	private int flicks;
	/** This flick's own: how suddenly it starts, how far it goes, how it swings past, and how it bows. */
	private float sudden;
	private float share;
	private float past;
	private float bow;
	/** Where the look rests beside its mark, for how long, and how closely it goes along. */
	private float asideYaw;
	private float asidePitch;
	private int rest;
	private float pull = 0.25f;
	private float speedYaw;
	private float speedPitch;

	ShowcaseRunFilmMouse(RandomSource random, float haste) {
		this.random = random;
		this.haste = haste;
	}

	float yaw() {
		return yaw;
	}

	float pitch() {
		return pitch;
	}

	void cut(float yaw, float pitch) {
		this.yaw = yaw;
		this.pitch = pitch;
		mark = null;
		flick = flicks = 0;
		speedYaw = speedPitch = 0;
	}

	void lookAt(Vec3 point) {
		mark = point;
	}

	/** Whether the look is within so many degrees of its mark: as near as one has to be to click on it. */
	boolean on(Vec3 eyes, float degrees) {
		return mark != null && off(eyes) < degrees;
	}

	private float off(Vec3 eyes) {
		return (float) Math.hypot(Mth.wrapDegrees(yawTo(eyes) - yaw) * Mth.cos(pitch * Mth.DEG_TO_RAD), pitchTo(eyes) - pitch);
	}

	private float yawTo(Vec3 eyes) {
		return (float) Math.toDegrees(Math.atan2(eyes.x - mark.x, mark.z - eyes.z));
	}

	private float pitchTo(Vec3 eyes) {
		return (float) -Math.toDegrees(Math.atan2(mark.y - eyes.y, Math.hypot(mark.x - eyes.x, mark.z - eyes.z)));
	}

	private float around(float middle, float spread) {
		return middle + (float) random.nextGaussian() * spread;
	}

	/** One tick of the hand. */
	void move(Vec3 eyes) {
		if (mark == null)
			return;
		if (flick >= flicks && off(eyes) > FLICK + Math.abs(asideYaw) + Math.abs(asidePitch))
			begin(off(eyes));
		float toYaw = yawTo(eyes);
		float toPitch = pitchTo(eyes);
		if (flick < flicks) {
			float t = (float) ++flick / flicks;
			float smooth = t * t * (3 - 2 * t);
			float thrown = 1 - (1 - t) * (1 - t) * (1 - t);
			float at = Mth.lerp(sudden, smooth, thrown) * share + past * t * Mth.sin(Mth.PI * t);
			yaw = fromYaw + Mth.wrapDegrees(toYaw - fromYaw) * at;
			pitch = Mth.clamp(Mth.lerp(at, fromPitch, toPitch) + bow * Mth.sin(Mth.PI * t), -89, 89);
			return;
		}
		if (rest-- <= 0) {
			boolean fidget = random.nextInt(5) == 0;
			rest = 6 + random.nextInt(fidget ? 14 : 45);
			asideYaw = around(0, fidget ? 5 : 1.8f);
			asidePitch = around(0, fidget ? 3 : 1.2f);
			pull = 0.12f + 0.25f * random.nextFloat();
		}
		speedYaw = Mth.lerp(0.5f, speedYaw, Mth.wrapDegrees(toYaw + asideYaw - yaw) * pull);
		speedPitch = Mth.lerp(0.5f, speedPitch, (toPitch + asidePitch - pitch) * pull);
		yaw += speedYaw;
		pitch = Mth.clamp(pitch + speedPitch, -89, 89);
	}

	private void begin(float far) {
		fromYaw = yaw;
		fromPitch = pitch;
		flick = 0;
		flicks = Math.max(2, Math.round((1.6f + far / 24) / haste * (0.7f + 0.9f * random.nextFloat())));
		sudden = random.nextFloat();
		// A long way is often gone in two moves
		share = far > 45 && random.nextInt(5) < 2 ? 0.7f + 0.2f * random.nextFloat() : 1;
		past = around(0.03f, 0.06f);
		bow = around(0, Math.min(5, far * 0.07f));
		speedYaw = speedPitch = 0;
		asideYaw = asidePitch = 0;
		rest = 3 + random.nextInt(20);
	}
}
