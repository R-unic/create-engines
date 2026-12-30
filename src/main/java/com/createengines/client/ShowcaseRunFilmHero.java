package com.createengines.client;

import static com.createengines.client.ShowcaseRun.CY;
import static com.createengines.client.ShowcaseRun.CZ;
import static com.createengines.client.ShowcaseRun.axisX;
import static com.createengines.client.ShowcaseRun.set;
import static com.createengines.client.ShowcaseRunFilmYard.shaped;
import static com.createengines.client.ShowcaseRunFilmYard.stairs;
import static com.createengines.client.ShowcaseRunWorks.axisState;

import java.util.ArrayList;
import java.util.List;

import com.createengines.CreateEngines;
import com.createengines.content.CasingPaint;
import com.createengines.content.Encasing;
import com.createengines.content.EngineCasingBlock;
import com.createengines.content.PaintedBlockEntity;
import com.createengines.content.airflow.PortOpeningBlock;
import com.createengines.content.governor.GovernorBlockEntity;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.createengines.content.radiator.RadiatorBlockEntity;
import com.createengines.content.sump.SumpBlockEntity;
import com.createengines.content.tool.BankBuilderItem;
import com.createengines.engine.EngineController;
import com.createengines.engine.WearKeeper;
import com.createengines.engine.sim.Tuning;
import com.createengines.registry.CESounds;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CECasingBlocks;
import com.createengines.registry.CEFluids;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.DirectionalAxisKineticBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * The film's hero: a red precision diesel inline six with a variable turbo and an intercooler, on a dark plinth, with a tall
 * stack, a great flywheel, a governor, and a fuel tank. {@link ShowcaseRunFilmWater}'s wheel turns the tank's pump and the starter. Part of {@link ShowcaseRunFilm}.
 */
final class ShowcaseRunFilmHero {

	static final int THROWS = 6;
	/** The speed the governor holds: slow enough to see every throw, fast enough for the works. */
	static final int RPM = 96;
	/** The turbo's cell, on the east end of the exhaust row. */
	private static final BlockPos TURBO = new BlockPos(THROWS + 2, CY + 2, CZ + 1);
	private static final int STACK = 4;
	/** The fuel tank's lowest corner, and the cell its pipe leaves it by. */
	private static final BlockPos TANK = new BlockPos(0, 1, CZ + 5);
	private static final int TANK_HEIGHT = 4;
	/** The height the pump is at: over the tank's outlet, so that its own outlet is over the tank. */
	static final int PUMP = 4;
	/** Three quarters of what it holds. */
	private static final int FUEL = 96000;

	private ShowcaseRunFilmHero() {
	}

	static void build(ServerLevel level, ServerPlayer player, BlockPos at) {
		ShowcaseRunBuild.bank(level, player, at, BankBuilderItem.Layout.INLINE, THROWS,
			new ShowcaseRun.Kit(ShowcaseRun.Fuel.DIESEL, 1, true, 0, false, true, false), ShowcaseRunBuild.STAGE_STRUCTURE | ShowcaseRunBuild.STAGE_BANK
				| ShowcaseRunBuild.STAGE_FITTINGS, true);
		// The harness keeps the heads of its other engines in fuel; this one has a tank of its own
		ShowcaseRun.TANKS.clear();
		intakeOnTop(level, at);
		plinth(level, at);
		bed(level, at);
		stack(level, at);
		flywheel(level, at);
		fittings(level, at);
		lights(level, at);
		ShowcaseRunWorks.rainCaps(level, at);
	}

