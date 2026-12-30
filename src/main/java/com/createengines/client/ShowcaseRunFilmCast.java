package com.createengines.client;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

import com.createengines.CreateEngines;
import com.simibubi.create.AllItems;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.animal.CatVariant;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Who is in the film: two people and a cat. The stage sends the people to their jobs ({@link ShowcaseRunFilmHand}) or into a driver's
 * seat, and the cat to its places, in the very tick the camera cuts to its next shot, and at no other time; from then on they go on foot.
 * Part of {@link ShowcaseRunFilm}.
 */
final class ShowcaseRunFilmCast {

	/** Where somebody is when not at work. All but the first three are the cat's. */
	enum Act {
		TRUCK, LOCOMOTIVE, AWAY, STAND, SIT, LIE
	}

	/** A place from the engine's corner. */
	record Mark(String who, double x, double y, double z, float yaw, Act act) {
	}

	private static final class Person {
		private final ShowcaseRunFilmActor actor;
		private final ShowcaseRunFilmHand hand;
		private Act aboard;
		private String within = "";

		private Person(ShowcaseRunFilmActor actor, BlockPos corner, float restless) {
			this.actor = actor;
			hand = new ShowcaseRunFilmHand(actor, corner, restless);
		}
	}

	private static final String CAT = "cat";
	/** Out of sight, for who is not in a picture. */
	private static final int ALOFT = 90;

	private static final Map<String, Person> PEOPLE = new LinkedHashMap<>();
	private static Cat cat;
	/** Whom the cat has its eyes on, or null while it looks about. */
	private static ServerPlayer watched;

	private ShowcaseRunFilmCast() {
	}

	/** {@code mark <who> <truck|locomotive|away>}, or {@code mark cat <x> <y> <z> <yaw> <act>}. */
	static Mark read(String[] word) {
		boolean placed = word.length > 3;
		if (placed != word[1].equals(CAT) && !word[2].equals("away"))
			throw new IllegalArgumentException("only the cat has marks to sit on; people have jobs: " + String.join(" ", word));
		Act act = Act.valueOf(word[placed ? 6 : 2].toUpperCase(Locale.ROOT));
		return placed ? new Mark(word[1], Double.parseDouble(word[2]), Double.parseDouble(word[3]), Double.parseDouble(word[4]), Float.parseFloat(
			word[5]), act) : new Mark(word[1], 0, ALOFT, 0, 0, act);
	}

	static void send(ServerLevel level, BlockPos corner, Mark mark) {
		if (mark.who()
			.equals(CAT)) {
			sendCat(level, corner, mark);
			return;
		}
		Person person = person(level, corner, mark.who());
		person.hand.begin(level, null, 0);
		person.actor.stopRiding();
		person.actor.setInvisible(mark.act() == Act.AWAY);
		person.actor.setNoGravity(true);
		person.actor.cut(aloft(corner), 0);
		person.aboard = mark.act();
		if (mark.act() == Act.TRUCK && ShowcaseRunFilmTruck.present())
			ShowcaseRunFilmTruckDriver.seat(level, person.actor);
		else if (mark.act() == Act.LOCOMOTIVE && ShowcaseRunFilmTrain.present())
			ShowcaseRunFilmTrainDriver.seat(level, person.actor);
		person.actor.shown();
	}

	/** Puts somebody to a job, so much of it done already. */
	static void work(ServerLevel level, BlockPos corner, String who, ShowcaseRunFilmJobs.Job job, int done) {
		Person person = person(level, corner, who);
		person.aboard = null;
		person.actor.stopRiding();
		person.actor.setInvisible(false);
		person.actor.setNoGravity(false);
		person.hand.begin(level, job, done);
		person.actor.shown();
	}

	private static Vec3 aloft(BlockPos corner) {
		return Vec3.atBottomCenterOf(corner.above(ALOFT));
	}

	private static Person person(ServerLevel level, BlockPos corner, String who) {
		return PEOPLE.computeIfAbsent(who, name -> {
			ShowcaseRunFilmActor actor = ShowcaseRunFilmActor.type.get()
				.create(level);
			actor.skin(name);
			// The builder takes their time, the fitter is always about to be off
			boolean builder = name.equals("builder");
			actor.haste(builder ? 0.85f : 1.1f);
			// The one who builds the engine reads it by goggles
			if (builder)
				actor.setItemSlot(EquipmentSlot.HEAD, AllItems.GOGGLES.asStack());
			actor.setInvulnerable(true);
			// It joins where the player is: what joins far from anybody is never shown to them
			actor.cut(aloft(corner), 0);
			level.addFreshEntity(actor);
			return new Person(actor, corner, builder ? 0.35f : 0.8f);
		});
	}

