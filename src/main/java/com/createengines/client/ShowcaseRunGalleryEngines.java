package com.createengines.client;

import static com.createengines.client.ShowcaseRun.CY;
import static com.createengines.client.ShowcaseRun.CZ;

import com.createengines.client.ShowcaseRun.Fuel;
import com.createengines.client.ShowcaseRun.Kit;
import com.createengines.content.CasingPaint;
import com.createengines.content.EngineCasingBlock;
import com.createengines.content.airflow.PortOpeningBlock;
import com.createengines.content.cylinder.CylinderBlock;
import com.createengines.content.governor.GovernorBlockEntity;
import com.createengines.content.head.CylinderHeadBlock;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.createengines.content.tool.BankBuilderItem.Layout;
import com.createengines.gametest.TestEngine;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CECasingBlocks;
import com.createengines.registry.CEFluids;
import com.simibubi.create.AllBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * The gallery's engines, on beds instead of in the air: a plinth, a painted bed plate, an oil pan under the throws, and a tank whose
 * pump feeds the heads. What turns the starters, pumps and blowers comes up through the floor on a shaft, so no Creative Motor is
 * seen. The engines themselves are {@link ShowcaseRunBuild}'s. Part of {@link ShowcaseRunGallery}.
 */
final class ShowcaseRunGalleryEngines {

	/** What a plinth is laid in: its rim, the course inside it, the two stones of its floor, and the stairs round it; and the bed plate's paint. */
	record Plinth(Block rim, Block line, Block one, Block other, Block stairs, CasingPaint paint) {
	}

	private ShowcaseRunGalleryEngines() {
	}

	/** The plinth under a stretch of floor, and a step all round it. */
	static void plinth(ShowcaseRunGalleryBrush brush, int x0, int x1, int z0, int z1, Plinth of) {
		for (int x = x0; x <= x1; x++)
			for (int z = z0; z <= z1; z++) {
				int in = Math.min(Math.min(x - x0, x1 - x), Math.min(z - z0, z1 - z));
				brush.set(x, 0, z, in == 0 ? of.rim() : in == 1 ? of.line() : brush.random.nextInt(3) > 0 ? of.one() : of.other());
			}
		for (int round = 0; round < 2; round++) {
			for (int x = x0 - 1; x <= x1 + 1; x++) {
				brush.stairs(x, 0, z0 - 1, of.stairs(), Direction.SOUTH);
				brush.stairs(x, 0, z1 + 1, of.stairs(), Direction.NORTH);
			}
			for (int z = z0; z <= z1; z++) {
				brush.stairs(x0 - 1, 0, z, of.stairs(), Direction.EAST);
				brush.stairs(x1 + 1, 0, z, of.stairs(), Direction.WEST);
			}
		}
	}

	static BlockState casing(Plinth of) {
		return CECasingBlocks.ENGINE_RIVETED_CASING.getDefaultState()
			.setValue(EngineCasingBlock.PAINT, of.paint());
	}

	/** A shaft up through the floor to just under {@code top}, turned from below. */
	static void riser(ShowcaseRunGalleryBrush brush, int x, int top, int z, int rpm) {
		for (int y = 1; y < top; y++)
			brush.raw(x, y, z, ShowcaseRunWorks.axisState(AllBlocks.SHAFT.get(), Axis.Y));
		brush.raw(x, 0, z, ShowcaseRunWorks.axisState(AllBlocks.ANDESITE_ENCASED_SHAFT.get(), Axis.Y));
		ShowcaseRunBuild.motor(brush.level, brush.pos(x, -1, z), Direction.UP, rpm);
	}

