package com.createengines.client;

import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;

import com.createengines.CreateEngines;
import com.createengines.client.ShowcaseRunFilmJobs.Job;
import com.createengines.client.ShowcaseRunFilmJobs.Kind;
import com.createengines.client.ShowcaseRunFilmJobs.Step;
import com.createengines.client.ShowcaseRunFilmTruckBody.Sheet;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Has one of the film's people do a job as a player would: it goes near enough, turns to the thing, and does it, one after the
 * other at the pace of somebody who builds. What it does to the world is {@link ShowcaseRunFilmDeeds}, how it carries itself {@link ShowcaseRunFilmManner}.
 * Part of {@link ShowcaseRunFilm}.
 */
final class ShowcaseRunFilmHand {

	private static final double EYES = 1.62;
	/** How far a player reaches, less a little; and over the truck's bonnet, where there is no standing nearer. */
	private static final double REACH = 4;
	private static final double FAR = 5.3;
	/** From here on it jumps as it runs. */
	private static final double LEAP = 6;
	/** Farther apart than this are only corners with a clear way between them. */
	private static final double NEXT = 1.8;
	/** How many degrees off a click still falls on a block at arm's length. */
	private static final float CLICK = 9;

	private final ShowcaseRunFilmActor actor;
	private final BlockPos corner;
	private final RandomSource random = RandomSource.create();
	private final ShowcaseRunFilmDeeds deeds;
	private final ShowcaseRunFilmManner manner;
	private Job job;
	private int index;
	/** Ticks on this step, and until the next. */
	private int since;
	private int pause;
	private int done;
	private int tries;
	private int length;
	/** Whether it crouches until the last of a stack is put down. */
	private boolean crouched;
	/** What it worked on last. */
	private Vec3 last;
	private List<Vec3> way;
	private int leg;
	/** How near it goes this time before it reaches out. */
	private double comfort;
	private Vec3 before = Vec3.ZERO;
	private int stuck;
	private Vec3 aim;
	private LivingEntity tended;
	/** What the last block left when it broke, and for how long it has been gone after. */
	private ItemEntity dropped;
	private int gathering;

	ShowcaseRunFilmHand(ShowcaseRunFilmActor actor, BlockPos corner, float restless) {
		this.actor = actor;
		this.corner = corner;
		deeds = new ShowcaseRunFilmDeeds(actor);
		manner = new ShowcaseRunFilmManner(actor, corner, random, restless);
	}

	/**
	 * Begins a job at its place, the first {@code skip} things of it done already, or leaves off. What was left to do of the last one has
	 * been done meanwhile, while the camera was away.
	 */
	void begin(ServerLevel level, Job next, int skip) {
		// What it had just broken loose it has picked up by now
		if (dropped != null)
			dropped.discard();
		if (job != null)
			for (; index < job.steps()
				.size(); index++)
				already(level, job.steps()
					.get(index));
		job = next;
		index = 0;
		clear();
		pause = 0;
		last = null;
		crouched = false;
		actor.walk(Vec3.ZERO, false);
		actor.sneak(false);
		if (job == null)
			return;
		actor.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
		for (Step step : job.steps())
			switch (step.kind()) {
			case SET -> deeds.set(level, step.cell(level, corner), step.text());
			// The bed is still empty there, and the barrel is not
			case LOAD -> deeds.load(level, BlockPos.containing(step.x(), step.y(), step.z()), "air", null);
			case TAKE -> deeds.fill(level, step.cell(level, corner), step.text(), step.count());
			default -> {
			}
			}
		for (; index < skip; index++)
			already(level, job.steps()
				.get(index));
		double x = corner.getX() + job.x();
		double z = corner.getZ() + job.z();
		actor.cut(ShowcaseRunFilmPath.room(level, corner, new Vec3(x, ShowcaseRunFilmCast.floor(level, x, corner.getY() + job.y(), z), z)), job.yaw());
	}

