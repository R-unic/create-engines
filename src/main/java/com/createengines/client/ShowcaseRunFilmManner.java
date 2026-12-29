package com.createengines.client;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * What one of the film's people does beside what they are doing, each in their own way: where they look as they walk, how they shift about
 * as they work, when they break into a run, and what they pass the time with. Part of {@link ShowcaseRunFilm}.
 */
final class ShowcaseRunFilmManner {

	private final ShowcaseRunFilmActor actor;
	private final BlockPos corner;
	private final RandomSource random;
	/** How restless they are, from 0 to 1. */
	private final float restless;
	/** Where they look as they go, beside the way ahead, and for how long. */
	private float gazeYaw;
	private float gazePitch = 12;
	private int gaze;
	/** A few steps aside, and how long until the next. */
	private Vec3 step = Vec3.ZERO;
	private int stepping;
	private int still;
	private double runFrom = 5;
	private int halt;
	private int idle;

	ShowcaseRunFilmManner(ShowcaseRunFilmActor actor, BlockPos corner, RandomSource random, float restless) {
		this.actor = actor;
		this.corner = corner;
		this.random = random;
		this.restless = restless;
	}

	/** Ticks between one thing and the next: few in the middle of a row, but now and then a moment's thought. */
	int pause(boolean same) {
		if (same)
			return random.nextInt(6) == 0 ? 7 + random.nextInt(9) : 1 + random.nextInt(4);
		return random.nextInt(4) == 0 ? 10 + random.nextInt(12) : 3 + random.nextInt(5);
	}

	/** How long a look is held that was to be held so long. */
	int length(int ticks) {
		return Math.max(6, Math.round(ticks * (0.6f + 0.6f * random.nextFloat())));
	}

	/** Set out: sometimes at a run at once, sometimes at a stroll. */
	void setOut() {
		runFrom = 3 + 5 * random.nextDouble() * (1.4 - restless);
		gaze = 0;
		halt = 0;
	}

	boolean runs(double left) {
		return left > runFrom || actor.isSprinting() && left > 2;
	}

	/** Not at every landing, and some hardly ever. */
	boolean leaps() {
		return random.nextFloat() < 0.15f + 0.5f * restless;
	}

	/** They do not stop dead at a thing they come by: a few steps more the way they were going. */
	void carryOn(Vec3 way) {
		step = way.normalize();
		stepping = 2 + random.nextInt(5);
	}

	/** That way, or round whoever stands in it; null when there is nobody to go round. */
	Vec3 round(ServerLevel level, Vec3 way) {
		LivingEntity other = other(level);
		if (other == null)
			return null;
		Vec3 to = new Vec3(other.getX() - actor.getX(), 0, other.getZ() - actor.getZ());
		if (to.length() > 1.6 || to.normalize()
			.dot(way) < 0.4)
			return null;
		// To the side they are not on
		float side = to.x * way.z - to.z * way.x > 0 ? -1 : 1;
		for (float turn : new float[] {side, -side}) {
			Vec3 past = way.yRot(turn);
			if (ShowcaseRunFilmPath.level(level, corner, actor.position(), past.scale(0.7)))
				return past;
		}
		return null;
	}

	/** Whether they stop on the way for a moment, something having caught their eye. */
	boolean halts(double left) {
		if (halt > 0)
			return --halt > 0;
		if (left > 5 && !actor.isSprinting() && random.nextInt(130) == 0) {
			halt = 6 + random.nextInt(14);
			gazeYaw = (random.nextBoolean() ? 1 : -1) * (40 + random.nextInt(60));
			gazePitch = random.nextInt(30) - 12;
			gaze = halt + 4;
		}
		return halt > 0;
	}

	/** Where the eyes are as they go that way: ahead for the most part, at the ground, and off to one side now and then. */
	Vec3 gaze(Vec3 ahead) {
		if (gaze-- <= 0) {
			boolean aside = !actor.isSprinting() && random.nextInt(6) == 0;
			gaze = aside ? 7 + random.nextInt(12) : 8 + random.nextInt(34);
			gazeYaw = aside ? (random.nextBoolean() ? 1 : -1) * (35 + random.nextInt(50)) : (float) random.nextGaussian() * (actor.isSprinting() ? 4 : 13);
			gazePitch = aside ? random.nextInt(25) - 10 : 10 + (float) random.nextGaussian() * 9;
		}
		return ahead(ahead, gazeYaw, gazePitch);
	}

