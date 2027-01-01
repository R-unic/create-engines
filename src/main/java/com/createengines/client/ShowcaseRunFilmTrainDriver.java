package com.createengines.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

import com.createengines.CreateEngines;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.contraptions.actors.seat.SeatBlock;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.logistics.vault.ItemVaultBlockEntity;
import com.simibubi.create.content.redstone.analogLever.AnalogLeverBlockEntity;
import com.simibubi.create.content.trains.station.StationBlockEntity;

import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.plot.PlotChunkHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Puts {@link ShowcaseRunFilmTrain}'s blocks together at a Create station and drives the train off. Only loaded in a run that has
 * Sable and Loconautics; Loconautics itself is reached by reflection, since this mod is not built against it. Part of
 * {@link ShowcaseRunFilm}.
 */
final class ShowcaseRunFilmTrainDriver {

	private static final String THEIRS = "com.lycoris.loconautics.";
	/** The station's mark on the track, past the bridge before the locomotive's nose, and the station beside it. */
	private static final BlockPos MARK = new BlockPos(ShowcaseRunFilmTrain.LOCO_WEST - 7, 0, ShowcaseRunFilmRails.RAIL);
	private static final BlockPos STATION = MARK.north(4);
	/**
	 * Where on the line the train is stopped again: past where the last of its shots leaves it, so it is not seen standing, and far
	 * enough from the track's end that no camera near it sees that. It coasts some 45 blocks more. At -175 it was slowing down all
	 * through the shot from the air.
	 */
	private static final int STOP = -270;

	private static ServerSubLevel locomotive;
	private static final List<ServerSubLevel> WAGONS = new ArrayList<>();
	private static BlockEntity transmission;
	private static AnalogLeverBlockEntity lever;
	private static boolean rolling;
	/** Where it was when last looked at, and the most it has moved in a tick. */
	private static double lastSeen = Double.NaN;
	private static int lastLook;
	private static double fastest;

	private ShowcaseRunFilmTrainDriver() {
	}

	static void station(ServerLevel level, BlockPos at) {
		BlockPos pos = at.offset(STATION);
		for (int down = 1; down < 8 && level.getBlockState(pos.below(down))
			.canBeReplaced(); down++)
			level.setBlock(pos.below(down), Blocks.STONE_BRICKS.defaultBlockState(), Block.UPDATE_ALL);
		level.setBlock(pos, AllBlocks.TRACK_STATION.getDefaultState(), Block.UPDATE_ALL);
		if (!(level.getBlockEntity(pos) instanceof StationBlockEntity station))
			throw new IllegalStateException("no station at " + pos);
		CompoundTag tag = station.saveWithoutMetadata(level.registryAccess());
		tag.put("TargetTrack", NbtUtils.writeBlockPos(MARK.subtract(STATION)));
		tag.putBoolean("TargetDirection", true);
		station.loadWithComponents(tag, level.registryAccess());
		station.notifyUpdate();
	}

	static void assemble(ServerLevel level, ServerPlayer player, BlockPos at) {
		BlockPos pos = at.offset(STATION);
		try {
			StationBlockEntity station = (StationBlockEntity) level.getBlockEntity(pos);
			CreateEngines.LOGGER.info("Film train: the station's mark is valid: {}, assembling: {}", station.edgePoint.hasValidTrack(),
				station.enterAssemblyMode(player));
			station.refreshAssemblyInfo();
			CreateEngines.LOGGER.info("Film train: it assembles towards the {}", station.getAssemblyDirection());
			Class.forName(THEIRS + "trainphysics.spawn.StationAssembly")
				.getMethod("assembleFromStation", ServerPlayer.class, BlockPos.class)
				.invoke(null, player, pos);
			CompoundTag after = station.saveWithoutMetadata(level.registryAccess());
			if (after.contains("LastException"))
				CreateEngines.LOGGER.error("Film train: the station will not: {}", after.get("LastException"));
			for (Object train : (Iterable<?>) Class.forName(THEIRS + "trainphysics.state.SableTrainRegistry")
				.getMethod("all")
				.invoke(null)) {
				Object car = train.getClass()
					.getMethod("car")
					.invoke(train);
				UUID id = (UUID) car.getClass()
					.getMethod("subLevelId")
					.invoke(car);
				adopt((ServerSubLevel) SubLevelContainer.getContainer(level)
					.getSubLevel(id));
			}
		} catch (ReflectiveOperationException e) {
			CreateEngines.LOGGER.error("Film train: Loconautics is not as this harness knows it", e);
		}
		if (locomotive == null || WAGONS.size() != ShowcaseRunFilmTrainWagons.COUNT || transmission == null || lever == null)
			CreateEngines.LOGGER.error("Film train: not whole: locomotive {}, wagons {}, transmission {}, lever {}", locomotive, WAGONS,
				transmission, lever);
	}

	/** Learns which carriage this is by what is on it, and where the driver's lever now is. */
	private static void adopt(ServerSubLevel carriage) {
		for (BlockEntity part : parts(carriage)) {
			if (part instanceof AnalogLeverBlockEntity found) {
				lever = found;
				locomotive = carriage;
			}
			if (part.getClass()
				.getSimpleName()
				.equals("TransmissionBlockEntity"))
				transmission = part;
		}
		if (carriage != locomotive)
			WAGONS.add(carriage);
	}

	private static List<BlockEntity> parts(ServerSubLevel carriage) {
		List<BlockEntity> parts = new ArrayList<>();
		if (carriage != null && !carriage.isRemoved())
			for (PlotChunkHolder chunk : carriage.getPlot()
				.getLoadedChunks())
				parts.addAll(chunk.getChunk()
					.getBlockEntities()
					.values());
		return parts;
	}

