package com.createengines.client;

import static com.createengines.client.VisualSmokeTest.*;

import com.createengines.CreateEngines;
import com.createengines.content.airflow.PortOpeningBlock;
import com.createengines.content.camshaft.CamshaftBlockEntity;
import com.createengines.content.cylinder.CylinderBlock;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.createengines.engine.CrankGeometry;
import com.createengines.gametest.TestEngine;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEFluids;
import com.createengines.registry.CETwoStrokeBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

/**
 * The two two-strokes running side by side (gradle {@code -PsmokeTwoStroke}): the crankcase engine on plant oil, and the
 * blown one behind a Supercharger with its camshaft at the crank's speed. Photographed from the open side of each, a few
 * frames apart, for the flash, the gas in the bore, the smoke and the valve stems; then what each tells its client is
 * logged and the run ends.
 */
final class VisualSmokeTestTwoStroke {

	static final String ONLY = "create_engines.visualSmokeTest.twoStroke";

	/** Where the blown engine stands, beside the crankcase one. */
	private static final BlockPos BLOWN = new BlockPos(14, 0, 0);

	private VisualSmokeTestTwoStroke() {
	}

	static void run(int start) {
		STEPS.add(new Step(start, () -> server(server -> {
			ServerLevel level = server.overworld();
			crankcase(level, origin);
			TestEngine.build(level, origin.offset(BLOWN), true);
			blown(level, origin.offset(BLOWN));
		})));
		STEPS.add(new Step(start + 300, () -> server(server -> {
			server.overworld()
				.removeBlock(origin.offset(TestEngine.STARTER_POWER), false);
			server.overworld()
				.removeBlock(origin.offset(BLOWN)
					.offset(TestEngine.STARTER_POWER), false);
		})));
		STEPS.add(new Step(start + 500, () -> Minecraft.getInstance().options.hideGui = true));
		frames("twostroke_crankcase", start + 520, 2.5, 4.3, 5.2, 180, 14);
		frames("twostroke_crankcase_smoke", start + 580, -1.5, 5.6, -0.5, -45, 24);
		frames("twostroke_blown", start + 640, BLOWN.getX() + 2.5, 4.6, 5.4, 180, 16);
		STEPS.add(new Step(start + 720, () -> server(server -> {
			for (BlockPos at : new BlockPos[] {origin, origin.offset(BLOWN)})
				if (server.overworld()
					.getBlockEntity(at.offset(TestEngine.PRIMARY)) instanceof com.createengines.content.crankshaft.CrankshaftBlockEntity crank)
					CreateEngines.LOGGER.info("TWO STROKE {} {}", at, crank.engineSummary());
		})));
		// Then the Ported Cylinder's Ponder page, a frame of each thing it says
		VisualSmokeTest.ponder("two_stroke", start + 740, CETwoStrokeBlocks.PORTED_CYLINDER::asStack, 100, 230, 350, 470, 610,
			700, 820);
		STEPS.add(new Step(start + 1580, () -> Minecraft.getInstance()
			.stop()));
	}

	/** The test engine with a Ported Cylinder, no camshaft and nothing to turn it, on plant oil. */
	private static void crankcase(ServerLevel level, BlockPos at) {
		port(level, at);
		for (BlockPos gone : new BlockPos[] {TestEngine.LOBE, new BlockPos(3, 4, 3), new BlockPos(4, 4, 3), new BlockPos(5, 4, 3),
			new BlockPos(5, 3, 3), new BlockPos(6, 3, 3), new BlockPos(6, 4, 3)})
			level.setBlock(at.offset(gone), Blocks.AIR.defaultBlockState(), 3);
		if (level.getBlockEntity(at.offset(TestEngine.HEAD)) instanceof CylinderHeadBlockEntity head) {
			head.fluidCapability()
				.drain(Integer.MAX_VALUE, FluidAction.EXECUTE);
			for (int push = 0; push < 4; push++)
				head.fluidCapability()
					.fill(new FluidStack(CEFluids.PLANT_OIL.get()
						.getSource(), 250), FluidAction.EXECUTE);
		}
	}

	/** The test engine with a Ported Cylinder, its camshaft geared 1:1 and a Supercharger between its head and intake. */
	private static void blown(ServerLevel level, BlockPos at) {
		port(level, at);
		level.setBlock(at.offset(5, 3, 3), Blocks.AIR.defaultBlockState(), 3);
		level.setBlock(at.offset(5, 2, 3), TestEngine.axisX(AllBlocks.COGWHEEL.getDefaultState()), 3);
		level.setBlock(at.offset(6, 2, 3), TestEngine.axisX(AllBlocks.ENCASED_CHAIN_DRIVE.getDefaultState()), 3);
		double tdc = CrankGeometry.topDeadCentreAngle(Axis.X, 0, Direction.UP);
		if (level.getBlockEntity(at.offset(TestEngine.LOBE)) instanceof CamshaftBlockEntity cam)
			cam.lobeAngle.setValue((int) Math.round((tdc % 360 + 360) % 360 / CamshaftBlockEntity.LOBE_ANGLE_STEP));
		BlockPos blower = at.offset(TestEngine.HEAD)
			.east();
		level.setBlock(at.offset(TestEngine.AIR_INTAKE), Blocks.AIR.defaultBlockState(), 3);
		level.setBlock(blower.east(), CEBlocks.AIR_INTAKE.getDefaultState()
			.setValue(PortOpeningBlock.FACING, Direction.EAST), 3);
		level.setBlock(blower, CEBlocks.SUPERCHARGER.getDefaultState()
			.setValue(BlockStateProperties.AXIS, Axis.Y), 3);
		level.setBlock(blower.below(), AllBlocks.CREATIVE_MOTOR.getDefaultState()
			.setValue(CreativeMotorBlock.FACING, Direction.UP), 3);
		if (level.getBlockEntity(blower.below()) instanceof CreativeMotorBlockEntity motor)
			motor.generatedSpeed.setValue(128);
	}

	private static void port(ServerLevel level, BlockPos at) {
		level.setBlock(at.offset(TestEngine.CYLINDER), CETwoStrokeBlocks.PORTED_CYLINDER.getDefaultState()
			.setValue(CylinderBlock.FACING, Direction.UP)
			.setValue(CylinderBlock.HAS_PISTON, true)
			.setValue(CylinderBlock.HAS_ROD, true), 3);
	}
}
