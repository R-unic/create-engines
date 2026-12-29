package com.createengines.client;

import static com.createengines.client.ShowcaseRun.CY;
import static com.createengines.client.ShowcaseRun.CZ;
import static com.createengines.client.ShowcaseRun.axisX;
import static com.createengines.client.ShowcaseRun.set;
import static com.createengines.client.ShowcaseRunFilmYard.shaped;
import static com.createengines.client.ShowcaseRunFilmYard.stairs;
import static com.createengines.client.ShowcaseRunWorks.axisState;

import com.createengines.content.CasingPaint;
import com.createengines.content.Encasing;
import com.createengines.content.EngineCasingBlock;
import com.createengines.content.PaintedBlockEntity;
import com.createengines.content.airflow.PortOpeningBlock;
import com.createengines.content.governor.GovernorBlockEntity;
import com.createengines.content.radiator.RadiatorBlockEntity;
import com.createengines.content.sump.SumpBlockEntity;
import com.createengines.content.tool.BankBuilderItem;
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
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * The film's hero: a red precision diesel inline six with a variable turbo and an intercooler, on a dark plinth, with a tall
 * stack, a great flywheel, a governor, and a tank whose pump feeds a rail over the heads. Part of {@link ShowcaseRunFilm}.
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

	private ShowcaseRunFilmHero() {
	}

	static void build(ServerLevel level, ServerPlayer player, BlockPos at) {
		ShowcaseRunBuild.bank(level, player, at, BankBuilderItem.Layout.INLINE, THROWS,
			new ShowcaseRun.Kit(ShowcaseRun.Fuel.DIESEL, 1, true, 0, false, true, false), ShowcaseRunBuild.STAGE_ALL, true);
		plinth(level, at);
		bed(level, at);
		stack(level, at);
		flywheel(level, at);
		fittings(level, at);
		lights(level, at);
		ShowcaseRunWorks.rainCaps(level, at);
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
			held.target.setValue(rpm);
	}

	/** The engine's red: its cylinders, the bed plate it stands on and the pillars that carry the crank. The throws stay open. */
	private static void bed(ServerLevel level, BlockPos at) {
		for (int x = 2; x <= THROWS + 1; x++) {
			paintBarrel(level, at.offset(x, CY + 1, CZ));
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

	/** Oil, water, the governor on the far journal, and the fuel tank with its pump and rail. */
	private static void fittings(ServerLevel level, BlockPos at) {
		sump(level, at.offset(1, CY, CZ - 1));
		// Iron legs from the bed plate to the pan and the radiators
		BlockState leg = AllBlocks.METAL_GIRDER.get()
			.defaultBlockState();
		for (int[] foot : new int[][] {{1, 1}, {1, 2}, {3, 2}, {5, 2}})
			set(level, at, foot[0], foot[1], CZ - 1, leg);
		for (int x : new int[] {3, 5})
			radiator(level, at.offset(x, CY, CZ - 1));
		governor(level, at.offset(THROWS + 2, CY + 1, CZ), RPM);

		for (int x = TANK.getX(); x <= TANK.getX() + 1; x++)
			for (int z = TANK.getZ(); z <= TANK.getZ() + 1; z++) {
				set(level, at, x, 0, z, Blocks.DEEPSLATE_BRICKS.defaultBlockState());
				ShowcaseRunWorks.tank(level, at, x, TANK.getY(), z, TANK_HEIGHT);
			}
		// The pump turns with the works, by one cogwheel off the top of the chain case. Pipes from the tank to its back, and from its
		// front along the heads, which take their fuel from above
		int rail = CY + 3;
		set(level, at, 0, rail + 1, CZ, axisX(AllBlocks.SHAFT.getDefaultState()));
		set(level, at, 1, rail + 1, CZ, axisState(AllBlocks.COGWHEEL.get(), Axis.X));
		ShowcaseRunWorks.pump(level, at, 1, rail, CZ, Direction.EAST);
		int[][] cells = new int[THROWS + 1 + TANK.getZ() - CZ + 1][];
		int next = 0;
		for (int x = 2; x <= THROWS + 1; x++)
			cells[next++] = new int[] {x, rail, CZ};
		for (int z = CZ; z <= TANK.getZ(); z++)
			cells[next++] = new int[] {0, rail, z};
		cells[next] = new int[] {0, rail - 1, TANK.getZ()};
		ShowcaseRunWorks.pipes(level, at, cells);
		stock(level, at);
	}

	static void stock(ServerLevel level, BlockPos at) {
		ShowcaseRunWorks.stockTank(level, at.offset(TANK), new FluidStack(CEFluids.DIESEL.get()
			.getSource(), 8000));
	}
}