	/** Moves the driver's lever a notch at a time, as a hand does. The transmission hears it by the link under it; 0 holds the train. */
	static void drive(int power) {
		if (lever == null)
			return;
		rolling = power != 0;
		while (lever.getState() != power)
			lever.changeState(lever.getState() > power);
	}

	/** Takes the sheets off the engine room's side away from the dock, or hangs them again. */
	static void hatches(ServerLevel level, boolean on) {
		if (lever != null)
			ShowcaseRunFilmTrainBody.hatches(level, origin(), 1, on);
	}

	/** Somebody takes the driver's seat. */
	static void seat(ServerLevel level, Entity driver) {
		if (lever != null)
			SeatBlock.sitDown(level, origin().offset(ShowcaseRunFilmTrain.SEAT), driver);
	}

	/** What the engine's corner is to the locomotive's blocks where they are now. */
	private static BlockPos origin() {
		return lever.getBlockPos()
			.subtract(ShowcaseRunFilmTrain.LEVER);
	}

	/** Names what still stands in the way of a train as wide as this one as far as it goes, where only air should be once it is put together. */
	static void obstacles(ServerLevel level, BlockPos at) {
		Map<String, Integer> found = new TreeMap<>();
		for (BlockPos pos : BlockPos.betweenClosed(at.offset(STOP + ShowcaseRunFilmTrain.LOCO_WEST, 1, ShowcaseRunFilmRails.RAIL - 2),
			at.offset(ShowcaseRunFilmRails.EAST_END, ShowcaseRunFilmTrain.ROOF + 3, ShowcaseRunFilmRails.RAIL + 2)))
			if (!level.getBlockState(pos)
				.getCollisionShape(level, pos)
				.isEmpty())
				found.merge(level.getBlockState(pos)
					.getBlock() + " from " + pos.subtract(at)
						.toShortString(), 1, Integer::sum);
		if (found.isEmpty())
			CreateEngines.LOGGER.info("Film train: nothing in its way");
		else
			CreateEngines.LOGGER.error("Film train: in its way: {}", found);
	}

	/** Holds the train again before the end of the track, and says so if it was stopped by anything else. */
	static void watch(BlockPos at) {
		double[] where = position();
		if (!rolling || where == null)
			return;
		int tick = locomotive.getLevel()
			.getServer()
			.getTickCount();
		if (tick == lastLook)
			return;
		double moved = Math.abs(where[0] - lastSeen) / (tick - lastLook);
		lastSeen = where[0];
		lastLook = tick;
		if (moved < fastest / 2)
			CreateEngines.LOGGER.error("Film train: something stopped it at {}", String.format(Locale.ROOT, "%.1f", where[0] - at.getX()));
		if (!Double.isNaN(moved))
			fastest = moved < fastest / 2 ? 0 : Math.max(fastest, moved);
		if (where[0] < at.getX() + STOP)
			drive(0);
	}

	/** Where the locomotive is in the world, or null when there is none. */
	static double[] position() {
		if (locomotive == null || locomotive.isRemoved())
			return null;
		var at = locomotive.logicalPose()
			.position();
		return new double[] {at.x, at.y, at.z};
	}

	static void report(ServerLevel level, BlockPos at) {
		double[] where = position();
		if (where == null) {
			CreateEngines.LOGGER.error("Film train: no locomotive");
			return;
		}
		String state = "MISSING";
		StringBuilder engine = new StringBuilder();
		for (BlockEntity part : parts(locomotive))
			if (part instanceof CrankshaftBlockEntity crank) {
				if (crank.controller() != null && crank.summary() != null)
					state = crank.summary()
						.state() + " " + Math.round(crank.summary()
							.rpm()) + " rpm";
			} else if (part instanceof KineticBlockEntity kinetic && (part == transmission || part.getClass()
				.getSimpleName()
				.equals("BearingAxleBlockEntity")))
				engine.append(", ")
					.append(part.getClass()
						.getSimpleName())
					.append(' ')
					.append(kinetic.getSpeed())
					.append(kinetic.isOverStressed() ? " (overstressed)" : "");
		engine.append(", fuel");
		for (BlockEntity part : parts(locomotive))
			if (part instanceof CylinderHeadBlockEntity head)
				engine.append(' ')
					.append(head.tank()
						.getFluidAmount());
			else if (part instanceof FluidTankBlockEntity tank && tank.isController())
				engine.append(" tank ")
					.append(tank.getTankInventory()
						.getFluidAmount());
		Map<String, Integer> aboard = new TreeMap<>();
		int stores = 0;
		for (BlockEntity part : WAGONS.stream()
			.flatMap(wagon -> parts(wagon).stream())
			.toList()) {
			IItemHandler items = level.getCapability(Capabilities.ItemHandler.BLOCK, part.getBlockPos(), null);
			// A vault is one store seen from each of its blocks
			if (items == null || part instanceof ItemVaultBlockEntity vault && !vault.isController())
				continue;
			stores++;
			for (int slot = 0; slot < items.getSlots(); slot++)
				if (!items.getStackInSlot(slot)
					.isEmpty())
					aboard.merge(items.getStackInSlot(slot)
						.getItem()
						.toString(), items.getStackInSlot(slot)
							.getCount(), Integer::sum);
		}
		double[] last = WAGONS.isEmpty() ? where : new double[] {WAGONS.get(WAGONS.size() - 1)
			.logicalPose()
			.position().x};
		CreateEngines.LOGGER.info("Film train: at {}, a wagon at {}, engine {}, aboard {} in {} stores", 
			String.format(Locale.ROOT, "%.1f %.1f %.1f", where[0] - at.getX(), where[1] - at.getY(), where[2] - at.getZ()), Math.round(last[0] - at.getX()), state + engine, aboard, stores);
	}
}