	private void already(ServerLevel level, Step step) {
		switch (step.kind()) {
		case HOLD -> actor.setItemSlot(EquipmentSlot.MAINHAND, deeds.item(level, step.text()));
		case DIG -> deeds.set(level, step.cell(level, corner), "air");
		case PUT -> deeds.set(level, step.cell(level, corner), step.text());
		case LOAD -> deeds.load(level, BlockPos.containing(step.x(), step.y(), step.z()), step.text(), null);
		default -> {
		}
		}
	}

	private void clear() {
		since = 0;
		length = 0;
		done = 0;
		tries = 0;
		way = null;
		aim = null;
		tended = null;
		dropped = null;
		gathering = 0;
		stuck = 0;
	}

	private void next() {
		Kind was = job.steps()
			.get(index)
			.kind();
		last = aim == null ? last : aim;
		clear();
		index++;
		boolean same = index < job.steps()
			.size() && job.steps()
				.get(index)
				.kind() == was;
		crouched &= same;
		actor.sneak(crouched);
		pause = manner.pause(same);
	}

	private void skip(String why) {
		CreateEngines.LOGGER.error("Film: {} could not {} in {}: {}", actor.skin(), job.steps()
			.get(index), job.name(), why);
		next();
	}

	String report() {
		return job == null ? "nothing" : job.name() + (index < job.steps()
			.size() ? " " + (index + 1) + " (" + job.steps()
				.get(index)
				.kind()
				.name()
				.toLowerCase(Locale.ROOT) + ")" : " done") + " of " + job.steps()
					.size();
	}

	void tick(ServerLevel level) {
		if (job == null)
			return;
		if (pause > 0) {
			pause--;
			actor.walk(manner.shuffle(level, last), false);
			return;
		}
		if (index >= job.steps()
			.size()) {
			manner.idle(level, last);
			return;
		}
		Step step = job.steps()
			.get(index);
		since++;
		if (length == 0)
			length = manner.length(step.count());
		switch (step.kind()) {
		case SET -> index++;
		case HOLD -> {
			actor.setItemSlot(EquipmentSlot.MAINHAND, deeds.item(level, step.text()));
			next();
		}
		case GO -> go(level, step);
		case HOP -> {
			actor.hop();
			next();
			pause = 12;
		}
		case LOOK, SNEAK -> {
			actor.lookAt(step.point(corner));
			actor.sneak(step.kind() == Kind.SNEAK && since > 4);
			actor.walk(manner.shuffle(level, null), false);
			if (since > length)
				next();
		}
		case WAIT -> {
			manner.idle(level, last);
			if (since > length)
				next();
		}
		case WATCH -> {
			double[] train = ShowcaseRunFilmTrain.present() ? ShowcaseRunFilmTrainDriver.position() : null;
			actor.walk(Vec3.ZERO, false);
			if (train != null)
				actor.lookAt(new Vec3(train[0], train[1], train[2]));
			if (since > step.count())
				next();
		}
		case TEND -> tend(level, step);
		case OPEN, SHUT -> sheets(level, step.kind() == Kind.SHUT);
		case LOAD -> load(level, step);
		case DIG, PUT, USE, TOSS, FILL, TAKE -> block(level, step);
		}
	}

	/** Who sits at a wheel, headed that way. */
	void drive(float ahead) {
		manner.drive(ahead);
	}

	private void go(ServerLevel level, Step step) {
		Vec3 to = new Vec3(corner.getX() + step.x(), actor.getY(), corner.getZ() + step.z());
		if (way == null && !route(level, to, at -> Math.hypot(at.x - to.x, at.z - to.z) < 0.8))
			return;
		if (walk(level, null))
			next();
	}

