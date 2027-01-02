package com.createengines.gametest;

import com.createengines.CreateEngines;
import com.createengines.content.EngineGlow;
import com.createengines.content.airflow.PortOpeningBlock;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.content.rotor.RotorHousingBlock;
import com.createengines.content.rotor.RotorHousingBlockEntity;
import com.createengines.engine.EngineState;
import com.createengines.engine.EngineSummary;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEFluids;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * A rotor housing is a shaft that glows: switching its light must not disturb what drives it. Reported by Grimmy41 on
 * Discord (2027-01-02): the goggles' RPM climbed while the shaft, and with it the network's SU, stayed behind.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class RotorGlowGameTests {

	private static final BlockPos FIRST = TestEngine.PRIMARY;
	private static final BlockPos SECOND = TestEngine.HOUSING;

	private static BlockState rotor() {
		return TestEngine.axisX(CEBlocks.ROTOR_HOUSING.getDefaultState())
			.setValue(RotorHousingBlock.HAS_ROTOR, true)
			.setValue(RotorHousingBlock.HAS_INJECTOR, true)
			.setValue(RotorHousingBlock.HAS_SPARK_PLUG, true);
	}

	private static KineticBlockEntity kinetic(GameTestHelper helper, BlockPos pos) {
		return helper.getBlockEntity(pos);
	}

	private static void assertDrivenFrom(GameTestHelper helper, BlockPos pos, BlockPos from, String when) {
		KineticBlockEntity shaft = kinetic(helper, pos);
		helper.assertTrue(shaft.hasSource() && shaft.source.equals(helper.absolutePos(from)),
			when + ": the housing should be driven from the motor's side " + helper.absolutePos(from) + ", not " + shaft.source);
	}

	/** Between a crank and a motor: lit, it keeps its drive, and stops with the motor rather than turning in a loop. */
	@GameTest(template = "empty", timeoutTicks = 100)
	public static void glowOnATurningHousingKeepsItsSource(GameTestHelper helper) {
		BlockPos far = SECOND.east();
		BlockPos motor = far.east();
		helper.setBlock(FIRST, TestEngine.axisX(CEBlocks.CRANKSHAFT.getDefaultState()));
		helper.setBlock(SECOND, rotor());
		helper.setBlock(far, TestEngine.axisX(AllBlocks.SHAFT.getDefaultState()));
		helper.setBlock(motor, AllBlocks.CREATIVE_MOTOR.getDefaultState()
			.setValue(CreativeMotorBlock.FACING, Direction.WEST));
		CreativeMotorBlockEntity drive = helper.getBlockEntity(motor);
		drive.generatedSpeed.setValue(64);
		helper.runAtTickTime(2, () -> ((CrankshaftBlockEntity) kinetic(helper, FIRST)).holdForTests(0, 0));
		helper.runAtTickTime(20, () -> {
			assertDrivenFrom(helper, SECOND, far, "Before the glow");
			EngineGlow.set(helper.getLevel(), helper.absolutePos(SECOND), true);
		});
		helper.runAtTickTime(25, () -> {
			assertDrivenFrom(helper, SECOND, far, "After the glow");
			helper.setBlock(motor, Blocks.AIR);
		});
		helper.runAtTickTime(40, () -> {
			for (BlockPos pos : new BlockPos[] { FIRST, SECOND, far })
				helper.assertTrue(kinetic(helper, pos).getTheoreticalSpeed() == 0,
					"With the motor gone " + pos + " should stand still, not turn at " + kinetic(helper, pos).getTheoreticalSpeed());
			helper.succeed();
		});
	}

	/**
	 * A line that starts with a housing publishes from it, and it lights as the engine catches. The shaft must go on
	 * following the engine.
	 */
	@GameTest(template = "empty_large", timeoutTicks = 1300)
	public static void anEngineWhoseFirstBlockIsAHousingTurnsItsShaftAtEngineSpeed(GameTestHelper helper) {
		TestEngine.buildRotary(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		helper.setBlock(FIRST, rotor());
		helper.setBlock(FIRST.north(), CEBlocks.AIR_INTAKE.getDefaultState()
			.setValue(PortOpeningBlock.FACING, Direction.NORTH));
		helper.setBlock(FIRST.south(), CEBlocks.EXHAUST_OUTLET.getDefaultState()
			.setValue(PortOpeningBlock.FACING, Direction.SOUTH));
		for (BlockPos pos : new BlockPos[] { FIRST, SECOND }) {
			RotorHousingBlockEntity housing = helper.getBlockEntity(pos);
			housing.oilTank()
				.fill(new FluidStack(CEFluids.ENGINE_OIL.get()
					.getSource(), 250), FluidAction.EXECUTE);
			housing.tank()
				.fill(new FluidStack(CEFluids.GASOLINE.get()
					.getSource(), 8000), FluidAction.EXECUTE);
		}
		((RotorHousingBlockEntity) helper.getBlockEntity(SECOND)).throwAngle
			.setValue(180 / RotorHousingBlockEntity.THROW_ANGLE_STEP);
		helper.runAtTickTime(700, () -> helper.setBlock(TestEngine.STARTER_POWER, Blocks.AIR));
		helper.runAtTickTime(1200, () -> {
			CrankshaftBlockEntity first = helper.getBlockEntity(FIRST);
			EngineSummary summary = first.summary();
			helper.assertTrue(helper.getBlockState(FIRST)
				.getValue(BlockStateProperties.LIT), "The publishing housing should be glowing: " + summary);
			helper.assertTrue(summary.state() == EngineState.RUNNING && summary.rpm() > 120,
				"The engine should be running well above cranking speed: " + summary);
			helper.assertTrue(!first.hasSource(), "Nothing else drives the shaft, but it takes " + first.source);
			helper.assertTrue(Math.abs(Math.abs(first.getGeneratedSpeed()) - summary.rpm()) < summary.rpm() * 0.1,
				"The shaft turns at " + first.getGeneratedSpeed() + " while the engine makes " + summary.rpm() + " RPM");
			helper.succeed();
		});
	}
}
