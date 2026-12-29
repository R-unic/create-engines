package com.createengines.client;

import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;

import com.createengines.CreateEngines;
import com.createengines.client.ShowcaseRunFilmJobs.Job;
import com.createengines.client.ShowcaseRunFilmJobs.Kind;
import com.createengines.client.ShowcaseRunFilmJobs.Step;
import com.createengines.client.ShowcaseRunFilmReach.Place;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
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
	/** How far a thing is thrown from, and from where it still is when there is no standing nearer. */
	private static final double THROW = 4;
	private static final double FAR = 5.3;
	/** From here on it jumps as it runs. */
	private static final double LEAP = 6;
	/** Farther apart than this are only corners with a clear way between them. */
	private static final double NEXT = 1.8;
	/** How far from the place they went to somebody may come to stand. */
	private static final double OFF = 0.25;
	/** How many degrees off a click still falls on a block at arm's length. */
	private static final float CLICK = 9;

	private final ShowcaseRunFilmActor actor;
	private final BlockPos corner;
	private final RandomSource random = RandomSource.create();
	private final ShowcaseRunFilmDeeds deeds;
	private final ShowcaseRunFilmManner manner;
	private final ShowcaseRunFilmPillar pillar;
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
	/** The block it is at work on, where that lies, and the click that is about to be made. */
	private BlockPos cell;
	private Place place = ShowcaseRunFilmReach.WORLD;
	private BlockHitResult click;
	private LivingEntity tended;
	/** What the last block left when it broke, and for how long it has been gone after. */
	private ItemEntity dropped;
	private int gathering;

	ShowcaseRunFilmHand(ShowcaseRunFilmActor actor, BlockPos corner, float restless) {
		this.actor = actor;
		this.corner = corner;
		deeds = new ShowcaseRunFilmDeeds(actor);
		manner = new ShowcaseRunFilmManner(actor, corner, random, restless);
		pillar = new ShowcaseRunFilmPillar(actor, deeds);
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
			case LOAD -> {
				BlockPos at = aboard(step);
				if (at != null)
					ShowcaseRunFilmPanels.remove(level, at);
			}
			case TAKE -> deeds.fill(level, step.cell(level, corner), step.text(), step.count());
			default -> {
			}
			}
		Vec3 perch = null;
		for (; index < skip; index++) {
			Step step = job.steps()
				.get(index);
			already(level, step);
			if (step.kind() == Kind.CLIMB)
				perch = Vec3.atBottomCenterOf(step.cell(level, corner)
					.above(step.count()));
			else if (step.kind() == Kind.DESCEND)
				perch = null;
		}
		if (perch != null) {
			actor.cut(perch, job.yaw());
			return;
		}
		double x = corner.getX() + job.x();
		double z = corner.getZ() + job.z();
		actor.cut(ShowcaseRunFilmPath.room(level, corner, new Vec3(x, ShowcaseRunFilmCast.floor(level, x, corner.getY() + job.y(), z), z)), job.yaw());
	}

	private void already(ServerLevel level, Step step) {
		switch (step.kind()) {
		case HOLD -> actor.setItemSlot(EquipmentSlot.MAINHAND, deeds.item(level, step.text()));
		case DIG -> deeds.set(level, step.cell(level, corner), "air");
		case PUT -> deeds.set(level, step.cell(level, corner), step.text());
		case CLIMB, DESCEND -> {
			for (int up = 0; up < step.count(); up++)
				deeds.set(level, step.cell(level, corner)
					.above(up), step.kind() == Kind.CLIMB ? step.text() : "air");
		}
		case LOAD, PRESS -> {
			BlockPos at = aboard(step);
			if (at != null && step.kind() == Kind.LOAD)
				deeds.loaded(level, at, step.text());
			else if (at != null)
				deeds.pressed(level, at, step.text());
		}
		default -> {
		}
		}
	}

	/** The block on the truck that is meant, or null when there is no truck. */
	private static BlockPos aboard(Step step) {
		return ShowcaseRunFilmTruck.present() ? ShowcaseRunFilmTruckDriver.cell(BlockPos.containing(step.x(), step.y(), step.z())) : null;
	}

	private void clear() {
		since = 0;
		length = 0;
		done = 0;
		tries = 0;
		way = null;
		aim = null;
		cell = null;
		click = null;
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
		// The log's time against the shot's says whether a job is over before the camera leaves
		if (index == job.steps()
			.size())
			CreateEngines.LOGGER.info("Film: {} has done {}", actor.skin(), job.name());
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
		case CLIMB, DESCEND -> climb(level, step);
		case DIG, PUT, USE, TOSS, FILL, TAKE, LOAD, PRESS -> block(level, step);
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

	/** Gets up on blocks put underfoot, or down off them again. */
	private void climb(ServerLevel level, Step step) {
		BlockPos foot = step.cell(level, corner);
		if (since > 400) {
			skip("it takes too long");
			return;
		}
		if (done == 0) {
			Vec3 on = Vec3.atBottomCenterOf(foot);
			if (step.kind() == Kind.CLIMB && Math.hypot(actor.getX() - on.x, actor.getZ() - on.z) > 0.3) {
				if (way == null && !route(level, on, at -> Math.hypot(at.x - on.x, at.z - on.z) < 0.1))
					return;
				if (walk(level, null))
					way = null;
				return;
			}
			done = 1;
			way = null;
		}
		boolean there = step.kind() == Kind.CLIMB ? pillar.up(level, foot, deeds.item(level, step.text()), step.count()) : pillar.down(level, foot, step.count());
		if (there)
			next();
	}

	/** The click that does it from where the eyes are, or null when a player there could not. */
	private BlockHitResult click(ServerLevel level, Step step, Vec3 eyes) {
		Vec3 from = place.in(eyes);
		return step.puts() ? ShowcaseRunFilmReach.against(level, from, cell, step.against(), step.panel()) : ShowcaseRunFilmReach.on(level, from, cell);
	}

	/** Whether it could be done from about there, for nobody stops right where they meant to. */
	private boolean surely(ServerLevel level, Step step, Vec3 feet) {
		return can(level, step, feet, true) && (step.kind() == Kind.TOSS || can(level, step, feet.add(OFF, 0, 0), false) && can(level, step, feet.add(-OFF, 0, 0), false)
			&& can(level, step, feet.add(0, 0, OFF), false) && can(level, step, feet.add(0, 0, -OFF), false));
	}

	/** Whether it could be done by somebody who stood there; {@code spare} asks for more room. */
	private boolean can(ServerLevel level, Step step, Vec3 feet, boolean spare) {
		if (step.kind() == Kind.TOSS)
			return sees(level, feet, cell);
		return !(place == ShowcaseRunFilmReach.WORLD && under(feet, cell, spare ? 0.5 : 0.31, spare ? 1.15 : 0.9)) && click(level, step, feet.add(0, EYES, 0)) != null;
	}

	private void block(ServerLevel level, Step step) {
		if (cell == null) {
			boolean aboard = step.kind() == Kind.LOAD || step.kind() == Kind.PRESS;
			cell = aboard ? aboard(step) : step.cell(level, corner);
			if (cell == null) {
				skip("there is no truck");
				return;
			}
			if (step.kind() == Kind.DIG && level.getBlockState(cell)
				.isAir() || step.puts() && !level.getBlockState(cell)
					.canBeReplaced()) {
				skip("it is " + level.getBlockState(cell));
				return;
			}
			place = aboard ? ShowcaseRunFilmTruckDriver.PLACE : ShowcaseRunFilmReach.WORLD;
			// Nobody throws at the very middle of a thing
			aim = place.out(Vec3.atCenterOf(cell))
				.add(random.nextDouble() * 0.4 - 0.2, random.nextDouble() * 0.3 - 0.1, random.nextDouble() * 0.4 - 0.2);
			if (step.puts() || step.kind() == Kind.PRESS)
				actor.setItemSlot(EquipmentSlot.MAINHAND, deeds.item(level, step.item()));
		}
		if (done == 0) {
			if (!reach(level, aim, at -> can(level, step, at, false), at -> surely(level, step, at), step.kind() == Kind.TOSS))
				return;
			if (step.kind() != Kind.TOSS) {
				click = click(level, step, actor.getEyePosition());
				if (click == null)
					return;
				aim = place.out(click.getLocation());
			}
		}
		actor.lookAt(aim);
		if (step.puts()) {
			crouched |= deeds.sneaks(level, click, step.panel());
			actor.sneak(crouched);
		}
		// Nobody puts a block where they stand
		boolean close = step.kind() == Kind.PUT && done == 0 && actor.getBoundingBox()
			.inflate(0.18, 0, 0.18)
			.intersects(new AABB(cell));
		actor.walk(close ? new Vec3(actor.getX() - cell.getX() - 0.5, 0, actor.getZ() - cell.getZ() - 0.5).normalize() : manner.shuffle(level, aim), false);
		if (close || done == 0 && !actor.on(CLICK))
			return;
		done++;
		work(level, step);
	}

	/** What is done to the block once the eyes are on it, tick by tick. */
	private void work(ServerLevel level, Step step) {
		BlockPos pos = cell;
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
		case PUT, LOAD -> {
			if (done == 2) {
				click = click(level, step, actor.getEyePosition());
				if (click == null)
					// A step aside too many: they look again
					done = 0;
				else if (!deeds.put(level, pos, click, crouched))
					skip("it will not go there");
			} else if (done > 4) {
				if (step.kind() == Kind.LOAD && !step.panel())
					actor.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
				next();
			}
		}
		case USE, PRESS -> {
			boolean again = done % 11 == 1;
			BlockHitResult now = again ? click(level, step, actor.getEyePosition()) : null;
			click = now == null ? click : now;
			if (again && !deeds.use(level, click))
				skip("it does nothing");
			else if (done >= (step.kind() == Kind.PRESS ? 5 : 11 * step.count()))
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

	/** Whether somebody who stands there has the block in their body or under their feet. */
	private static boolean under(Vec3 feet, BlockPos pos, double wide, double beside) {
		return new AABB(feet.x - wide, feet.y - 0.1, feet.z - wide, feet.x + wide, feet.y + 1.9, feet.z + wide).intersects(new AABB(pos))
			|| pos.getY() < feet.y && Math.hypot(pos.getX() + 0.5 - feet.x, pos.getZ() + 0.5 - feet.z) < beside;
	}

	/** Whether a thing thrown from there comes down in that place. */
	private boolean sees(ServerLevel level, Vec3 feet, BlockPos pos) {
		Vec3 eyes = feet.add(0, EYES, 0);
		Vec3 middle = Vec3.atCenterOf(pos);
		if (eyes.distanceTo(middle) > THROW || under(feet, pos, 0.5, 0.9))
			return false;
		BlockHitResult hit = level.clip(new ClipContext(eyes, middle, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, actor));
		return hit.getType() == HitResult.Type.MISS || hit.getBlockPos()
			.distManhattan(pos) <= 1;
	}

	/** Whether it stands {@code there}; until then it is on its way to a place that is {@code good}. {@code near} will do when that comes to nothing. */
	private boolean reach(ServerLevel level, Vec3 point, Predicate<Vec3> there, Predicate<Vec3> good, boolean near) {
		if (way == null) {
			if (there.test(actor.position()) || near && tries > 2 && actor.getEyePosition()
				.distanceTo(point) < FAR)
				return true;
			if (++tries > 6) {
				skip("it cannot be reached");
				return false;
			}
			// Where there is no such place, one that is only just good
			boolean sure = tries < 5 && ShowcaseRunFilmPath.find(level, corner, actor.position(), point, good) != null;
			if (!route(level, point, sure ? good : there))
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