	/** A bank engine of {@link ShowcaseRunBuild#bank}, bored to {@code side}, on its plinth. */
	static void banked(ShowcaseRunGalleryBrush brush, ServerPlayer player, Layout layout, int count, Kit kit, Direction side, boolean precision,
		Plinth of) {
		int last = count + 1;
		int before = ShowcaseRun.TANKS.size();
		boolean flat = side.getAxis()
			.isHorizontal();
		ShowcaseRunBuild.bank(brush.level, player, brush.at, layout, count, kit, ShowcaseRunBuild.STAGE_ALL, precision, side);
		// A blown charge is too lean for the default shot
		if (kit.blowers() > 0)
			ShowcaseRun.TANKS.subList(before, ShowcaseRun.TANKS.size())
				.forEach(tank -> {
					if (brush.level.getBlockEntity(tank.pos()) instanceof CylinderHeadBlockEntity head)
						head.metering.setValue(CylinderHeadBlockEntity.MAX_METERING);
				});
		plinth(brush, -1, last + 5, CZ - 3, CZ + 3, of);
		BlockState casing = casing(of);
		for (int x = 2; x <= last; x++) {
			brush.set(x, 1, CZ, casing);
			brush.stairs(x, 1, CZ - 1, of.stairs(), Direction.SOUTH);
			brush.stairs(x, 1, CZ + 1, of.stairs(), Direction.NORTH);
			ShowcaseRunFilmHero.sump(brush.level, brush.pos(x, CY - 1, CZ));
		}
		brush.set(last + 1, 1, CZ, of.rim());
		if (!kit.instruments())
			brush.set(last + 1, 2, CZ, of.rim());
		if (flat)
			for (int x : new int[] {2, last})
				for (int z : new int[] {CZ - 2, CZ + 2})
					brush.set(x, 1, z, AllBlocks.METAL_GIRDER.get());
		riser(brush, 1, CY - 1, CZ, TestEngine.MOTOR_RPM);
		for (int z : flat ? new int[] {CZ - 2, CZ + 2} : new int[] {CZ - 2})
			if (kit.blowers() > 0) {
				brush.raw(0, CY + 2, z, ShowcaseRunWorks.axisState(AllBlocks.GEARBOX.get(), Axis.Z));
				riser(brush, 0, CY + 2, z, kit.blowers() == 2 ? 64 : 96);
			}
		fuel(brush, kit.fuel(), layout == Layout.VEE ? new int[][] {{0, 4, 9}, {0, 5, 9}, {0, 5, 8}, {0, 5, 7}, {0, 5, 6}, {1, 5, 6}}
			: flat ? new int[][] {{0, 4, 9}, {1, 4, 9}, {2, 4, 9}, {2, 3, 9}, {2, 3, 8}}
				: new int[][] {{0, 4, 9}, {0, 5, 9}, {0, 5, 8}, {0, 5, 7}, {0, 5, 6}, {0, 5, 5}, {1, 5, 5}});
	}

	/** The tank behind the engine's near end, its pump, and the pipe to the first head, which shares what it gets with the others. */
	private static void fuel(ShowcaseRunGalleryBrush brush, Fuel fuel, int[][] line) {
		for (int x = 0; x <= 1; x++)
			for (int z = 10; z <= 11; z++) {
				brush.set(x, 0, z, CECasingBlocks.ENGINE_CASING.get());
				ShowcaseRunWorks.tank(brush.level, brush.at, x, 1, z, 3);
			}
		brush.raw(1, 3, 9, ShowcaseRunWorks.axisState(AllBlocks.COGWHEEL.get(), Axis.Y));
		riser(brush, 1, 3, 9, 32);
		ShowcaseRunWorks.pump(brush.level, brush.at, 0, 3, 9, Direction.UP);
		int[][] cells = new int[line.length + 1][];
		cells[0] = new int[] {0, 2, 9};
		System.arraycopy(line, 0, cells, 1, line.length);
		ShowcaseRunWorks.pipes(brush.level, brush.at, cells);
		ShowcaseRunWorks.stockTank(brush.level, brush.pos(0, 1, 10), new FluidStack((fuel == Fuel.DIESEL ? CEFluids.DIESEL : CEFluids.GASOLINE).get()
			.getSource(), 72000));
	}

	/** The crude single, on a small plinth. */
	static void first(ShowcaseRunGalleryBrush brush, Plinth of) {
		ShowcaseRunBuild.firstEngine(brush.level, brush.at);
		small(brush, of);
		ShowcaseRunFilmHero.sump(brush.level, brush.pos(2, 1, 2));
		brush.set(3, 1, 2, of.rim());
	}

