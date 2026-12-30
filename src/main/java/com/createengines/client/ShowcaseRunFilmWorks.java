package com.createengines.client;

import static com.createengines.client.ShowcaseRun.CY;
import static com.createengines.client.ShowcaseRun.CZ;
import static com.createengines.client.ShowcaseRun.axisX;
import static com.createengines.client.ShowcaseRun.set;
import static com.createengines.client.ShowcaseRunWorks.axisState;

import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

import com.createengines.CreateEngines;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.content.tool.TimingToolItem;
import com.createengines.engine.EngineController;
import com.createengines.engine.topology.FiringPlanner;
import com.createengines.registry.CEBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.decoration.girder.GirderBlock;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.belt.item.BeltConnectorItem;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.content.kinetics.chainDrive.ChainDriveBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;

/**
 * The works the film's hero drives, an L of two lines that meet at a gearbox. Along the crank's own line, a shaft at its height runs
 * west over three presses. At a right angle to it is the ore wing ({@link ShowcaseRunFilmWing}), whose conveyor brings hot iron
 * south to a second one under the presses; the plate leaves by a third for the dock, where a train takes it away
 * ({@link ShowcaseRunFilmTrain}). The shaft changes height or side only in encased chain drives; the belts carry goods and nothing
 * else. Nothing here is turned by a Creative Motor, filled again by the harness or moved by it, but for the levers a player would
 * throw: a water wheel starts the engine ({@link ShowcaseRunFilmWater}), and a clutch lets the works stand still until it runs. Part
 * of {@link ShowcaseRunFilm}.
 *
 * <p>All positions are from the engine's corner. The crank is along x at {@code CY}, {@code CZ}; the works go west from it.
 */
final class ShowcaseRunFilmWorks {

	private static final BlockPos CLUTCH = new BlockPos(-1, CY, CZ);
	/** The chain case past the clutch, from the line shaft to the output belt at its foot. */
	private static final int CASE = CLUTCH.getX() - 1;
	private static final int[] PRESSES = {-6, -7, -8};

	/** The conveyor under the presses, from the end of the ore wing's to the output belt that crosses its own. */
	private static final int BELT_Y = 1;
	private static final int BELT_WEST = ShowcaseRunFilmWing.LINE;
	private static final int BELT_EAST = -4;

	/** The output belt runs out of the hall to the dock, and ends at a funnel into {@link #HATCH}. */
	static final int OUTPUT = CASE - 1;
	static final int OUTPUT_END = CZ + 6;
	/** What the plate goes into: the dock's side of the train's hatch, or a crate when no train can come. */
	static final BlockPos HATCH = new BlockPos(OUTPUT, BELT_Y + 1, OUTPUT_END + 1);

	private ShowcaseRunFilmWorks() {
	}

	static void build(ServerLevel level, ServerPlayer player, BlockPos at) {
		player.getInventory()
			.add(new ItemStack(CEBlocks.CAM_LOBE.get(), 64));
		player.getInventory()
			.add(new ItemStack(CEBlocks.CAMSHAFT.get(), 64));
		ShowcaseRunFilmHero.build(level, player, at);
		ShowcaseRunFilmWing.build(level, at);
		lineShaft(level, at);
		presses(level, at);
		belt(level, at.offset(BELT_WEST, BELT_Y, CZ), at.offset(BELT_EAST, BELT_Y, CZ), Axis.Z);
		for (int x : new int[] {-15, -10, -5})
			set(level, at, x, 0, CZ, girder());
		output(level, at);
		if (ShowcaseRunFilm.hall) {
			ShowcaseRunFilmShop.build(level, at);
			ShowcaseRunFilmSawmill.build(level, player, at);
		}
		// Before any timber is up, which it would fell too
		ShowcaseRunFilmWater.fell(level, at);
		ShowcaseRunFilmYard.dress(level, at);
		if (ShowcaseRunFilm.hall)
			ShowcaseRunFilmRails.build(level, at);
		// The race is dug through the yard, the line's bank and the hall's west wall
		ShowcaseRunFilmWater.build(level, at);
		if (!ShowcaseRunFilm.hall)
			return;
		// The race was dug across the line
		ShowcaseRunFilmRails.track(level, at);
		ShowcaseRunFilmTrain.build(level, player, at);
		if (ShowcaseRunFilmTrain.present())
			ShowcaseRunFilmTrainWagons.yard(level, at);
		ShowcaseRunFilmPacks.lay(level, player, at);
		ShowcaseRunFilmLineside.build(level, at);
		ShowcaseRunFilmAnimals.paddock(level, at);
		ShowcaseRunFilmFittings.build(level, at);
		// Last, round whatever stands there by now
		ShowcaseRunFilmGarden.build(level, at);
	}