	private static void sendCat(ServerLevel level, BlockPos corner, Mark mark) {
		// Another cat of the same look: one that is moved would be seen to glide to its next place
		if (cat != null)
			cat.discard();
		cat = null;
		watched = null;
		if (mark.act() == Act.AWAY)
			return;
		cat = EntityType.CAT.create(level);
		cat.setTame(true, false);
		cat.setVariant(BuiltInRegistries.CAT_VARIANT.getHolderOrThrow(CatVariant.RED));
		cat.setInvulnerable(true);
		cat.setPersistenceRequired();
		// It stays where it is told to, and only looks about
		cat.goalSelector.removeAllGoals(goal -> true);
		cat.targetSelector.removeAllGoals(goal -> true);
		cat.goalSelector.addGoal(1, new LookAtPlayerGoal(cat, LivingEntity.class, 9, 0.02f));
		cat.goalSelector.addGoal(2, new RandomLookAroundGoal(cat));
		cat.setInSittingPose(mark.act() == Act.SIT);
		cat.setLying(mark.act() == Act.LIE);
		double x = corner.getX() + mark.x();
		double z = corner.getZ() + mark.z();
		Vec3 place = lair(level, new Vec3(x, floor(level, x, corner.getY() + mark.y(), z), z), mark.yaw());
		cat.moveTo(place.x, place.y, place.z, mark.yaw(), 0);
		cat.setYBodyRot(mark.yaw());
		cat.setYHeadRot(mark.yaw());
		level.addFreshEntity(cat);
	}

	/** The cat turns its head to whoever films it, and holds it there until it is next sent somewhere. */
	static void watch(ServerPlayer camera) {
		if (cat == null)
			return;
		cat.goalSelector.removeAllGoals(goal -> true);
		watched = camera;
	}

	/** The nearest dry place on the same floor where no part of the cat is in a wall: it is far longer than the game holds it to be. */
	private static Vec3 lair(ServerLevel level, Vec3 at, float yaw) {
		for (double far = 0; far < 1.2; far += 0.05)
			for (int turn = 0; turn < 16; turn++) {
				Vec3 there = at.add(far * Math.cos(turn * Math.PI / 8), 0, far * Math.sin(turn * Math.PI / 8));
				if (Math.abs(floor(level, there.x, at.y, there.z) - at.y) < 0.01 && fits(level, there, yaw))
					return there;
			}
		CreateEngines.LOGGER.error("Film: the cat is in a block or in water at {}", at);
		return at;
	}

	/** Whether there is room from the tip of its tail to its nose, and no water. */
	private static boolean fits(ServerLevel level, Vec3 at, float yaw) {
		Vec3 ahead = Vec3.directionFromRotation(0, yaw);
		for (double along = -0.8; along <= 0.5; along += 0.1) {
			Vec3 part = at.add(ahead.scale(along));
			AABB room = new AABB(part.x - 0.2, at.y + 0.02, part.z - 0.2, part.x + 0.2, at.y + 0.6, part.z + 0.2);
			if (!level.noCollision(room) || level.containsAnyLiquid(room))
				return false;
		}
		return true;
	}

	/** Says so when somebody is in a block. */
	private static void watch(ServerLevel level, BlockPos corner, Person person) {
		AABB body = person.actor.getBoundingBox()
			.deflate(0.04);
		String within = level.noCollision(body) ? "" : person.hand.report();
		if (!within.isEmpty() && !within.equals(person.within))
			CreateEngines.LOGGER.error("Film: {} is in a block: {}{}", person.actor.skin(), within, where(person.actor, corner));
		person.within = within;
	}

	static void tick(ServerLevel level, BlockPos corner) {
		if (cat != null && watched != null)
			cat.getLookControl()
				.setLookAt(watched.getX(), watched.getEyeY(), watched.getZ(), 12, 60);
		for (Person person : PEOPLE.values())
			if (person.aboard == null) {
				person.hand.tick(level);
				watch(level, corner, person);
			} else
				ride(person);
	}

	/** A driver faces the way the vehicle goes. */
	private static void ride(Person person) {
		Entity seat = person.actor.getVehicle();
		// The truck was built to go east, the train west
		if (seat != null)
			person.hand.drive(seat.getYRot() + (person.aboard == Act.TRUCK ? -90 : 90));
	}

	/** The top of what is under a foot at about this height, no more than a step up or a few down. */
	static double floor(ServerLevel level, double x, double y, double z) {
		for (int block = (int) Math.floor(y + 1); block >= y - 6; block--) {
			BlockPos pos = BlockPos.containing(x, block, z);
			VoxelShape shape = level.getBlockState(pos)
				.getCollisionShape(level, pos);
			double top = shape.isEmpty() ? Double.NEGATIVE_INFINITY : pos.getY() + shape.max(Direction.Axis.Y);
			if (top <= y + 1.05 && !shape.isEmpty())
				return top;
		}
		return y;
	}

	static void report(BlockPos corner) {
		StringBuilder text = new StringBuilder();
		PEOPLE.forEach((who, person) -> text.append(who)
			.append(' ')
			.append(person.aboard == null ? person.hand.report() : person.aboard.name()
				.toLowerCase(Locale.ROOT))
			.append(where(person.actor, corner)));
		if (cat != null)
			text.append("cat")
				.append(where(cat, corner));
		CreateEngines.LOGGER.info("Film cast: {}", text);
	}

	private static String where(LivingEntity who, BlockPos corner) {
		return String.format(Locale.ROOT, " at %.1f %.1f %.1f%s; ", who.getX() - corner.getX(), who.getY() - corner.getY(), who.getZ() - corner.getZ(),
			who.isRemoved() ? " (GONE)" : who.isPassenger() ? " (aboard)" : "");
	}
}
