package com.createengines.client;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Supplier;

import com.createengines.CreateEngines;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ClientboundRotateHeadPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundSetPassengersPacket;
import net.minecraft.network.protocol.game.ClientboundTeleportEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModLoadingContext;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * A person in the film. It is moved as a player is: keys are held down ({@link #walk}, {@link #hop}, {@link #sneak}) and the game's own
 * physics do the rest, and it looks about as {@link ShowcaseRunFilmMouse} does, its body following its head. What it does with that
 * is {@link ShowcaseRunFilmHand}'s. The entity type is only registered in the film's run. Part of {@link ShowcaseRunFilm}.
 */
final class ShowcaseRunFilmActor extends LivingEntity {

	private static final EntityDataAccessor<String> SKIN = SynchedEntityData.defineId(ShowcaseRunFilmActor.class,
		EntityDataSerializers.STRING);
	/** A key counts as held when the way to go lies this near to it. */
	private static final float KEY = 0.38f;
	/** Nobody goes this far in a tick on foot. */
	private static final double CUT = 2;

	static Supplier<EntityType<ShowcaseRunFilmActor>> type;

	private final Map<EquipmentSlot, ItemStack> worn = new EnumMap<>(EquipmentSlot.class);
	private Vec3 way = Vec3.ZERO;
	private boolean running;
	private boolean narrow;
	private boolean sneaking;
	private boolean hop;
	private ShowcaseRunFilmMouse mouse;

	ShowcaseRunFilmActor(EntityType<ShowcaseRunFilmActor> type, Level level) {
		super(type, level);
	}

	/** Called while the mod is being constructed, which is when a registry can still be added to. */
	static void register() {
		IEventBus bus = ModLoadingContext.get()
			.getActiveContainer()
			.getEventBus();
		DeferredRegister<EntityType<?>> types = DeferredRegister.create(Registries.ENTITY_TYPE, CreateEngines.MOD_ID);
		type = types.register("film_actor", () -> EntityType.Builder.<ShowcaseRunFilmActor>of(ShowcaseRunFilmActor::new, MobCategory.MISC)
			.sized(0.6f, 1.8f)
			.eyeHeight(1.62f)
			// Where a player is held to what it rides: without it one sits over the seat, on air
			.vehicleAttachment(Player.DEFAULT_VEHICLE_ATTACHMENT)
			.noSave()
			.clientTrackingRange(16)
			.updateInterval(1)
			.build("film_actor"));
		types.register(bus);
		bus.addListener((EntityAttributeCreationEvent event) -> event.put(type.get(), LivingEntity.createLivingAttributes()
			.add(Attributes.MOVEMENT_SPEED, 0.1)
			.build()));
		bus.addListener((EntityRenderersEvent.RegisterRenderers event) -> event.registerEntityRenderer(type.get(),
			ShowcaseRunFilmActorLook::new));
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(SKIN, "builder");
	}

	String skin() {
		return entityData.get(SKIN);
	}

	void skin(String name) {
		entityData.set(SKIN, name);
	}

	/** Holds the keys that lead that way over the ground; no way at all lets go of them. */
	void walk(Vec3 way, boolean running) {
		this.way = way;
		this.running = running;
		narrow = false;
	}

	/** The same past something they must not run into: exactly that way, and not as near to it as the keys go. */
	void thread(Vec3 way, boolean running) {
		walk(way, running);
		narrow = true;
	}

	/** Whether it faces about that way over the ground, which is where a leap at a run takes it. */
	boolean faces(Vec3 way, float degrees) {
		return Math.abs(Mth.wrapDegrees(Math.toDegrees(Math.atan2(-way.x, way.z)) - getYRot())) < degrees;
	}

	void hop() {
		hop = true;
	}

	void sneak(boolean sneaking) {
		this.sneaking = sneaking;
	}

	/** How quick this one's hand is on the mouse. */
	void haste(float haste) {
		mouse = new ShowcaseRunFilmMouse(random, haste);
	}

	/** Turns the eyes to a point, and keeps them about there. */
	void lookAt(Vec3 point) {
		mouse.lookAt(point);
	}

	/** Whether the eyes are that near to what they were turned to, in degrees. */
	boolean on(float degrees) {
		return mouse.on(getEyePosition(), degrees);
	}

	/** Puts it somewhere else, standing still. Only as the camera cuts: {@link #shown} has everybody see it at once. */
	void cut(Vec3 to, float yaw) {
		moveTo(to.x, to.y, to.z, yaw, 10);
		setYBodyRot(yaw);
		setYHeadRot(yaw);
		setDeltaMovement(Vec3.ZERO);
		way = Vec3.ZERO;
		mouse.cut(yaw, 10);
		sneaking = false;
	}

	/** Tells the players now, and not at the end of the tick, so that it is in its place in the first picture after a cut. */
	void shown() {
		if (!(level() instanceof ServerLevel level))
			return;
		ServerChunkCache players = level.getChunkSource();
		players.broadcast(this, new ClientboundTeleportEntityPacket(this));
		players.broadcast(this, new ClientboundRotateHeadPacket(this, (byte) Mth.floor(getYHeadRot() * 256 / 360)));
		var changed = getEntityData().packDirty();
		if (changed != null)
			players.broadcast(this, new ClientboundSetEntityDataPacket(getId(), changed));
		if (getVehicle() != null)
			players.broadcast(getVehicle(), new ClientboundSetPassengersPacket(getVehicle()));
	}

	/** A cut is a cut: it does not glide over there as something that walked would. */
	@Override
	public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps) {
		// From where it was last said to be: after a hitch of the game many steps come at once, and it is drawn where the first began
		Vec3 last = lerpSteps > 0 ? new Vec3(lerpX, lerpY, lerpZ) : position();
		if (last.distanceToSqr(x, y, z) < CUT * CUT) {
			super.lerpTo(x, y, z, yaw, pitch, steps);
			return;
		}
		// Who rides is where the seat is, whatever this says
		if (!ShowcaseRunFilm.cutting() && !isPassenger())
			CreateEngines.LOGGER.error("Film: {} was seen to teleport", skin());
		lerpSteps = 0;
		lerpHeadSteps = 0;
		moveTo(x, y, z, yaw, pitch);
		yBodyRot = yBodyRotO = yHeadRot = yHeadRotO = yaw;
	}

	@Override
	protected void serverAiStep() {
		mouse.move(getEyePosition());
		setYRot(mouse.yaw());
		setXRot(mouse.pitch());
		setYHeadRot(getYRot());
		setPose(sneaking ? Pose.CROUCHING : Pose.STANDING);
		setShiftKeyDown(sneaking);
		boolean going = way.horizontalDistanceSqr() > 1.0e-4;
		double turn = going ? Math.atan2(-way.x, way.z) - Math.toRadians(getYRot()) : 0;
		zza = !going ? 0 : narrow ? (float) Math.cos(turn) : key(Math.cos(turn));
		xxa = !going ? 0 : narrow ? (float) -Math.sin(turn) : -key(Math.sin(turn));
		if (isSprinting() != (running && zza > 0 && !sneaking))
			setSprinting(!isSprinting());
		setSpeed((float) getAttributeValue(Attributes.MOVEMENT_SPEED));
		if (sneaking) {
			zza *= 0.3f;
			xxa *= 0.3f;
		}
		jumping = hop;
		hop = false;
	}

	private static float key(double share) {
		return share > KEY ? 1 : share < -KEY ? -1 : 0;
	}

	@Override
	public void aiStep() {
		updateSwingTime();
		super.aiStep();
		if (!level().isClientSide)
			pickUp();
	}

	/** What lies at its feet flies to it, as to a player. */
	private void pickUp() {
		for (ItemEntity item : level().getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(1, 0.5, 1)))
			if (!item.hasPickUpDelay()) {
				take(item, item.getItem()
					.getCount());
				item.discard();
			}
	}

	@Override
	public Iterable<ItemStack> getArmorSlots() {
		return worn.entrySet()
			.stream()
			.filter(entry -> entry.getKey()
				.isArmor())
			.map(Map.Entry::getValue)
			.toList();
	}

	@Override
	public ItemStack getItemBySlot(EquipmentSlot slot) {
		return worn.getOrDefault(slot, ItemStack.EMPTY);
	}

	@Override
	public void setItemSlot(EquipmentSlot slot, ItemStack stack) {
		worn.put(slot, stack);
	}

	@Override
	public HumanoidArm getMainArm() {
		return HumanoidArm.RIGHT;
	}
}