	private void block(ServerLevel level, Step step) {
		BlockPos pos = way == null && aim == null ? step.cell(level, corner) : BlockPos.containing(aim);
		if (aim == null) {
			if (step.kind() == Kind.DIG && level.getBlockState(pos)
				.isAir() || step.kind() == Kind.PUT && !level.getBlockState(pos)
					.canBeReplaced()) {
				skip("it is " + level.getBlockState(pos));
				return;
			}
			// Nobody aims at the very middle of a thing
			aim = Vec3.atCenterOf(pos)
				.add(random.nextDouble() * 0.4 - 0.2, random.nextDouble() * 0.3 - 0.1, random.nextDouble() * 0.4 - 0.2);
		}
		if (step.kind() == Kind.PUT && done == 0)
			actor.setItemSlot(EquipmentSlot.MAINHAND, deeds.item(level, step.text()));
		if (done == 0 && !reach(level, aim, at -> sees(level, at, pos)))
			return;
		actor.lookAt(aim);
		if (step.kind() == Kind.PUT) {
			crouched |= deeds.sneaks(level, pos, step.side());
			actor.sneak(crouched);
		}
		// Nobody puts a block where they stand
		boolean close = step.kind() == Kind.PUT && done == 0 && actor.getBoundingBox()
			.inflate(0.18, 0, 0.18)
			.intersects(new AABB(pos));
		actor.walk(close ? new Vec3(actor.getX() - aim.x, 0, actor.getZ() - aim.z).normalize() : manner.shuffle(level, aim), false);
		if (close || done == 0 && !actor.on(CLICK))
			return;
		done++;
		switch (step.kind()) {
		case DIG -> {
			if (dropped != null) {
				if (dropped.isRemoved() || ++gathering > 50)
					next();
				else
					gather(level);
			} else if (deeds.dig(level, pos)) {
				dropped = deeds.dropped(level, pos);
				if (dropped == null)
					next();
			} else if (done > 200)
				skip("it does not break");
		}
		case PUT -> {
			if (done == 2 && !deeds.put(level, pos, step.side()))
				skip("it will not go there");
			else if (done > 4)
				next();
		}
		case USE -> {
			if (done % 11 == 1 && !deeds.use(level, pos))
				skip("it does nothing");
			else if (done >= 11 * step.count())
				next();
		}
		case TOSS -> {
			if (done == 1)
				deeds.toss(level, aim, step.text());
			else if (done > 7)
				next();
		}
		default -> {
			if (done == 1 && !deeds.lid(level, pos, true))
				skip("it is no barrel");
			else if (done == 22) {
				deeds.lid(level, pos, false);
				if (step.kind() == Kind.FILL)
					deeds.fill(level, pos, step.text(), step.count());
				else if (!deeds.take(level, pos, step.text(), step.count())) {
					skip("there is none in it");
					return;
				}
				next();
			}
		}
		}
	}

	/** Over to what has come loose, which is picked up in passing. */
	private void gather(ServerLevel level) {
		Vec3 to = dropped.position();
		Vec3 way = new Vec3(to.x - actor.getX(), 0, to.z - actor.getZ());
		actor.lookAt(to);
		if (way.length() > 0.8 && ShowcaseRunFilmPath.squeeze(level, corner, actor.position(), way.normalize()
			.scale(0.4)))
			actor.thread(way.normalize(), false);
		else
			actor.walk(Vec3.ZERO, false);
	}

	/** Lifts what is in hand over the boards on to the truck's bed. */
	private void load(ServerLevel level, Step step) {
		BlockPos cell = BlockPos.containing(step.x(), step.y(), step.z());
		if (aim == null) {
			aim = Vec3.atCenterOf(corner.offset(ShowcaseRunFilmTruck.TAIL)
				.offset(cell));
			actor.setItemSlot(EquipmentSlot.MAINHAND, deeds.item(level, step.text()
				.split("\\[", 2)[0]));
		}
		Vec3 to = aim;
		if (done == 0 && !reach(level, to, spot -> spot.add(0, EYES, 0)
			.distanceTo(to) < FAR - 0.6))
			return;
		actor.lookAt(aim);
		actor.walk(manner.shuffle(level, aim), false);
		if (done == 0 && !actor.on(CLICK))
			return;
		done++;
		if (done == 2) {
			if (!deeds.load(level, cell, step.text(), aim)) {
				skip("there is no truck");
				return;
			}
			actor.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
		} else if (done > 5)
			next();
	}

