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
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.logistics.vault.ItemVaultBlockEntity;
import com.simibubi.create.content.trains.station.StationBlockEntity;

import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.plot.PlotChunkHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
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
	/** The station's mark on the track, just past the locomotive's nose, and the station beside it. */
	private static final BlockPos MARK = new BlockPos(ShowcaseRunFilmTrain.LOCO_WEST - 4, 0, ShowcaseRunFilmRails.RAIL);
	private static final BlockPos STATION = MARK.south(4);
	/** Where on the line the train is stopped again, before the track runs out. */
	private static final int STOP = ShowcaseRunFilmRails.WEST_END + 30;

	private static ServerSubLevel locomotive;
	private static final List<ServerSubLevel> WAGONS = new ArrayList<>();
	private static BlockEntity transmission;
	private static boolean rolling;

	private ShowcaseRunFilmTrainDriver() {
	}

	static void station(ServerLevel level, BlockPos at) {
		BlockPos pos = at.offset(STATION);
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
			if (after.contains("AssemblyException"))
				CreateEngines.LOGGER.error("Film train: the station will not: {}", after.get("AssemblyException"));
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
		if (locomotive == null || WAGONS.size() != 2 || transmission == null)
			CreateEngines.LOGGER.error("Film train: not whole: locomotive {}, wagons {}, transmission {}", locomotive, WAGONS, transmission);
	}

	/** Couplers rest two blocks apart but join from a block and a half, so cars built in line only do so when that is made longer. */
	static void couple() {
		try {
			Class.forName(THEIRS + "content.knuckle.KnuckleTuning")
				.getField("connectDistance")
				.setDouble(null, 2.1);
		} catch (ReflectiveOperationException e) {
			CreateEngines.LOGGER.error("Film train: the couplers are not as this harness knows them", e);
		}
	}

	/** Learns which carriage this is by what is on it; the engine's heads are then kept in fuel where they now are. */
	private static void adopt(ServerSubLevel carriage) {
		List<BlockPos> heads = new ArrayList<>();
		for (BlockEntity part : parts(carriage)) {
			if (part instanceof CylinderHeadBlockEntity)
				heads.add(part.getBlockPos());
			if (part.getClass()
				.getSimpleName()
				.equals("TransmissionBlockEntity"))
				transmission = part;
		}
		if (heads.isEmpty()) {
			WAGONS.add(carriage);
			return;
		}
		locomotive = carriage;
		if (heads.size() != ShowcaseRunFilmTrain.heads)
			CreateEngines.LOGGER.error("Film train: {} of {} heads came along", heads.size(), ShowcaseRunFilmTrain.heads);
		for (int i = 0; i < Math.min(heads.size(), ShowcaseRunFilmTrain.heads); i++) {
			int index = ShowcaseRunFilmTrain.firstHead + i;
			ShowcaseRun.TANKS.set(index, new ShowcaseRun.Tank(heads.get(i), ShowcaseRun.TANKS.get(index)
				.fuel()));
		}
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

	/** Sets the transmission, which is what a driver's lever or a schedule does: 0 holds the train. */
	static void drive(int rpm) {
		if (transmission == null)
			return;
		rolling = rpm != 0;
		try {
			transmission.getClass()
				.getMethod("setComputerDrive", float.class, boolean.class)
				.invoke(transmission, (float) rpm, false);
		} catch (ReflectiveOperationException e) {
			CreateEngines.LOGGER.error("Film train: the transmission does not take a speed", e);
		}
	}

	/** Holds the train again before the end of the track. */
	static void watch(BlockPos at) {
		double[] where = position();
		if (rolling && where != null && where[0] < at.getX() + STOP)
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
		StringBuilder engine = new StringBuilder();
		for (BlockEntity part : parts(locomotive))
			if (part instanceof CrankshaftBlockEntity crank && crank.controller() != null && crank.summary() != null && engine.isEmpty())
				engine.append(crank.summary()
					.state())
					.append(' ')
					.append(Math.round(crank.summary()
						.rpm()))
					.append(" rpm");
			else if (part instanceof KineticBlockEntity kinetic && (part == transmission || part.getClass()
				.getSimpleName()
				.equals("BearingAxleBlockEntity")))
				engine.append(", ")
					.append(part.getClass()
						.getSimpleName())
					.append(' ')
					.append(kinetic.getSpeed())
					.append(kinetic.isOverStressed() ? " (overstressed)" : "");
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
			String.format(Locale.ROOT, "%.1f %.1f %.1f", where[0] - at.getX(), where[1] - at.getY(), where[2] - at.getZ()), Math.round(last[0] - at.getX()), engine, aboard, stores);
	}
}