	/**
	 * Takes the intake pipe from beside the heads to on top of them. On the cam's side it stood where the pushrods and rockers
	 * go, so none were there to see. The air still comes off the intercooler at the east end, and climbs to the row from there.
	 */
	private static void intakeOnTop(ServerLevel level, BlockPos at) {
		for (int x = 2; x <= THROWS + 1; x++)
			level.setBlock(at.offset(x, CY + 2, CZ - 1), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		List<BlockPos> row = new ArrayList<>();
		row.add(at.offset(THROWS + 2, CY + 2, CZ - 1));
		row.add(at.offset(THROWS + 2, CY + 3, CZ - 1));
		for (int x = THROWS + 2; x >= 2; x--)
			row.add(at.offset(x, CY + 3, CZ));
		// Twice over: a pipe joins what is there when it is laid, so the second round joins each to the next
		for (int round = 0; round < 2; round++)
			for (BlockPos pos : row)
				ShowcaseRunBuild.pipe(level, pos, CEBlocks.INTAKE_MANIFOLD.get());
	}

	/** Dark slate, so the red and the copper stand out from it: a tiled top with a copper line let into it, and a step all round. */
	private static void plinth(ServerLevel level, BlockPos at) {
		for (int x = -1; x <= 15; x++)
			for (int z = CZ - 3; z <= CZ + 3; z++) {
				int in = Math.min(Math.min(x + 1, 15 - x), 3 - Math.abs(z - CZ));
				Block tile = in == 0 ? Blocks.DEEPSLATE_BRICKS : in == 1 ? Blocks.WAXED_CUT_COPPER
					: (x + z) % 2 == 0 ? Blocks.DEEPSLATE_TILES : Blocks.POLISHED_DEEPSLATE;
				set(level, at, x, 0, z, tile.defaultBlockState());
			}
		for (int x = -1; x <= 15; x++) {
			set(level, at, x, 0, CZ - 4, stairs(Blocks.DEEPSLATE_BRICK_STAIRS, Direction.SOUTH, false));
			set(level, at, x, 0, CZ + 4, stairs(Blocks.DEEPSLATE_BRICK_STAIRS, Direction.NORTH, false));
		}
		for (int z = CZ - 4; z <= CZ + 4; z++)
			shaped(level, at.offset(16, 0, z), stairs(Blocks.DEEPSLATE_BRICK_STAIRS, Direction.WEST, false));
	}

	static BlockState red(Block casing) {
		return casing.defaultBlockState()
			.setValue(EngineCasingBlock.PAINT, CasingPaint.RED);
	}

	static void paintBarrel(ServerLevel level, BlockPos barrel) {
		BlockState state = level.getBlockState(barrel);
		if (state.hasProperty(Encasing.ENCASED))
			level.setBlock(barrel, state.setValue(Encasing.ENCASED, true), Block.UPDATE_ALL);
		if (level.getBlockEntity(barrel) instanceof PaintedBlockEntity painted)
			painted.setCasingPaint(CasingPaint.RED);
	}

	static void sump(ServerLevel level, BlockPos pan) {
		level.setBlock(pan, CEBlocks.SUMP.getDefaultState(), Block.UPDATE_ALL);
		if (level.getBlockEntity(pan) instanceof SumpBlockEntity sump)
			sump.tank()
				.fill(new FluidStack(CEFluids.ENGINE_OIL.get()
					.getSource(), 1000), IFluidHandler.FluidAction.EXECUTE);
	}

	static void radiator(ServerLevel level, BlockPos cooler) {
		level.setBlock(cooler, CEBlocks.RADIATOR.getDefaultState(), Block.UPDATE_ALL);
		if (level.getBlockEntity(cooler) instanceof RadiatorBlockEntity radiator)
			radiator.tank()
				.fill(new FluidStack(CEFluids.COOLANT.get()
					.getSource(), 1000), IFluidHandler.FluidAction.EXECUTE);
	}

	static void governor(ServerLevel level, BlockPos pos, int rpm) {
		level.setBlock(pos, CEBlocks.GOVERNOR.getDefaultState(), Block.UPDATE_ALL);
		if (level.getBlockEntity(pos) instanceof GovernorBlockEntity held)
			held.target.setValue(shaftRpm(rpm));
	}

	/**
	 * What a governor's dial reads for an engine to turn at {@code rpm}. A dial is in shaft speed, which the take's speed scale
	 * (tools/trailer/film_take.py) turns up: the engines run as the set was designed, and their shafts and their sound faster.
	 */
	private static int shaftRpm(int rpm) {
		return (int) Math.round(rpm * EngineController.speedScale());
	}

	/** Turns the hero's governor to another speed, as a hand does its dial. */
	static void turn(ServerLevel level, BlockPos at, int rpm) {
		if (level.getBlockEntity(at.offset(THROWS + 2, CY + 1, CZ)) instanceof GovernorBlockEntity held)
			held.target.setValue(shaftRpm(rpm));
		else
			CreateEngines.LOGGER.error("Film: the hero has no governor");
	}

	/**
	 * Blows the gasket of the head over that throw, as overdoing it does with the wear mode on: the head's own state, the
	 * bang and the smoke. Nothing else is left to chance.
	 */
	static void blow(ServerLevel level, BlockPos at, int x) {
		Tuning.wearMode = true;
		WearKeeper.roller = () -> 1.0;
		BlockPos pos = at.offset(x, CY + 2, CZ);
		if (!(level.getBlockEntity(pos) instanceof CylinderHeadBlockEntity head)) {
			CreateEngines.LOGGER.error("Film: the hero has no head over throw {}", x);
			return;
		}
		head.blow();
		ShowcaseRunWear.fail(level, pos, CESounds.GASKET_BLOW.get());
		CreateEngines.LOGGER.info("Film: blew a gasket (shows: {})", head.showsBlown());
	}

	/**
	 * The engine's red: the bed plate it stands on and the pillars that carry the crank. The throws stay open and the cylinders
	 * bare, so what moves is seen.
	 */
	private static void bed(ServerLevel level, BlockPos at) {
		for (int x = 2; x <= THROWS + 1; x++) {
			set(level, at, x, 1, CZ, red(CECasingBlocks.ENGINE_RIVETED_CASING.get()));
			for (int side : new int[] {-1, 1})
				set(level, at, x, 1, CZ + side, stairs(Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS, side < 0 ? Direction.SOUTH : Direction.NORTH,
					false));
		}
		for (int y = 1; y < CY; y++)
			set(level, at, THROWS + 2, y, CZ, red(CECasingBlocks.ENGINE_RIVETED_CASING.get()));
	}

	/** The exhaust goes up four blocks more before it opens, held to the engine by an iron arm. */
	private static void stack(ServerLevel level, BlockPos at) {
		BlockPos turbo = at.offset(TURBO);
		for (int i = 1; i <= STACK; i++)
			level.setBlock(turbo.above(i), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		level.setBlock(turbo.above(STACK + 1), CEBlocks.EXHAUST_OUTLET.getDefaultState()
			.setValue(PortOpeningBlock.FACING, Direction.UP), Block.UPDATE_ALL);
		level.setBlock(turbo.above(STACK), CEBlocks.MUFFLER.getDefaultState()
			.setValue(BlockStateProperties.AXIS, Axis.Y), Block.UPDATE_ALL);
		for (int i = STACK - 1; i >= 1; i--)
			ShowcaseRunBuild.pipe(level, turbo.above(i), CEBlocks.EXHAUST_MANIFOLD.get());
		for (int i = 1; i < STACK; i++)
			ShowcaseRunBuild.pipe(level, turbo.above(i), CEBlocks.EXHAUST_MANIFOLD.get());
	}

	/** A gauge standing on a shaft along x. */
	static BlockState dial(BlockState gauge) {
		return gauge.setValue(BlockStateProperties.FACING, Direction.UP)
			.setValue(DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE, true);
	}

	/** Create's big flywheel past the engine's own, on a bearing at the plinth's end, behind a brass rail on either side. */
	private static void flywheel(ServerLevel level, BlockPos at) {
		set(level, at, 12, CY, CZ, axisX(AllBlocks.SHAFT.getDefaultState()));
		set(level, at, 13, CY, CZ, axisX(AllBlocks.FLYWHEEL.getDefaultState()));
		set(level, at, 14, CY, CZ, dial(AllBlocks.SPEEDOMETER.getDefaultState()));
		set(level, at, 15, CY, CZ, axisX(AllBlocks.BRASS_ENCASED_SHAFT.getDefaultState()));
		for (int y = 1; y < CY; y++)
			set(level, at, 15, y, CZ, red(CECasingBlocks.ENGINE_RIVETED_CASING.get()));
		BlockState rail = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("create:brass_bars"))
			.defaultBlockState();
		for (int side : new int[] {-3, 3})
			for (int x = 10; x <= 14; x++)
				shaped(level, at.offset(x, 1, CZ + side), rail);
	}

	/** Lanterns on the plinth, so the engine is lit after dark. */
	private static void lights(ServerLevel level, BlockPos at) {
		for (int x : new int[] {2, 9, 15})
			for (int z : new int[] {CZ - 3, CZ + 3})
				if (x != 2 || z > CZ) {
					set(level, at, x, 1, z, Blocks.POLISHED_DEEPSLATE_WALL.defaultBlockState());
					set(level, at, x, 2, z, Blocks.LANTERN.defaultBlockState());
				}
		// A film set's fill light: unseen, and only noticed after dark
		for (int x : new int[] {4, 7, 11})
			for (int z : new int[] {CZ - 3, CZ + 3})
				set(level, at, x, 4, z, Blocks.LIGHT.defaultBlockState()
					.setValue(BlockStateProperties.LEVEL, 11));
	}

	/** The oil pan under the throws, water, the governor on the far journal, and the fuel tank with its pump and pipe. */
	private static void fittings(ServerLevel level, BlockPos at) {
		// A sump under each throw, together the engine's oil pan, its oil showing in their side windows
		for (int x = 2; x <= THROWS + 1; x++)
			sump(level, at.offset(x, CY - 1, CZ));
		// Iron legs from the bed plate to the radiators
		BlockState leg = AllBlocks.METAL_GIRDER.get()
			.defaultBlockState();
		for (int x : new int[] {3, 5})
			set(level, at, x, CY - 1, CZ - 1, leg);
		for (int x : new int[] {3, 5})
			radiator(level, at.offset(x, CY, CZ - 1));
		governor(level, at.offset(THROWS + 2, CY + 1, CZ), RPM);

		for (int x = TANK.getX(); x <= TANK.getX() + 1; x++)
			for (int z = TANK.getZ(); z <= TANK.getZ() + 1; z++) {
				set(level, at, x, 0, z, Blocks.DEEPSLATE_BRICKS.defaultBlockState());
				ShowcaseRunWorks.tank(level, at, x, TANK.getY(), z, TANK_HEIGHT);
			}
		set(level, at, 0, CY, CZ, axisX(AllBlocks.BRASS_ENCASED_SHAFT.getDefaultState()));
		// The pump stands beside the tank, on the water wheel's shaft: a crank that is being started has no power to give one, so it
		// could never draw its own first fuel. A riser goes from there into the end of the first head: the heads of one crank
		// share their fuel
		int rail = CY + 2;
		int riser = TANK.getZ() - 1;
		set(level, at, 1, PUMP, riser, axisState(AllBlocks.COGWHEEL.get(), Axis.Y));
		ShowcaseRunWorks.pump(level, at, 0, PUMP, riser, Direction.UP);
		List<int[]> cells = new ArrayList<>();
		cells.add(new int[] {0, PUMP - 1, riser});
		for (int y = PUMP + 1; y < rail; y++)
			cells.add(new int[] {0, y, riser});
		for (int z = riser; z >= CZ; z--)
			cells.add(new int[] {0, rail, z});
		cells.add(new int[] {1, rail, CZ});
		ShowcaseRunWorks.pipes(level, at, cells.toArray(int[][]::new));
		// Filled once, and nothing after: what burns has come through the pump
		ShowcaseRunWorks.stockTank(level, at.offset(TANK), new FluidStack(CEFluids.DIESEL.get()
			.getSource(), FUEL));
	}

	/** What is left in the tank and in the heads, in millibuckets. */
	static String fuel(ServerLevel level, BlockPos at) {
		StringBuilder heads = new StringBuilder();
		for (int x = 2; x <= THROWS + 1; x++)
			if (level.getBlockEntity(at.offset(x, CY + 2, CZ)) instanceof CylinderHeadBlockEntity head)
				heads.append(' ')
					.append(head.tank()
						.getFluidAmount());
		var tank = level.getCapability(Capabilities.FluidHandler.BLOCK, at.offset(TANK), Direction.UP);
		return "tank " + (tank == null ? "MISSING" : tank.getFluidInTank(0)
			.getAmount()) + ", heads" + heads;
	}
}