	static void time(ServerLevel level, BlockPos at) {
		TimingToolItem.apply(level, at.offset(1, CY, CZ), FiringPlanner.Style.SMOOTH);
	}

	private static BlockState shaft() {
		return axisX(AllBlocks.SHAFT.getDefaultState());
	}

	private static BlockState girder() {
		return AllBlocks.METAL_GIRDER.get()
			.defaultBlockState();
	}

	/** A column of one block, from the ground up to and with {@code top}. */
	private static void column(ServerLevel level, BlockPos at, int x, int z, int top, BlockState state) {
		for (int y = 0; y <= top; y++)
			set(level, at, x, y, z, state);
	}

	/** A row of encased chain drives between two cells above or beside each other, which turns shafts along {@code axis} at any of them. */
	static void chain(ServerLevel level, BlockPos one, BlockPos other, Axis axis) {
		boolean upright = one.getY() != other.getY();
		BlockPos from = one.compareTo(other) < 0 ? one : other;
		int links = one.distManhattan(other);
		Direction on = upright ? Direction.UP : axis == Axis.X ? Direction.SOUTH : Direction.EAST;
		for (int i = 0; i <= links; i++) {
			ChainDriveBlock.Part part = i == 0 ? ChainDriveBlock.Part.START : i == links ? ChainDriveBlock.Part.END : ChainDriveBlock.Part.MIDDLE;
			// The shape is given whole, so no neighbour may guess at it while the row is half laid. Its first coordinate is the first of
			// the two its axis is not along: y for shafts along x, x for shafts along z
			level.setBlock(from.relative(on, i), axisState(AllBlocks.ENCASED_CHAIN_DRIVE.get(), axis).setValue(ChainDriveBlock.PART, part)
				.setValue(ChainDriveBlock.CONNECTED_ALONG_FIRST_COORDINATE, upright == (axis == Axis.X)), Block.UPDATE_ALL | Block.UPDATE_KNOWN_SHAPE);
		}
	}

	/** A belt between two shafts, which it lays first. */
	static void belt(ServerLevel level, BlockPos from, BlockPos to, Axis axis) {
		for (BlockPos end : new BlockPos[] {from, to})
			level.setBlock(end, axisState(AllBlocks.SHAFT.get(), axis), Block.UPDATE_ALL);
		if (BeltConnectorItem.canConnect(level, from, to))
			BeltConnectorItem.createBelts(level, from, to);
		else
			CreateEngines.LOGGER.error("Film: no belt will go from {} to {}", from, to);
	}

	/**
	 * The crank's near end through a clutch with a lever on it, and west as one straight shaft to the gearbox where the ore wing's
	 * begins. A chain drive beside that turns the conveyor.
	 */
	private static void lineShaft(ServerLevel level, BlockPos at) {
		set(level, at, CLUTCH.getX(), CY, CZ, axisX(AllBlocks.CLUTCH.getDefaultState()));
		set(level, at, CLUTCH.getX(), CY + 1, CZ, Blocks.LEVER.defaultBlockState()
			.setValue(LeverBlock.FACE, AttachFace.FLOOR)
			.setValue(LeverBlock.FACING, Direction.EAST)
			.setValue(LeverBlock.POWERED, true));
		chain(level, at.offset(CASE, BELT_Y, CZ), at.offset(CASE, CY, CZ), Axis.X);
		gearDown(level, at.offset(CASE, BELT_Y, CZ), at.offset(CASE, BELT_Y - 1, CZ));
		for (int x = CASE - 1; x > BELT_WEST; x--)
			set(level, at, x, CY, CZ, shaft());
		// The two dials the miller reads, on the line itself before the presses
		set(level, at, CASE - 2, CY, CZ, ShowcaseRunFilmHero.dial(AllBlocks.SPEEDOMETER.getDefaultState()));
		set(level, at, CASE - 3, CY, CZ, ShowcaseRunFilmHero.dial(AllBlocks.STRESSOMETER.getDefaultState()));
		set(level, at, BELT_WEST, CY, CZ, axisState(AllBlocks.GEARBOX.get(), Axis.Y));
		chain(level, at.offset(BELT_WEST, BELT_Y, CZ + 1), at.offset(BELT_WEST, CY, CZ + 1), Axis.Z);
	}