	/** The twin-rotor engine, on the same. */
	static void rotary(ShowcaseRunGalleryBrush brush, Plinth of) {
		ShowcaseRunBuild.rotary(brush.level, brush.at);
		small(brush, of);
		for (int x : new int[] {2, 3})
			brush.set(x, 1, 2, casing(of));
		brush.set(4, 1, 2, CECasingBlocks.ENGINE_LOUVRED_CASING.getDefaultState()
			.setValue(EngineCasingBlock.PAINT, of.paint()));
	}

	/** Two crank lines geared together by the cogs on their ends, run as one engine. */
	static void coupled(ShowcaseRunGalleryBrush brush, Plinth of) {
		TestEngine.build(brush.level, brush.at, false);
		TestEngine.addCoupledLine(brush.level, brush.at);
		ShowcaseRun.register(brush.at.offset(TestEngine.HEAD), Fuel.DIESEL);
		ShowcaseRun.register(brush.at.offset(TestEngine.HEAD_2), Fuel.DIESEL);
		small(brush, of);
		ShowcaseRunFilmHero.sump(brush.level, brush.pos(2, 1, 2));
		ShowcaseRunFilmHero.sump(brush.level, brush.pos(4, 1, 4));
		for (int[] under : new int[][] {{3, 2}, {1, 4}, {2, 4}, {3, 4}})
			brush.set(under[0], 1, under[1], of.rim());
	}

	/** A single whose air goes through a flow sensor, its cylinder metered to the full. */
	static void managed(ShowcaseRunGalleryBrush brush, Plinth of) {
		TestEngine.build(brush.level, brush.at, false);
		BlockPos intake = brush.at.offset(TestEngine.AIR_INTAKE);
		brush.raw(2, 4, 1, VisualSmokeTest.pipe(CEBlocks.MAF_SENSOR.get(), Direction.SOUTH, Direction.WEST));
		brush.level.setBlock(intake.west(), CEBlocks.AIR_INTAKE.getDefaultState()
			.setValue(PortOpeningBlock.FACING, Direction.WEST), Block.UPDATE_ALL);
		if (brush.level.getBlockEntity(brush.at.offset(TestEngine.HEAD)) instanceof CylinderHeadBlockEntity head)
			head.metering.setValue(CylinderHeadBlockEntity.MAX_METERING);
		ShowcaseRun.register(brush.at.offset(TestEngine.HEAD), Fuel.DIESEL);
		small(brush, of);
		ShowcaseRunFilmHero.sump(brush.level, brush.pos(2, 1, 2));
		brush.set(3, 1, 2, of.rim());
	}

	/** A single of precision parts, a governor on its crank holding it at 80 RPM. */
	static void precision(ShowcaseRunGalleryBrush brush, Plinth of) {
		TestEngine.build(brush.level, brush.at, false);
		brush.level.setBlock(brush.at.offset(TestEngine.CYLINDER), CEBlocks.PRECISION_CYLINDER.getDefaultState()
			.setValue(CylinderBlock.FACING, Direction.UP)
			.setValue(CylinderBlock.HAS_PISTON, true)
			.setValue(CylinderBlock.FORGED_PISTON, true)
			.setValue(CylinderBlock.HAS_ROD, true), Block.UPDATE_ALL);
		brush.level.setBlock(brush.at.offset(TestEngine.HEAD), CEBlocks.PRECISION_CYLINDER_HEAD.getDefaultState()
			.setValue(CylinderHeadBlock.FACING, Direction.UP)
			.setValue(CylinderHeadBlock.HAS_INJECTOR, true)
			.setValue(CylinderHeadBlock.FINE_INJECTOR, true), Block.UPDATE_ALL);
		ShowcaseRun.register(brush.at.offset(TestEngine.HEAD), Fuel.DIESEL);
		brush.raw(3, 3, 2, CEBlocks.GOVERNOR.getDefaultState());
		if (brush.level.getBlockEntity(brush.pos(3, 3, 2)) instanceof GovernorBlockEntity governor)
			governor.target.setValue(80);
		small(brush, of);
		ShowcaseRunFilmHero.sump(brush.level, brush.pos(2, 1, 2));
		brush.set(3, 1, 2, of.rim());
	}

	private static void small(ShowcaseRunGalleryBrush brush, Plinth of) {
		plinth(brush, -1, 7, -1, 5, of);
		riser(brush, 1, 1, 2, TestEngine.MOTOR_RPM);
	}
}
