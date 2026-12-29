package com.createengines.client;

import static com.createengines.client.ShowcaseRun.CY;
import static com.createengines.client.ShowcaseRun.CZ;
import static com.createengines.client.ShowcaseRun.axisX;
import static com.createengines.client.ShowcaseRun.set;
import static com.createengines.client.ShowcaseRunFilmYard.stairs;
import static com.createengines.client.ShowcaseRunWorks.axisState;

import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

import com.createengines.CreateEngines;
import com.createengines.content.tool.TimingToolItem;
import com.createengines.engine.topology.FiringPlanner;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CECasingBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.decoration.girder.GirderBlock;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.belt.item.BeltConnectorItem;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.content.kinetics.chainDrive.ChainDriveBlock;
import com.simibubi.create.content.kinetics.speedController.SpeedControllerBlockEntity;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;

/**
 * The works the film's hero drives: one line shaft at the crank's own height runs west through three presses to the ore crusher.
 * Raw iron falls into the crusher at the far end, rides the conveyor back towards the engine through a fan's fire and a kiln,
 * under the presses, and leaves by a second belt for the dock, where a train takes it away ({@link ShowcaseRunFilmTrain}). The shaft changes height or side
 * only in encased chain drives; the belts carry goods and nothing else. Nothing here is turned by a Creative Motor but the
 * starter, and the works are engaged by a clutch, so they can stand still until the engine runs. Part of {@link ShowcaseRunFilm}.
 *
 * <p>All positions are from the engine's corner. The crank is along x at {@code CY}, {@code CZ}; the works go west from it.
 */
final class ShowcaseRunFilmWorks {

	private static final BlockPos CLUTCH = new BlockPos(0, CY, CZ);
	/** The chain case at the engine's front: from the output belt at its foot, past the line shaft, to the fuel pump at its top. */
	private static final int CASE = -1;
	private static final int CASE_TOP = CY + 4;

	private static final int[] PRESSES = {-6, -7, -8};

	/** The conveyor, from the fan at its west end to the output belt that crosses its east end. */
	private static final int BELT_Y = 1;
	private static final int BELT_WEST = -20;
	private static final int BELT_EAST = -3;
	/** Slow enough for a batch to be smelted between the crusher and the first press. Negative goes east. */
	private static final int BELT_RPM = -16;

	static final int CRUSHER = -16;
	private static final int BURNER = CRUSHER - 1;
	private static final int FAN = CRUSHER - 2;
	private static final int KILN_WEST = -13;
	private static final int KILN_EAST = -11;
	private static final BlockPos STOCK = new BlockPos(CRUSHER, CY + 3, CZ);

	/** The output belt runs out of the hall to the dock, and ends at a funnel into {@link #HATCH}. */
	static final int OUTPUT = CASE - 1;
	static final int OUTPUT_END = CZ + 6;
	/** What the plate goes into: the dock's side of the train's hatch, or a crate when no train can come. */
	static final BlockPos HATCH = new BlockPos(OUTPUT, BELT_Y + 1, OUTPUT_END + 1);

	/**
	 * How much ore goes in at once, and how often in seconds. A fan needs four times as long for a full stack as for these, and
	 * the presses take them one by one, about fifty ticks each: more would pass through the kiln raw or queue in its fire.
	 */
	private static final int BATCH = 4;
	private static final int BATCH_SECONDS = 11;

	private ShowcaseRunFilmWorks() {
	}

	static void build(ServerLevel level, ServerPlayer player, BlockPos at) {
		player.getInventory()
			.add(new ItemStack(CEBlocks.CAM_LOBE.get(), 64));
		player.getInventory()
			.add(new ItemStack(CEBlocks.CAMSHAFT.get(), 64));
		ShowcaseRun.TANKS.clear();
		ShowcaseRunFilmHero.build(level, player, at);
		ShowcaseRunFilmYard.kiln(level, at, KILN_WEST, KILN_EAST);
		lineShaft(level, at);
		presses(level, at);
		conveyor(level, at);
		crusher(level, at);
		output(level, at);
		ShowcaseRunFilmYard.dress(level, at);
		if (!ShowcaseRunFilm.hall)
			return;
		ShowcaseRunFilmRails.build(level, at);
		ShowcaseRunFilmTrain.build(level, player, at);
		ShowcaseRunFilmTrain.yard(level, at);
	}

