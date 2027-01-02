package com.createengines.content.pack;

import java.util.List;

import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import com.createengines.content.radiator.AirAbout;
import com.createengines.advancement.Achievements;
import com.createengines.advancement.Milestone;
import com.createengines.content.SavedNumbers;
import com.createengines.engine.Diagnosis;
import com.createengines.engine.EngineController;
import com.createengines.engine.EngineOutput;
import com.createengines.engine.EngineState;
import com.createengines.engine.EngineSummary;
import com.createengines.engine.SnowMelt;
import com.createengines.registry.CEDataMaps;
import com.createengines.registry.CEComponents;
import com.createengines.registry.CEPackBlocks;
import com.mojang.logging.LogUtils;
import com.simibubi.create.content.kinetics.base.GeneratingKineticBlockEntity;
import com.simibubi.create.foundation.block.ProperWaterloggedBlock;

import net.createmod.catnip.levelWrappers.SchematicLevel;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * A packed engine standing in the world (benchtop designer, docs/ROADMAP-3.0.md): it holds a {@link PackedDesign} and its
 * {@link PackSize}, runs them as a {@link PackedEngine} on the server, and offers the engine's speed and stress capacity to the
 * kinetic network on its output face, as a crankshaft does. What it saves is the design as it has run, so a pack that is
 * unloaded or reloaded carries on with its fuel and wear.
 * <p>
 * A pack never runs underwater, whatever its pipes join: submerged, it offers nothing and its engine is not ticked.
 */
public class PackedEngineBlockEntity extends GeneratingKineticBlockEntity implements EngineOutput {

	private static final Logger LOGGER = LogUtils.getLogger();
	/** Ticks between marks on the chunk while the engine turns, as an engine in the world has. */
	private static final int KEEP_EVERY = 10;

	private @Nullable PackedDesign design;
	private PackSize size = PackSize.THIRD;
	/** The cells the pack stands in; null with no design. */
	private @Nullable PackCasing casing;
	/** The running engine, built from {@link #design} on the first server tick; never saved, the design is. */
	private @Nullable PackedEngine engine;
	/** The design holds no working engine (or could not be read): it is kept as it is, and does nothing. */
	private boolean refused;
	/** It has been said in the log that this pack's data is over the cap. */
	private boolean overfull;

	private float publishedSpeed;
	private float publishedCapacity;
	/** What the engine's own alternators and fans take, stress for each RPM of the shaft. */
	private float publishedLoad;
	/** What the engine inside reports: kept on the server as it changes and sent to the client, for the goggles. */
	private @Nullable EngineSummary summary;

	/** The design as it is seen, made when first wanted; on the client, from what the server sent. */
	private @Nullable PackView view;
	/** The next update sent has to carry the design as seen: the others, which only carry figures, leave it out. */
	private boolean lookChanged;

	/** How fast the crank inside turns, signed: what the client draws the moving parts by. */
	private float turning;
	/** Its turbos, blowers and nitrous, as last sent. */
	private PackBoost boost = PackBoost.NONE;
	private @Nullable PackTurbos turbos;
	private @Nullable PackGovernors governors;
	/** How often the engine inside had been built again round a failed part when the look was last taken. */
	private int rebuilds;
	/** What wants servicing, and which part a player is reading. */
	private final PackUpkeep upkeep = new PackUpkeep(this);

	/** The starters against the casing, the only thing that turns a stopped engine over. */
	private final PackStarters starters = new PackStarters(this);
	/** The controllers against the casing, the only way redstone reaches the design. */
	private final PackControls controls = new PackControls(this);
	/** The flanges and runs that join what stands against the casing to the engine inside. */
	private final PackFittings fittings = new PackFittings(this);
	private final PackCellOutlines outlines = new PackCellOutlines();

	/** One handler for each face and one for none, made once: see {@link PackedFluidPort}. */
	private final PackedFluidPort[] ports = new PackedFluidPort[7];