	/** Eyes on the way, for a while: there is something to run into. */
	Vec3 mind(Vec3 ahead) {
		gaze = 5;
		gazeYaw = 0;
		return ahead(ahead, 0, gazePitch);
	}

	private Vec3 ahead(Vec3 way, float yaw, float pitch) {
		Vec3 look = Vec3.directionFromRotation(pitch, (float) Math.toDegrees(Math.atan2(-way.x, way.z)) + yaw);
		return actor.getEyePosition()
			.add(look.scale(7));
	}

	/**
	 * The keys tapped by somebody who stands and works: a step nearer to what is out at arm's length, one back from what is under their
	 * nose, and one to the side for no reason at all.
	 */
	Vec3 shuffle(ServerLevel level, Vec3 work) {
		if (stepping > 0) {
			stepping--;
			return free(level, step) ? step : Vec3.ZERO;
		}
		if (still-- > 0)
			return Vec3.ZERO;
		still = 5 + random.nextInt((int) (55 - 35 * restless));
		stepping = 2 + random.nextInt(5);
		Vec3 to = work == null ? Vec3.ZERO : new Vec3(work.x - actor.getX(), 0, work.z - actor.getZ());
		double far = to.length();
		double turn = random.nextGaussian() * 0.5;
		if (far > 2.6)
			step = to.normalize();
		else if (far > 0.01 && far < 1.3)
			step = to.normalize()
				.scale(-1);
		else {
			float yaw = actor.getYRot() * Mth.DEG_TO_RAD + (random.nextBoolean() ? Mth.HALF_PI : -Mth.HALF_PI);
			step = new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw));
		}
		step = step.yRot((float) turn);
		return free(level, step) ? step : Vec3.ZERO;
	}

	private boolean free(ServerLevel level, Vec3 way) {
		LivingEntity other = other(level);
		Vec3 next = actor.position()
			.add(way.scale(0.55));
		return (other == null || other.position()
			.distanceTo(next) > 1.2) && ShowcaseRunFilmPath.level(level, corner, actor.position(), way.scale(0.55));
	}

	/** Nothing to do: a look at the other, at their own work, or at nothing; a few steps; a hop. */
	void idle(ServerLevel level, Vec3 work) {
		actor.walk(stepping > 0 ? shuffle(level, null) : Vec3.ZERO, false);
		if (idle-- > 0)
			return;
		idle = 8 + random.nextInt((int) (60 - 30 * restless));
		int what = random.nextInt(12);
		if (what < 3) {
			LivingEntity other = other(level);
			if (other != null) {
				actor.lookAt(other.getEyePosition());
				return;
			}
		}
		if (what < 5 && work != null) {
			actor.lookAt(work.add(random.nextGaussian() * 0.6, random.nextGaussian() * 0.4, random.nextGaussian() * 0.6));
			return;
		}
		if (what == 5) {
			actor.hop();
			return;
		}
		float yaw = actor.getYRot() + (float) random.nextGaussian() * 55;
		Vec3 way = Vec3.directionFromRotation(0, yaw);
		actor.lookAt(ahead(way, 0, 6 + (float) random.nextGaussian() * 14));
		if (what > 8) {
			step = way;
			stepping = 4 + random.nextInt(12);
			still = 20;
		}
	}

	private LivingEntity other(ServerLevel level) {
		LivingEntity nearest = null;
		for (LivingEntity found : level.getEntitiesOfClass(LivingEntity.class, actor.getBoundingBox()
			.inflate(12), found -> found != actor && !found.isSpectator() && !found.isInvisible()))
			if (nearest == null || found.distanceToSqr(actor) < nearest.distanceToSqr(actor))
				nearest = found;
		return nearest;
	}

	/** At the wheel: the road, a dial, the side, each for as long as it takes. */
	void drive(float ahead) {
		if (gaze-- <= 0) {
			int what = random.nextInt(6);
			gaze = what < 4 ? 25 + random.nextInt(70) : 8 + random.nextInt(16);
			gazeYaw = what == 4 ? (random.nextBoolean() ? 50 : -50) : (float) random.nextGaussian() * 7;
			gazePitch = what == 5 ? 32 : 4 + (float) random.nextGaussian() * 4;
		}
		actor.lookAt(ahead(Vec3.directionFromRotation(0, ahead), gazeYaw, gazePitch));
	}
}
