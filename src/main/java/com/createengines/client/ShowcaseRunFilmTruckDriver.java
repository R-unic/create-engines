package com.createengines.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.createengines.CreateEngines;
import com.createengines.content.pack.PackedEngineBlockEntity;

import com.simibubi.create.content.contraptions.actors.seat.SeatBlock;

import dev.ryanhcode.sable.api.SubLevelAssemblyHelper;
import dev.ryanhcode.sable.companion.math.BoundingBox3i;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Lifts {@link ShowcaseRunFilmTruck}'s blocks into one moving structure and drives it off. Only loaded in a run that has Sable. Part
 * of {@link ShowcaseRunFilm}.
 */
final class ShowcaseRunFilmTruckDriver {

	private static ServerSubLevel truck;
	private static PackedEngineBlockEntity pack;
	private static BlockPos lever;

	/** From the world to the truck's blocks, which lie far away from where it is seen. */
	static final ShowcaseRunFilmReach.Place PLACE = new ShowcaseRunFilmReach.Place() {
		@Override
		public Vec3 in(Vec3 seen) {
			return truck.logicalPose()
				.transformPositionInverse(seen);
		}

		@Override
		public Vec3 out(Vec3 lies) {
			return truck.logicalPose()
				.transformPosition(lies);
		}
	};

	private ShowcaseRunFilmTruckDriver() {
	}

	static void lift(ServerLevel level, BlockPos at) {
		BlockPos[] box = ShowcaseRunFilmTruck.box(at);
		List<BlockPos> blocks = new ArrayList<>();
		for (BlockPos pos : BlockPos.betweenClosed(box[0], box[1]))
			if (!level.getBlockState(pos)
				.isAir())
				blocks.add(pos.immutable());
		truck = SubLevelAssemblyHelper.assembleBlocks(level, blocks.get(0), blocks, BoundingBox3i.from(blocks));
		for (var chunk : truck.getPlot()
			.getLoadedChunks())
			for (BlockEntity part : chunk.getChunk()
				.getBlockEntities()
				.values())
				if (part instanceof PackedEngineBlockEntity found)
					pack = found;
		var plot = truck.getPlot()
			.getBoundingBox();
		for (BlockPos pos : BlockPos.betweenClosed(plot.minX(), plot.minY(), plot.minZ(), plot.maxX(), plot.maxY(), plot.maxZ()))
			if (level.getBlockState(pos)
				.getBlock() instanceof LeverBlock)
				lever = pos.immutable();
		CreateEngines.LOGGER.info("Film truck: {} blocks lifted, pack {}, lever {}", blocks.size(), pack != null, lever != null);
	}

	/** Lets the clutch in, or out again. */
	static void drive(ServerLevel level, boolean on) {
		if (lever != null)
			ShowcaseRunFilmWater.lever(level, lever, !on);
	}

	/** Takes the near sheets of the bonnet off the lifted truck, so the engine is seen and somebody can fit them, or puts them on. */
	static void bonnet(ServerLevel level, boolean on) {
		for (ShowcaseRunFilmTruckBody.Sheet sheet : sheets())
			sheet.set(level, cell(BlockPos.ZERO), on);
	}

	/**
	 * The sheets of the bonnet that somebody beside the truck, on the side of the works, gets at: all but those past the engine, and those over
	 * the radiator, which the lid is carried on from.
	 */
	static List<ShowcaseRunFilmTruckBody.Sheet> sheets() {
		return lever == null ? List.of() : ShowcaseRunFilmTruckBody.bonnet()
			.stream()
			.filter(sheet -> sheet.at()
				.getZ() >= 0 && sheet.at()
					.getX() < ShowcaseRunFilmTruck.NOSE)
			.toList();
	}

	/** Where a block of the truck lies, counted from its tail, or null when there is no truck. */
	static BlockPos cell(BlockPos at) {
		return lever == null ? null : lever.subtract(ShowcaseRunFilmTruck.LEVER)
			.offset(at);
	}

	/** Somebody takes the seat behind the steering wheel. */
	static void seat(ServerLevel level, Entity driver) {
		if (lever != null)
			SeatBlock.sitDown(level, cell(ShowcaseRunFilmTruckBody.SEAT), driver);
	}

	/** Where the truck is in the world, or null when there is none. */
	static double[] position() {
		if (truck == null || truck.isRemoved())
			return null;
		var at = truck.logicalPose()
			.position();
		return new double[] {at.x, at.y, at.z};
	}

	static void report(BlockPos at) {
		double[] where = position();
		double bed = where == null ? 0 : PLACE.out(Vec3.atLowerCornerOf(cell(new BlockPos(0, 3, 0)))).y - at.getY();
		// A truck that stays put is most often asking its engine for more than it has
		var line = pack == null || !pack.hasNetwork() ? null : pack.getOrCreateNetwork();
		String load = line == null ? "none" : String.format(Locale.ROOT, "%.0f of %.0f SU", line.calculateStress(), line.calculateCapacity());
		CreateEngines.LOGGER.info("Film truck: at {}, its bed {} up, load {}, pack {}", where == null ? "nowhere" : String.format(Locale.ROOT, "%.1f %.1f %.1f",
			where[0] - at.getX(), where[1] - at.getY(), where[2] - at.getZ()), String.format(Locale.ROOT, "%.2f", bed), load, pack == null ? "MISSING" : ShowcaseRunFilmPacks.report(pack));
	}
}