	public PackedEngineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
		for (int i = 0; i < ports.length; i++)
			ports[i] = new PackedFluidPort(this, i == 6 ? null : Direction.values()[i], () -> this);
	}

	private void stopEngine() {
		starters.release();
		controls.release();
		if (engine != null)
			engine.close();
		engine = null;
		fittings.stopped();
		upkeep.stale();
	}

	/** The design has been serviced where it stands: it is taken over as it is and carries on from there. */
	void serviced(PackedDesign after) {
		design = after;
		stopEngine();
		refused = false;
		newLook();
		setChanged();
		sendData();
	}

	/** What wants servicing in the engine inside, failures first; on the client, what the server sent. */
	public List<PackNeed> needs() {
		return upkeep.needs();
	}

	/** Client only: the design's block the player is looking at, or null for none, which its goggles then read. */
	public void lookAt(@Nullable BlockPos cell) {
		upkeep.lookAt(cell);
	}

	/** Puts a design in this block, at a size, replacing what it held; it stands still until a starter against it cranks it. */
	public void pack(PackedDesign design, PackSize size) {
		clearCasing();
		design = design.atRest();
		this.design = design;
		this.size = size;
		this.casing = level == null ? null : PackedEngine.casing(level, design, size);
		stopEngine();
		this.refused = false;
		newLook();
		layCasing();
		setChanged();
		sendData();
	}

	private void newLook() {
		view = null;
		lookChanged = true;
	}

	/** The design as a player sees it, or null when the pack holds none (or, on the client, before it has been sent one). */
	public @Nullable PackView view() {
		if (view == null && level != null && !level.isClientSide && design != null) {
			PackedDesign seen = engine != null ? engine.seen() : null;
			if (seen == null) {
				SchematicLevel built = design.build(level, PackedEngine.CORNER);
				seen = PackedDesign.seen(built, design.entries()
					.stream()
					.map(entry -> PackedEngine.CORNER.offset(entry.offset()))
					.toList());
			}
			view = new PackView(seen, level);
		}
		return view;
	}

	/** The outline of the casing's cell at {@code cell} of the world; the whole block for a pack with no design. */
	public VoxelShape outline(BlockPos cell) {
		PackView look = view();
		// Read once: a client's mesh threads ask too, while a new look may be coming in
		PackCasing stands = casing;
		if (look == null || stands == null)
			return Shapes.block();
		BlockPos inside = cell.subtract(stands.corner(worldPosition));
		VoxelShape shape = look.outline(size, stands, inside);
		// The pack's own cell can always be aimed at, wrenched and broken
		if (shape.isEmpty() && cell.equals(worldPosition))
			return Shapes.block();
		return outlines.join(inside, shape, fittings.outline(inside));
	}

	/** The flanges and runs that join what stands against the casing to the engine inside. */
	public PackFittings fittings() {
		return fittings;
	}

	/** The cells the pack stands in, or null when it holds no design. */
	public @Nullable PackCasing casing() {
		return casing;
	}

	/**
	 * Fills the casing's other cells with its parts, wherever a cell is free, and turns the pack's shaft face to the design's
	 * own. A player's pack is only put down where every cell is free ({@link PackedEngineItem}).
	 */
	public void layCasing() {
		if (level == null || level.isClientSide || casing == null)
			return;
		BlockState state = getBlockState();
		Direction facing = state.getValue(PackedEngineBlock.FACING);
		Direction shaftFace = casing.face();
		// With no shaft out of the design the pack is the casing's lowest corner: a face into its own casing would turn nothing
		if (shaftFace == null)
			shaftFace = casing.positions(worldPosition)
				.contains(worldPosition.relative(facing)) ? facing.getOpposite() : facing;
		if (facing != shaftFace)
			level.setBlock(worldPosition, state.setValue(PackedEngineBlock.FACING, shaftFace), Block.UPDATE_ALL);
		for (BlockPos pos : casing.positions(worldPosition)) {
			BlockState there = level.getBlockState(pos);
			if (pos.equals(worldPosition) || !there.canBeReplaced() || level.isOutsideBuildHeight(pos))
				continue;
			level.setBlock(pos, CEPackBlocks.PACKED_PART.getDefaultState()
				.setValue(ProperWaterloggedBlock.WATERLOGGED, level.getFluidState(pos)
					.getType() == Fluids.WATER), Block.UPDATE_ALL);
			if (level.getBlockEntity(pos) instanceof PackedPartBlockEntity part)
				part.partOf(worldPosition);
		}
	}

	/** Takes the casing's parts away, without drops: the pack is going, or takes another design. */
	public void clearCasing() {
		if (level == null || level.isClientSide || casing == null)
			return;
		for (BlockPos pos : casing.positions(worldPosition))
			if (isPart(pos)) {
				// Forgotten first, so that taking it away is not taken for a player breaking the pack
				((PackedPartBlockEntity) level.getBlockEntity(pos)).forget();
				level.setBlock(pos, level.getFluidState(pos)
					.createLegacyBlock(), Block.UPDATE_ALL);
			}
	}

	/** Whether the block at {@code pos} is one of this pack's casing parts. */
	public boolean isPart(BlockPos pos) {
		return level != null && !pos.equals(worldPosition) && level.getBlockEntity(pos) instanceof PackedPartBlockEntity part
			&& worldPosition.equals(part.pack());
	}

	/** Whether water has reached any cell of the casing. */
	private boolean submerged() {
		if (casing == null || casing.volume() == 1)
			return level.getFluidState(worldPosition)
				.is(FluidTags.WATER);
		if (casing.volume() > PackSize.MAX_CELLS)
			return false;
		// Asked every tick, so it makes no list of the cells
		BlockPos corner = casing.corner(worldPosition);
		BlockPos cells = casing.cells();
		for (int x = 0; x < cells.getX(); x++)
			for (int y = 0; y < cells.getY(); y++)
				for (int z = 0; z < cells.getZ(); z++)
					if (level.getFluidState(beside.setWithOffset(corner, x, y, z))
						.is(FluidTags.WATER))
						return true;
		return false;
	}

	public @Nullable PackedDesign design() {
		return design;
	}

	public PackSize size() {
		return size;
	}

	/** The engine running inside, or null before its first tick, when it holds none, or on the client. */
	public @Nullable PackedEngine engine() {
		return engine;
	}

	/** The fluid handler of one face (null is the unsided one), for the capability: see {@link PackedFluidPort}. */
	public IFluidHandler fluidCapability(@Nullable Direction side) {
		return ports[side == null ? 6 : side.ordinal()];
	}

	/** Whether the design it holds has no engine that can run, so it sits idle. */
	public boolean refused() {
		return refused;
	}

	/** Client only: what the pack is heard through. */
	private @Nullable PackVoiceCrank voice;
	/** Client only: the pack's smoke and flame. */
	private @Nullable PackEffects effects;
	/** Client only: its turbos, superchargers and nitrous, heard. */
	private @Nullable PackBlowers blowers;

	/** One client tick: what is heard and seen of a pack, by what the server last sent. */
	private void show() {
		voice = PackVoiceCrank.speak(this, voice);
		effects = PackEffects.show(this, voice, effects);
		if (blowers == null)
			blowers = new PackBlowers(this);
		blowers.tick(boost);
		if (view != null) {
			turbos = PackTurbos.of(turbos, view.level());
			turbos.turn(boost.spool());
			PackTanks.ease(view.level());
			PackGovernors.animate(view.level(), turning != 0);
			PackGauges.animate(view.level(), summary);
		}
	}

	/** Under water the engine is not ticked, so what it said last is not so: the client is told of one that stands still. */
	private void drown() {
		offer(0, 0, 0);
		starters.release();
		if (engine != null)
			engine.halt();
		if (turning == 0 && boost.equals(PackBoost.NONE) && (summary == null || !summary.state()
			.turning()))
			return;
		turning = 0;
		boost = PackBoost.NONE;
		if (summary != null)
			summary = summary.heldBy(Diagnosis.Cause.WATER);
		// Saved as standing, or one unloaded under water would come back still spinning
		keep();
		sendData();
	}

	@Override
	public void tick() {
		super.tick();
		fittings.tick();
		if (level != null && level.isClientSide)
			show();
		if (level == null || level.isClientSide || design == null || refused)
			return;
		if (submerged()) {
			drown();
			return;
		}
		if (engine != null && engine.stale()) {
			// The wear mode or what its size costs was changed: start again from what it has run, as a rebuilt engine in the world
			// would carry on
			design = asRun(engine);
			stopEngine();
		}
		if (engine == null) {
			engine = PackedEngine.start(level, worldPosition, design, size, starters);
			if (engine == null) {
				// Nothing is offered and nothing reported by an engine that will not start, only what it wants
				refused = true;
				offer(0, 0, 0);
				turning = 0;
				summary = null;
				upkeep.idle(level);
				sendData();
				return;
			}
			if (casing != null)
				engine.open(level, casing.origin(worldPosition, size));
			fittings.started(engine);
			rebuilds = 0;
			// The engine's blocks now know which crank they belong to, which drawing them needs
			newLook();
			sendData();
		}
		starters.look();
		controls.feed(engine);
		if (casing != null && engine.cooled() && level.getGameTime() % AIR_EVERY == 0)
			engine.air(this::blowing, carried.speed(level, worldPosition, AIR_EVERY));
		// An overstressed line has stopped everything on it, so nothing draws on the engine
		// The network's stress counts the pack's own parts, which the engine adds itself
		float others = stress - publishedLoad * Math.abs(getTheoreticalSpeed());
		engine.mountedStress(isOverStressed() ? 0 : Math.max(0, others));
		engine.tick();
		offer(engine.speed(), engine.capacity(), engine.load());
		EngineSummary reported = engine.summary();
		if (reported != null && level.getGameTime() % SnowMelt.EVERY == 0)
			SnowMelt.around(level, worldPosition, reported.temperature(), 2);
		float crankSpeed = engine.crank()
			.getTheoreticalSpeed();
		boolean changed = Math.abs(crankSpeed - turning) >= 1 || (crankSpeed == 0) != (turning == 0);
		if (changed)
			turning = crankSpeed;
		if (engine.rebuilds() != rebuilds) {
			// A part has failed: a rod is gone, a head is broken, and the miniature shows it
			rebuilds = engine.rebuilds();
			newLook();
			changed = true;
		}
		if (upkeep.tick(engine, (ServerLevel) level))
			changed = true;
		governors = PackGovernors.of(governors, engine.level());
		if (governors.signalled() || level.getGameTime() % PackTanks.LOOK_EVERY == 0 && governors.look())
			changed = true;
		turbos = PackTurbos.of(turbos, engine.level());
		PackBoost blowing = turbos.read();
		if (blowing.differsFrom(boost)) {
			boost = blowing;
			changed = true;
		}
		if (reported != null && (summary == null || reported.differsFrom(summary))) {
			summary = reported;
			changed = true;
		}
		if (level.getGameTime() % PackTanks.LOOK_EVERY == 0 && engine.tanks()
			.look()) {
			// A battery's lamps are its block state, which only the design as seen carries
			if (engine.tanks()
				.relit())
				newLook();
			changed = true;
		}
		if (changed)
			sendData();
		if (changed || crankSpeed != 0 && level.getGameTime() % KEEP_EVERY == 0)
			keep();
		if (size == PackSize.NINTH && level.getGameTime() % 20 == 0 && working(reported))
			Achievements.award(level, List.of(worldPosition), Milestone.POCKET_POWER);
	}

	/**
	 * What the engine burns, wears and is filled with is in the design's own level, which marks nothing in the world: without this
	 * the chunk would be saved as it was loaded, and the pack go back to that.
	 */
	void keep() {
		if (level != null && !level.isClientSide)
			level.blockEntityChanged(worldPosition);
	}

	/** Whether the engine runs with at least half the load it can carry: a pack that is put to use, not just started. */
	private static boolean working(@Nullable EngineSummary engine) {
		return engine != null && engine.state() == EngineState.RUNNING && engine.availableTorque() > 0
			&& engine.loadTorque() >= 0.5f * engine.availableTorque();
	}

	/** How often, in ticks, a pack with radiators looks at the air outside it. */
	private static final int AIR_EVERY = 20;

	/** How fast the pack is carried, for its radiators. */
	private final AirAbout carried = new AirAbout();

	/** Where the casing's cells and those beside it are read from, moved for each: water is asked for every tick. */
	private final BlockPos.MutableBlockPos beside = new BlockPos.MutableBlockPos();

	/** The fastest fan or propeller blowing at any cell of the casing's {@code face} side, RPM. */
	private double blowing(Direction face) {
		double best = 0;
		for (int i = 0; outside(face, i); i++)
			best = Math.max(best, AirAbout.blowingFrom(level, beside.relative(face.getOpposite()), face));
		return best;
	}

	/** Moves {@link #beside} to cell {@code index} of the layer just outside that face of the casing; false past the last. */
	private boolean outside(Direction face, int index) {
		if (casing == null)
			return false;
		BlockPos corner = casing.corner(worldPosition);
		BlockPos cells = casing.cells();
		Direction.Axis axis = face.getAxis();
		boolean far = face.getAxisDirection() == Direction.AxisDirection.POSITIVE;
		int out = far ? axis.choose(cells.getX(), cells.getY(), cells.getZ()) : -1;
		int wide = axis == Direction.Axis.X ? 1 : cells.getX();
		int tall = axis == Direction.Axis.Y ? 1 : cells.getY();
		int deep = axis == Direction.Axis.Z ? 1 : cells.getZ();
		if (index >= wide * tall * deep)
			return false;
		int x = index / (tall * deep);
		int y = index / deep % tall;
		int z = index % deep;
		beside.set(corner.getX() + (axis == Direction.Axis.X ? out : x), corner.getY() + (axis == Direction.Axis.Y ? out : y),
			corner.getZ() + (axis == Direction.Axis.Z ? out : z));
		return true;
	}

	@Override
	public @Nullable EngineController controller() {
		return engine == null ? null : engine.crank()
			.controller();
	}

	/** What the engine inside reported last: on the client, what the server sent. Null before the engine's first tick. */
	@Override
	public @Nullable EngineSummary summary() {
		return summary;
	}

	@Override
	public float publishedCapacity() {
		return publishedCapacity;
	}

	@Override
	public float networkStress() {
		return stress;
	}

	private void offer(float speed, float capacity, float load) {
		// A falling capacity follows its load down and a rising one goes up ahead of it, or the line would be overstressed
		// between the two
		if (capacity < publishedCapacity) {
			offerLoad(load);
			offerCapacity(capacity);
		} else {
			offerCapacity(capacity);
			offerLoad(load);
		}
		if (speed != publishedSpeed) {
			publishedSpeed = speed;
			updateGeneratedRotation();
		}
	}

	private void offerCapacity(float capacity) {
		if (capacity == publishedCapacity)
			return;
		publishedCapacity = capacity;
		if (hasNetwork() && publishedSpeed != 0)
			notifyStressCapacityChange(calculateAddedStressCapacity());
	}

	private void offerLoad(float load) {
		if (load == publishedLoad)
			return;
		publishedLoad = load;
		if (hasNetwork())
			getOrCreateNetwork().updateStressFor(this, calculateStressApplied());
	}

	@Override
	public float getGeneratedSpeed() {
		return publishedSpeed;
	}

	@Override
	public float calculateAddedStressCapacity() {
		lastCapacityProvided = publishedCapacity;
		return publishedCapacity;
	}

	@Override
	public float calculateStressApplied() {
		lastStressApplied = publishedLoad;
		return publishedLoad;
	}

	/** The design as it stands now, every block's data as it has run; the one a save, a break and unpacking all take. Null when it holds none. */
	public @Nullable PackedDesign currentDesign() {
		if (design != null && engine != null)
			design = asRun(engine);
		return design;
	}

	/**
	 * The design as {@code running} has run it, or as it was last taken when its data has since grown over the cap: a save that
	 * threw would lose the whole chunk.
	 */
	private PackedDesign asRun(PackedEngine running) {
		try {
			return running.snapshot();
		} catch (IllegalArgumentException e) {
			if (!overfull)
				LOGGER.warn("The packed engine at {} holds more than can be saved; it is kept as it was before", worldPosition, e);
			overfull = true;
			return design;
		}
	}

	@Override
	public void invalidate() {
		super.invalidate();
		if (voice != null)
			voice.silence();
		if (blowers != null)
			blowers.silence();
		// Kept, since what it held may still be asked for; it starts again from that if this block should be ticked after all
		if (level != null && !level.isClientSide) {
			starters.release();
			controls.release();
		}
		if (engine != null)
			engine.close();
	}

	/** The design as it has run and its size, the one tag a save and the packed block's item both hold. Null when it holds none. */
	private @Nullable CompoundTag packedTag() {
		PackedDesign current = currentDesign();
		return current == null || casing == null ? null : packedTag(current, size, casing);
	}

	/** The tag form of a design at a size, which the designer puts on a new Packed Engine item and {@link #readPacked} reads. */
	public static CompoundTag packedTag(PackedDesign design, PackSize size, PackCasing casing) {
		CompoundTag tag = new CompoundTag();
		tag.put("Design", design.save());
		tag.putInt("PackSize", size.ordinal());
		casing.save(tag);
		return tag;
	}

	/** The design in a Packed Engine item's data, or null when it holds none or a damaged one. */
	public static @Nullable PackedDesign designOf(@Nullable CompoundTag packed, HolderLookup.Provider registries) {
		if (packed == null || !packed.contains("Design", Tag.TAG_COMPOUND))
			return null;
		try {
			return PackedDesign.load(packed.getCompound("Design"), registries);
		} catch (IllegalArgumentException e) {
			return null;
		}
	}

	/** Takes a design and size from {@link #packedTag}'s form; a damaged or oversized one leaves the block idle, not crashed. */
	private void readPacked(CompoundTag tag, HolderLookup.Provider registries) {
		int saved = tag.getInt("PackSize");
		size = saved >= 0 && saved < PackSize.values().length ? PackSize.values()[saved] : PackSize.THIRD;
		stopEngine();
		refused = false;
		newLook();
		try {
			design = tag.contains("Design", Tag.TAG_COMPOUND) ? PackedDesign.load(tag.getCompound("Design"), registries) : null;
		} catch (IllegalArgumentException e) {
			design = null;
		}
		casing = design == null ? null : PackCasing.load(tag, design, size);
	}

	// The block's item keeps the design, so breaking a pack and placing it again loses nothing

	@Override
	protected void collectImplicitComponents(net.minecraft.core.component.DataComponentMap.Builder components) {
		super.collectImplicitComponents(components);
		CompoundTag packed = packedTag();
		if (packed != null)
			components.set(CEComponents.PACKED_DESIGN.get(), packed);
	}

	@Override
	protected void applyImplicitComponents(DataComponentInput components) {
		super.applyImplicitComponents(components);
		CompoundTag packed = components.get(CEComponents.PACKED_DESIGN.get());
		if (packed == null || level == null)
			return;
		readPacked(packed, level.registryAccess());
		// Put down, it stands still, however it was running when it was taken up
		if (design != null)
			design = design.atRest();
		setChanged();
		sendData();
	}

	@Override
	protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		tag.putFloat("PackSpeed", publishedSpeed);
		tag.putFloat("PackCapacity", publishedCapacity);
		tag.putFloat("PackLoad", publishedLoad);
		tag.putInt("PackSize", size.ordinal());
		if (clientPacket && casing != null) {
			casing.save(tag);
			tag.putBoolean("Refused", refused);
			tag.putFloat("Turning", turning);
			boost.write(tag);
			fittings.write(tag);
			upkeep.write(tag);
			if (engine != null)
				PackGovernors.of(governors, engine.level())
					.write(tag);
		}
		CompoundTag packed = clientPacket ? null : packedTag();
		if (packed != null)
			for (String key : packed.getAllKeys())
				tag.put(key, packed.get(key)
					.copy());
		if (clientPacket && summary != null)
			tag.put("Summary", summary.write());
		super.write(tag, registries, clientPacket);
	}

	@Override
	protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		publishedSpeed = SavedNumbers.read(tag, "PackSpeed", 0);
		publishedCapacity = SavedNumbers.read(tag, "PackCapacity", 0);
		publishedLoad = SavedNumbers.read(tag, "PackLoad", 0);
		if (clientPacket) {
			int saved = tag.getInt("PackSize");
			size = saved >= 0 && saved < PackSize.values().length ? PackSize.values()[saved] : PackSize.THIRD;
		} else if (tag.contains("Design", Tag.TAG_COMPOUND))
			readPacked(tag, registries);
		if (clientPacket)
			summary = tag.contains("Summary", Tag.TAG_COMPOUND) ? EngineSummary.read(tag.getCompound("Summary")) : null;
		super.read(tag, registries, clientPacket);
		if (clientPacket)
			readSeen(tag, registries);
	}

	/** The client's half: the design as seen, when this update carries one, and where the casing lies. */
	private void readSeen(CompoundTag tag, HolderLookup.Provider registries) {
		refused = tag.getBoolean("Refused");
		turning = SavedNumbers.read(tag, "Turning", 0);
		boost = PackBoost.read(tag);
		fittings.read(tag);
		upkeep.read(tag);
		if (tag.contains("Look", Tag.TAG_BYTE_ARRAY) && level != null)
			try {
				view = new PackView(PackedDesign.loadKept(SentDesign.get(tag, "Look"), registries), level);
			} catch (IllegalArgumentException e) {
				view = null;
			}
		casing = view == null ? null : PackCasing.load(tag, view.seen(), size);
		if (view != null) {
			PackTanks.read(tag, view, registries);
			PackGovernors.read(tag, view);
		}
		invalidateRenderBoundingBox();
	}

	/** How fast the crank inside turns, signed, as last sent. */
	public float turning() {
		return turning;
	}

	/** How fast its turbos' wheels spin, as last sent; 0 with none. */
	public float spool() {
		return boost.spool();
	}

	/** Its turbos, blowers and nitrous, as last sent. */
	PackBoost boost() {
		return boost;
	}

	/** The miniature is drawn over the whole casing, from the pack's own block. */
	@Override
	protected AABB createRenderBoundingBox() {
		if (casing == null)
			return super.createRenderBoundingBox();
		BlockPos corner = casing.corner(worldPosition);
		BlockPos past = corner.offset(casing.cells());
		return new AABB(corner.getX(), corner.getY(), corner.getZ(), past.getX(), past.getY(), past.getZ());
	}

	/** A chunk being sent carries the design as seen. */
	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
		CompoundTag tag = withLook(super.getUpdateTag(registries));
		if (engine != null)
			engine.tanks()
				.writeAll(tag);
		return tag;
	}

	/** An update carries it only when it changed: the rest are figures and the tanks that have moved, sent as often as they do. */
	@Override
	public ClientboundBlockEntityDataPacket getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this, (entity, registries) -> {
			CompoundTag tag = super.getUpdateTag(registries);
			if (engine != null)
				engine.tanks()
					.writeDue(tag);
			if (!lookChanged)
				return tag;
			lookChanged = false;
			return withLook(tag);
		});
	}

	private CompoundTag withLook(CompoundTag tag) {
		PackView look = view();
		if (look != null)
			SentDesign.put(tag, "Look", look.seen()
				.save());
		return tag;
	}

	// Goggles

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		// The client is never sent the design, only how it looks
		if (design == null && view == null)
			return false;
		PackView look = view();
		if (look != null && PackGoggles.part(look, size, upkeep.lookedAt(), tooltip, isPlayerSneaking))
			return true;
		PackGoggles.whole(this, tooltip, isPlayerSneaking);
		super.addToGoggleTooltip(tooltip, isPlayerSneaking);
		if (isPlayerSneaking)
			PackGuide.goggles(tooltip, design != null ? design : view.seen());
		return true;
	}

	/** Whether a starter stands against the casing, by the engine's last look. */
	boolean starterFitted() {
		return !starters.starters()
			.isEmpty();
	}
}