	static void time(ServerLevel level, BlockPos at) {
		TimingToolItem.apply(level, at.offset(1, CY, CZ), FiringPlanner.Style.SMOOTH);
	}

	/** Lets the starter go. Its Creative Motor is only for the harness, so it is taken out of the picture with it. */
	static void releaseStarter(ServerLevel level, BlockPos at) {
		level.removeBlock(at.offset(0, CY - 1, CZ), false);
		set(level, at, 1, CY - 2, CZ, CECasingBlocks.ENGINE_CASING.getDefaultState());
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

	/** A row of encased chain drives between two cells above or beside each other, which turns shafts along x at any of them. */
	static void chain(ServerLevel level, BlockPos at, BlockPos one, BlockPos other) {
		boolean upright = one.getZ() == other.getZ();
		int from = upright ? Math.min(one.getY(), other.getY()) : Math.min(one.getZ(), other.getZ());
		int to = upright ? Math.max(one.getY(), other.getY()) : Math.max(one.getZ(), other.getZ());
		for (int i = from; i <= to; i++) {
			ChainDriveBlock.Part part = i == from ? ChainDriveBlock.Part.START : i == to ? ChainDriveBlock.Part.END : ChainDriveBlock.Part.MIDDLE;
			// The shape is given whole, so no neighbour may guess at it while the row is half laid
			level.setBlock(at.offset(one.getX(), upright ? i : one.getY(), upright ? one.getZ() : i),
				axisX(AllBlocks.ENCASED_CHAIN_DRIVE.getDefaultState()).setValue(ChainDriveBlock.PART, part)
					.setValue(ChainDriveBlock.CONNECTED_ALONG_FIRST_COORDINATE, upright), Block.UPDATE_ALL | Block.UPDATE_KNOWN_SHAPE);
		}
	}

	/** A belt between two shafts, which it lays first. */
	private static void belt(ServerLevel level, BlockPos at, BlockPos from, BlockPos to, Axis axis) {
		for (BlockPos end : new BlockPos[] {from, to})
			set(level, at, end.getX(), end.getY(), end.getZ(), axisState(AllBlocks.SHAFT.get(), axis));
		if (BeltConnectorItem.canConnect(level, at.offset(from), at.offset(to)))
			BeltConnectorItem.createBelts(level, at.offset(from), at.offset(to));
		else
			CreateEngines.LOGGER.error("Film: no belt will go from {} to {}", from, to);
	}

	/** The crank's near end through a clutch with a lever on it and the chain case, and west as one straight shaft. */
	private static void lineShaft(ServerLevel level, BlockPos at) {
		set(level, at, CLUTCH.getX(), CY, CZ, axisX(AllBlocks.CLUTCH.getDefaultState()));
		set(level, at, CLUTCH.getX(), CY + 1, CZ, Blocks.LEVER.defaultBlockState()
			.setValue(LeverBlock.FACE, AttachFace.FLOOR)
			.setValue(LeverBlock.FACING, Direction.EAST)
			.setValue(LeverBlock.POWERED, true));
		chain(level, at, new BlockPos(CASE, BELT_Y, CZ), new BlockPos(CASE, CASE_TOP, CZ));
		for (int x = CASE - 1; x > CRUSHER + 2; x--)
			set(level, at, x, CY, CZ, shaft());
		// The two dials the miller reads, on the line itself before the presses
		set(level, at, CASE - 2, CY, CZ, ShowcaseRunFilmHero.dial(AllBlocks.SPEEDOMETER.getDefaultState()));
		set(level, at, CASE - 3, CY, CZ, ShowcaseRunFilmHero.dial(AllBlocks.STRESSOMETER.getDefaultState()));
	}

	/** The works stand still until the lever is thrown: the clutch lets go of the line while it has a signal. */
	static void engageClutch(ServerLevel level, BlockPos at) {
		BlockPos lever = at.offset(CLUTCH)
			.above();
		BlockState state = level.getBlockState(lever);
		if (state.is(Blocks.LEVER)) {
			level.setBlock(lever, state.setValue(LeverBlock.POWERED, false), Block.UPDATE_ALL);
			level.updateNeighborsAt(lever.below(), Blocks.LEVER);
		} else
			CreateEngines.LOGGER.error("Film: the clutch has no lever, but {}", state);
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

	/**
	 * The conveyor, from under the crusher through the kiln and under the presses. A fan at its west end blows a Blaze Burner's fire
	 * along it, no faster than the line: its fire burns up what it cannot smelt, so it must die out before the first press, or the
	 * plate is gone by the belt's end. A Rotation Speed Controller at the foot of a chain drive holds the belt itself to a walk.
	 */
	private static void conveyor(ServerLevel level, BlockPos at) {
		int side = CZ + 1;
		belt(level, at, new BlockPos(BELT_WEST, BELT_Y, CZ), new BlockPos(BELT_EAST, BELT_Y, CZ), Axis.Z);
		for (int x : new int[] {-19, -14, -10, -4})
			set(level, at, x, 0, CZ, girder());

		set(level, at, FAN, BELT_Y + 1, CZ, AllBlocks.ENCASED_FAN.getDefaultState()
			.setValue(BlockStateProperties.FACING, Direction.EAST));
		set(level, at, BURNER, BELT_Y + 1, CZ, AllBlocks.BLAZE_BURNER.getDefaultState()
			.setValue(BlazeBurnerBlock.HEAT_LEVEL, BlazeBurnerBlock.HeatLevel.KINDLED));
		// Without fuel it dies down on its first tick, and a fan through a smouldering burner smokes instead of smelting
		if (level.getBlockEntity(at.offset(BURNER, BELT_Y + 1, CZ)) instanceof BlazeBurnerBlockEntity burner)
			burner.isCreative = true;

		// One crusher shaft turns the fan through two chain drives, down and then across
		chain(level, at, new BlockPos(FAN, CY - 1, CZ - 1), new BlockPos(FAN, CY, CZ - 1));
		chain(level, at, new BlockPos(FAN - 1, CY - 1, CZ - 1), new BlockPos(FAN - 1, CY - 1, CZ));
		// The other goes on west to a chain drive down to the controller
		int down = BELT_WEST - 2;
		for (int x = FAN; x > down; x--)
			set(level, at, x, CY, side, shaft());
		chain(level, at, new BlockPos(down, 0, side), new BlockPos(down, CY, side));
		set(level, at, down + 1, 0, side, shaft());
		set(level, at, BELT_WEST, 0, side, AllBlocks.ROTATION_SPEED_CONTROLLER.getDefaultState()
			.setValue(BlockStateProperties.HORIZONTAL_AXIS, Axis.X));
		if (level.getBlockEntity(at.offset(BELT_WEST, 0, side)) instanceof SpeedControllerBlockEntity controller)
			controller.targetSpeed.setValue(BELT_RPM);
		set(level, at, BELT_WEST, BELT_Y, side, axisState(AllBlocks.LARGE_COGWHEEL.get(), Axis.Z));
	}

	/**
	 * Two crushing wheels on stone bearings under a timber ore bunker. The wheels turn against each other: a pair of cogwheels
	 * turns one backwards, a chain drive the other forwards.
	 */
	private static void crusher(ServerLevel level, BlockPos at) {
		int cogs = CRUSHER + 2;
		BlockState cog = axisX(AllBlocks.COGWHEEL.getDefaultState());
		set(level, at, cogs, CY, CZ, cog);
		set(level, at, cogs, CY, CZ + 1, cog);
		set(level, at, cogs - 1, CY, CZ + 1, shaft());
		chain(level, at, new BlockPos(cogs - 1, CY, CZ - 1), new BlockPos(cogs - 1, CY, CZ));
		for (int side : new int[] {-1, 1}) {
			set(level, at, CRUSHER, CY, CZ + side, axisX(AllBlocks.CRUSHING_WHEEL.getDefaultState()));
			set(level, at, BURNER, CY, CZ + side, axisX(AllBlocks.ANDESITE_ENCASED_SHAFT.getDefaultState()));
			column(level, at, BURNER, CZ + side, CY - 1, Blocks.POLISHED_ANDESITE.defaultBlockState());
			set(level, at, BURNER, 0, CZ + 2 * side, stairs(Blocks.POLISHED_ANDESITE_STAIRS, side < 0 ? Direction.SOUTH : Direction.NORTH, false));
			// The bunker hangs from the portal over it, so nothing stands in front of the wheels
			for (int y = STOCK.getY() + 1; y < ShowcaseRunFilmHall.BEAM; y++)
				set(level, at, CRUSHER, y, CZ + 2 * side, Blocks.CHAIN.defaultBlockState());
			Direction in = side < 0 ? Direction.SOUTH : Direction.NORTH;
			for (int x = CRUSHER - 1; x <= CRUSHER + 1; x++) {
				set(level, at, x, STOCK.getY(), CZ + side, stairs(Blocks.SPRUCE_STAIRS, in, true));
				set(level, at, x, STOCK.getY(), CZ + 2 * side, Blocks.SPRUCE_SLAB.defaultBlockState());
			}
			for (int x : new int[] {CRUSHER, CRUSHER + side})
				set(level, at, x, STOCK.getY() + 1, CZ + side, Blocks.RAW_IRON_BLOCK.defaultBlockState());
		}
		for (int end : new int[] {-1, 1})
			set(level, at, CRUSHER + end, STOCK.getY(), CZ, stairs(Blocks.SPRUCE_STAIRS, end < 0 ? Direction.EAST : Direction.WEST, true));
		set(level, at, STOCK.getX(), STOCK.getY(), STOCK.getZ(), Blocks.BARREL.defaultBlockState());
		set(level, at, STOCK.getX(), STOCK.getY() - 1, STOCK.getZ(), AllBlocks.CHUTE.getDefaultState());
	}

	/** The belt that takes the plate across the yard to the dock, turned by the foot of the engine's chain case. */
	private static void output(ServerLevel level, BlockPos at) {
		belt(level, at, new BlockPos(OUTPUT, BELT_Y, CZ), new BlockPos(OUTPUT, BELT_Y, OUTPUT_END), Axis.X);
		for (int z = CZ + 2; z < OUTPUT_END - 1; z += 2)
			set(level, at, OUTPUT, 0, z, girder());
		set(level, at, HATCH.getX(), HATCH.getY() - 1, HATCH.getZ(), AllBlocks.BRASS_CASING.getDefaultState());
		if (!ShowcaseRunFilm.hall || !ShowcaseRunFilmTrain.hatch(level, at.offset(HATCH), Direction.SOUTH))
			set(level, at, HATCH.getX(), HATCH.getY(), HATCH.getZ(), Blocks.BARREL.defaultBlockState());
		set(level, at, OUTPUT, BELT_Y + 1, OUTPUT_END, AllBlocks.BRASS_BELT_FUNNEL.getDefaultState()
			.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
	}

	/** Every second: a little more ore drops into the crusher, and the fuel tank is kept topped up. */
	static void work(ServerLevel level, BlockPos at) {
		ShowcaseRunFilmHero.stock(level, at);
		// None before the lever is thrown: a heap that waited on still wheels would go through the kiln too thick to melt
		if (!(level.getBlockEntity(at.offset(CRUSHER, CY, CZ + 1)) instanceof KineticBlockEntity wheel) || wheel.getSpeed() == 0)
			return;
		if (level.getGameTime() / 20 % BATCH_SECONDS == 0 && level.getBlockEntity(at.offset(STOCK)) instanceof Container barrel
			&& barrel.isEmpty())
			barrel.setItem(0, new ItemStack(Items.RAW_IRON, BATCH));
	}

	/** How fast each part of the works turns and where the goods are, so a still of a stopped machine is explained. */
	static void report(ServerLevel level, BlockPos at) {
		Map<String, BlockPos> parts = new TreeMap<>(Map.of("crank", new BlockPos(1, CY, CZ), "line", new BlockPos(-4, CY, CZ), "pump",
			new BlockPos(1, CY + 3, CZ), "press", new BlockPos(PRESSES[2], CY, CZ), "conveyor", new BlockPos(BELT_EAST, BELT_Y, CZ), "crusher+",
			new BlockPos(CRUSHER, CY, CZ + 1), "crusher-", new BlockPos(CRUSHER, CY, CZ - 1), "fan", new BlockPos(FAN, BELT_Y + 1, CZ),
			"output", new BlockPos(OUTPUT, BELT_Y, OUTPUT_END)));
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
		CreateEngines.LOGGER.info("Film works: {}in the crate {}, dropped {}, on the conveyor: {}on the output belt: {}", speeds, made, lost,
			riding(level, at.offset(BELT_EAST, BELT_Y, CZ)), riding(level, at.offset(OUTPUT, BELT_Y, OUTPUT_END)));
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