	private void tend(ServerLevel level, Step step) {
		if (tended == null) {
			EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse(step.text()));
			tended = level.getNearestEntity(level.getEntitiesOfClass(LivingEntity.class, actor.getBoundingBox()
				.inflate(20, 5, 20), found -> found.getType() == type), net.minecraft.world.entity.ai.targeting.TargetingConditions.forNonCombat()
					.range(24)
					.ignoreLineOfSight(), actor, actor.getX(), actor.getY(), actor.getZ());
			if (tended == null) {
				skip("there is none");
				return;
			}
		}
		Vec3 at = tended.getEyePosition();
		if (done == 0 && at.distanceTo(actor.getEyePosition()) > 2.6) {
			// It walks about: the way there is thought over as it is gone
			if (since % 25 == 0)
				way = null;
			if (way == null && !route(level, at, spot -> spot.distanceTo(tended.position()) < 2))
				return;
			walk(level, at);
			if (since > 400)
				skip("it cannot be caught");
			return;
		}
		actor.walk(manner.shuffle(level, at), false);
		actor.lookAt(at);
		if (done == 0 && !actor.on(2 * CLICK))
			return;
		if (done++ % 14 == 0)
			deeds.tend(level, tended);
		if (done > 14 * step.count())
			next();
	}

	/** Fits the sheets of the truck's bonnet one by one, its side first and then the lid, or takes them off again. */
	private void sheets(ServerLevel level, boolean on) {
		List<Sheet> all = ShowcaseRunFilmTruckDriver.sheets();
		if (tries >= all.size()) {
			next();
			return;
		}
		Sheet sheet = all.get(on ? tries : all.size() - 1 - tries);
		Vec3 at = Vec3.atCenterOf(corner.offset(ShowcaseRunFilmTruck.TAIL)
			.offset(sheet.at()));
		if (way != null || actor.getEyePosition()
			.distanceTo(at) > FAR) {
			if (way == null && !route(level, at, spot -> spot.add(0, EYES, 0)
				.distanceTo(at) < FAR - 0.2))
				return;
			if (walk(level, at))
				way = null;
			return;
		}
		actor.lookAt(at);
		actor.walk(manner.shuffle(level, at), false);
		if (!actor.on(CLICK) || done++ < length)
			return;
		actor.swing(InteractionHand.MAIN_HAND);
		ShowcaseRunFilmTruckDriver.sheet(level, sheet, on);
		done = 0;
		length = 2 + manner.pause(true);
		tries++;
	}

	private boolean sees(ServerLevel level, Vec3 feet, BlockPos pos) {
		Vec3 eyes = feet.add(0, EYES, 0);
		Vec3 middle = Vec3.atCenterOf(pos);
		if (eyes.distanceTo(middle) > REACH || new AABB(feet.x - 0.5, feet.y - 0.1, feet.z - 0.5, feet.x + 0.5, feet.y + 1.9, feet.z + 0.5)
			.intersects(new AABB(pos)) || pos.getY() < feet.y && Math.hypot(middle.x - feet.x, middle.z - feet.z) < 0.9)
			return false;
		BlockHitResult hit = level.clip(new ClipContext(eyes, middle, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, actor));
		return hit.getType() == HitResult.Type.MISS || hit.getBlockPos()
			.distManhattan(pos) <= 1;
	}

	/** Whether it stands where that can be done from; it is on its way there until then. */
	private boolean reach(ServerLevel level, Vec3 point, Predicate<Vec3> there) {
		if (way == null) {
			if (there.test(actor.position()) || tries > 2 && actor.getEyePosition()
				.distanceTo(point) < FAR)
				return true;
			if (++tries > 4) {
				skip("it cannot be reached");
				return false;
			}
			if (!route(level, point, there))
				return false;
		}
		// What is come by is done in passing, once it is near enough for comfort
		if (actor.onGround() && point.distanceTo(actor.getEyePosition()) < comfort && there.test(actor.position())) {
			manner.carryOn(actor.getDeltaMovement());
			way = null;
			return true;
		}
		if (walk(level, point))
			way = null;
		return false;
	}

	private boolean route(ServerLevel level, Vec3 to, Predicate<Vec3> there) {
		way = ShowcaseRunFilmPath.find(level, corner, actor.position(), to, there);
		leg = 0;
		stuck = 0;
		manner.setOut();
		comfort = 2.4 + 1.4 * random.nextDouble();
		if (way == null)
			skip("there is no way from " + actor.blockPosition()
				.subtract(corner)
				.toShortString());
		return way != null;
	}

	/** Whether the next corner of the way is behind it: cut where there is room to, and gone right up to where there is not. */
	private boolean passed(ServerLevel level, Vec3 at) {
		Vec3 to = way.get(leg);
		double far = Math.hypot(to.x - at.x, to.z - at.z);
		return far < 0.22 || leg < way.size() - 1 && far < 0.9 && Math.abs(to.y - at.y) < 0.1 && ShowcaseRunFilmPath.straight(level, corner, at, way.get(leg + 1));
	}

	/** Goes on along the way, its eyes ahead and at the end of it on the work; true when it is there. */
	private boolean walk(ServerLevel level, Vec3 work) {
		Vec3 at = actor.position();
		while (leg < way.size() && passed(level, at))
			leg++;
		if (leg >= way.size()) {
			actor.walk(Vec3.ZERO, false);
			return actor.getDeltaMovement()
				.horizontalDistance() < 0.05;
		}
		Vec3 to = way.get(leg);
		if (actor.onGround() && at.distanceTo(to) > NEXT && !ShowcaseRunFilmPath.straight(level, corner, at, to)) {
			// Only to the next place is a way not straight: somebody has built something there meanwhile
			way = null;
			return false;
		}
		Vec3 ahead = new Vec3(to.x - at.x, 0, to.z - at.z);
		double left = ahead.length();
		for (int i = leg + 1; i < way.size(); i++)
			left += way.get(i)
				.distanceTo(way.get(i - 1));
		Vec3 on = ahead.normalize();
		// Whether there is room to be careless: to go by the keys, to look about, and to run on past the next corner
		boolean open = ShowcaseRunFilmPath.open(level, corner, at, on.yRot(0.35f), 1.8) && ShowcaseRunFilmPath.open(level, corner, at, on.yRot(-0.35f), 1.8);
		boolean run = manner.runs(left) && (open || ahead.length() > 2.5);
		boolean halts = manner.halts(left);
		Vec3 past = halts ? null : manner.round(level, on);
		if (halts)
			actor.walk(Vec3.ZERO, false);
		else if (past != null)
			actor.thread(past, false);
		else if (open)
			actor.walk(on, run);
		else
			actor.thread(on, run);
		// The last of the way the eyes are on the work already
		actor.lookAt(work != null && left < 3 ? work : open ? manner.gaze(on) : manner.mind(on));
		boolean up = to.y > at.y + 0.6 && ahead.length() < 1.3;
		// Over open ground a player goes by leaps, and a leap goes where they look and cannot be steered
		boolean leap = run && left > LEAP && ahead.length() > 5 && actor.isSprinting() && actor.onGround() && actor.faces(on, 5)
			&& ShowcaseRunFilmPath.open(level, corner, at, Vec3.directionFromRotation(0, actor.getYRot()), 5) && level.noCollision(actor.getBoundingBox()
				.expandTowards(0, 1.3, 0)) && manner.leaps();
		if (actor.onGround() && (up || leap))
			actor.hop();
		stuck = !halts && at.distanceTo(before) < 0.03 ? stuck + 1 : 0;
		before = at;
		if (stuck > 12) {
			// Something came to stand in the way: thought over again
			CreateEngines.LOGGER.warn("Film: {} got stuck at {} in {}", actor.skin(), actor.blockPosition()
				.subtract(corner)
				.toShortString(), report());
			way = null;
			stuck = 0;
		}
		return false;
	}
}