	/**
	 * Halves what a chain drive is handed, where the turned-up speed scale is too much: the output belt, whose plate would cross
	 * before it was seen, and the truck's wheels, which would ask for more than its engine has. The chain drive at
	 * {@code foot} becomes an Adjustable Chain Gearshift, powered by a redstone block at {@code power}; at the mod's own
	 * scale the chain drive stays.
	 */
	static void gearDown(ServerLevel level, BlockPos foot, BlockPos power) {
		if (EngineController.speedScale() <= 1)
			return;
		BlockState drive = level.getBlockState(foot);
		level.setBlock(foot, AllBlocks.ADJUSTABLE_CHAIN_GEARSHIFT.getDefaultState()
			.setValue(BlockStateProperties.AXIS, drive.getValue(BlockStateProperties.AXIS))
			.setValue(ChainDriveBlock.PART, drive.getValue(ChainDriveBlock.PART))
			.setValue(ChainDriveBlock.CONNECTED_ALONG_FIRST_COORDINATE, drive.getValue(ChainDriveBlock.CONNECTED_ALONG_FIRST_COORDINATE)),
			Block.UPDATE_ALL | Block.UPDATE_KNOWN_SHAPE);
		level.setBlock(power, Blocks.REDSTONE_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
	}

	/** The works stand still until the lever is thrown: the clutch lets go of the line while it has a signal. */
	static void engageClutch(ServerLevel level, BlockPos at) {
		ShowcaseRunFilmWater.lever(level, at.offset(CLUTCH)
			.above(), false);
	}

	/** Three presses on the line shaft itself, over the conveyor, in an iron portal frame. */
	private static void presses(ServerLevel level, BlockPos at) {
		int east = PRESSES[0] + 1;
		int west = PRESSES[PRESSES.length - 1] - 1;
		for (int x : PRESSES) {
			set(level, at, x, CY, CZ, AllBlocks.MECHANICAL_PRESS.getDefaultState()
				.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
			set(level, at, x, CY + 1, CZ, AllBlocks.BRASS_CASING.getDefaultState());
		}
		for (int side : new int[] {-1, 1}) {
			for (int x = west; x <= east; x++)
				set(level, at, x, CY + 1, CZ + side, beam(Axis.X));
			for (int x : new int[] {west, east}) {
				column(level, at, x, CZ + side, CY, girder());
				set(level, at, x, 0, CZ + side, AllBlocks.INDUSTRIAL_IRON_BLOCK.getDefaultState());
			}
		}
		for (int x : new int[] {west, east})
			set(level, at, x, CY + 1, CZ, beam(Axis.Z));
	}

	private static BlockState beam(Axis axis) {
		return girder().setValue(GirderBlock.AXIS, axis)
			.setValue(GirderBlock.X, axis == Axis.X)
			.setValue(GirderBlock.Z, axis == Axis.Z)
			.setValue(GirderBlock.TOP, false)
			.setValue(GirderBlock.BOTTOM, false);
	}

	/** The belt that takes the plate across the yard to the dock, turned by the foot of the chain case. */
	private static void output(ServerLevel level, BlockPos at) {
		belt(level, at.offset(OUTPUT, BELT_Y, CZ), at.offset(OUTPUT, BELT_Y, OUTPUT_END), Axis.X);
		for (int z = CZ + 2; z < OUTPUT_END - 1; z += 2)
			set(level, at, OUTPUT, 0, z, girder());
		set(level, at, HATCH.getX(), HATCH.getY() - 1, HATCH.getZ(), AllBlocks.BRASS_CASING.getDefaultState());
		if (!ShowcaseRunFilm.hall || !ShowcaseRunFilmTrain.hatch(level, at.offset(HATCH), Direction.SOUTH))
			set(level, at, HATCH.getX(), HATCH.getY(), HATCH.getZ(), Blocks.BARREL.defaultBlockState());
		set(level, at, OUTPUT, BELT_Y + 1, OUTPUT_END, AllBlocks.BRASS_BELT_FUNNEL.getDefaultState()
			.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
	}

	static float speed(ServerLevel level, BlockPos pos) {
		return level.getBlockEntity(pos) instanceof KineticBlockEntity part ? part.getSpeed() : Float.NaN;
	}

	/** How fast each part of the works turns and where the goods are, so a still of a stopped machine is explained. */
	static void report(ServerLevel level, BlockPos at) {
		Map<String, BlockPos> parts = new TreeMap<>(Map.of("crank", new BlockPos(1, CY, CZ), "line", new BlockPos(-4, CY, CZ), "pump",
			new BlockPos(0, ShowcaseRunFilmHero.PUMP, CZ + 4), "press", new BlockPos(PRESSES[2], CY, CZ), "conveyor", new BlockPos(BELT_EAST, BELT_Y, CZ), "ore belt",
			ShowcaseRunFilmWing.pos(BlockPos.ZERO, 1, BELT_Y, 0), "crusher+", ShowcaseRunFilmWing.pos(BlockPos.ZERO, ShowcaseRunFilmWing.CRUSHER, CY, 1),
			"crusher-", ShowcaseRunFilmWing.pos(BlockPos.ZERO, ShowcaseRunFilmWing.CRUSHER, CY, -1), "output", new BlockPos(OUTPUT, BELT_Y, OUTPUT_END)));
		StringBuilder speeds = new StringBuilder();
		parts.forEach((name, pos) -> speeds.append(name)
			.append(' ')
			.append(level.getBlockEntity(at.offset(pos)) instanceof KineticBlockEntity part
				? part.getSpeed() + (part.isOverStressed() ? " (overstressed)" : "") : "MISSING")
			.append(", "));
		Map<String, Integer> made = new TreeMap<>();
		if (level.getBlockEntity(at.offset(HATCH)) instanceof Container crate)
			for (int slot = 0; slot < crate.getContainerSize(); slot++)
				if (!crate.getItem(slot)
					.isEmpty())
					made.merge(crate.getItem(slot)
						.getItem()
						.toString(), crate.getItem(slot)
							.getCount(), Integer::sum);
		// What missed a belt lies about, and only until the harness next sweeps up
		Map<String, Integer> lost = new TreeMap<>();
		for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(40)))
			lost.merge(item.getItem()
				.getItem() + " at " + item.blockPosition()
					.subtract(at)
					.toShortString(), item.getItem()
						.getCount(), Integer::sum);
		CreateEngines.LOGGER.info("Film works: {}in the crate {}, dropped {}, on the ore belt: {}on the conveyor: {}on the output belt: {}", speeds, made,
			lost, riding(level, ShowcaseRunFilmWing.pos(at, 1, BELT_Y, 0)), riding(level, at.offset(BELT_EAST, BELT_Y, CZ)),
			riding(level, at.offset(OUTPUT, BELT_Y, OUTPUT_END)));
		CreateEngines.LOGGER.info("Film power: {}, engine {}, {}, {}", ShowcaseRunFilmWater.report(level, at),
			level.getBlockEntity(at.offset(1, CY, CZ)) instanceof CrankshaftBlockEntity crank && crank.summary() != null ? crank.summary()
				.state() : "MISSING", ShowcaseRunFilmHero.fuel(level, at), ShowcaseRunFilmWing.report(level, at));
	}

	private static String riding(ServerLevel level, BlockPos pos) {
		StringBuilder riding = new StringBuilder();
		if (level.getBlockEntity(pos) instanceof BeltBlockEntity part && part.getControllerBE() != null && part.getControllerBE()
			.getInventory() != null)
			for (TransportedItemStack item : part.getControllerBE()
				.getInventory()
				.getTransportedItems())
				riding.append(String.format(Locale.ROOT, "%s at %.1f, ", item.stack, item.beltPosition));
		return riding.isEmpty() ? "nothing, " : riding.toString();
	}
}
