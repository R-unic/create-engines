package com.createengines.gametest;

import com.createengines.CreateEngines;
import com.createengines.content.pack.PackSize;
import com.createengines.content.pack.PackedDesign;
import com.createengines.content.pack.PackedEngineBlock;
import com.createengines.content.pack.PackedEngineBlockEntity;
import com.createengines.content.transmission.Gears;
import com.createengines.content.transmission.TransmissionBlockEntity;
import com.createengines.registry.CEBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.RotationPropagator;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.simibubi.create.infrastructure.config.AllConfigs;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * SilverThorn's report (2026-12-31): with Create's speed limit raised, a Transmission behind a small packed V16 broke in some
 * gears, and which gears changed with the limit. Create converts the speed beyond the box back to the input side to check it,
 * and in some gears that came out a hair above the input.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class TransmissionRoundTripGameTests {

	private static final BlockPos MOTOR = new BlockPos(1, 2, 1);

	/** A creative motor turning {@code speed} into a box in {@code gear} and a shaft, counted from the motor at {@code at}. */
	private static void line(GameTestHelper helper, BlockPos at, int speed, int gear) {
		helper.setBlock(at.east(), CEBlocks.TRANSMISSION.getDefaultState()
			.setValue(BlockStateProperties.AXIS, Direction.Axis.X));
		helper.setBlock(at.east(2), AllBlocks.SHAFT.getDefaultState()
			.setValue(BlockStateProperties.AXIS, Direction.Axis.X));
		TransmissionBlockEntity box = helper.getBlockEntity(at.east());
		box.panel.setValue(gear);
		helper.setBlock(at, AllBlocks.CREATIVE_MOTOR.getDefaultState()
			.setValue(CreativeMotorBlock.FACING, Direction.EAST));
		CreativeMotorBlockEntity motor = helper.getBlockEntity(at);
		motor.generatedSpeed.setValue(speed);
	}

	private static float speedAt(GameTestHelper helper, BlockPos at) {
		return ((KineticBlockEntity) helper.getBlockEntity(at)).getSpeed();
	}

	/** An input at Create's limit is what the box's check must not overshoot. Gears 1, 6 and reverse did at 200 rpm. */
	@GameTest(template = "empty", batch = "transmission-at-limit", timeoutTicks = 200)
	public static void aTransmissionAtCreatesSpeedLimitBreaksNothing(GameTestHelper helper) {
		var limit = AllConfigs.server().kinetics.maxRotationSpeed;
		int before = limit.get();
		limit.set(200);
		int[] gears = { Gears.FIRST, 6, Gears.REVERSE };
		for (int i = 0; i < gears.length; i++)
			line(helper, MOTOR.south(2 * i), 200, gears[i]);
		helper.runAtTickTime(40, () -> {
			limit.set(before);
			for (int i = 0; i < gears.length; i++) {
				BlockPos shaft = MOTOR.south(2 * i)
					.east(2);
				helper.assertTrue(AllBlocks.SHAFT.has(helper.getBlockState(shaft)), "Gear " + gears[i] + " broke the shaft beyond the box");
				float expected = 200 * Gears.speedModifier(gears[i]);
				helper.assertTrue(Math.abs(speedAt(helper, shaft) - expected) < 0.01,
					"Gear " + gears[i] + " should turn the shaft at " + expected + ", not " + speedAt(helper, shaft));
			}
			helper.succeed();
		});
	}

	/**
	 * Below the limit the same hair turned the box round to be driven by the shaft it drives, as soon as Create looked at the
	 * line from the box again. The two then took their speed from each other: this line crashed the server with a stack
	 * overflow.
	 */
	@GameTest(template = "empty", timeoutTicks = 200)
	public static void aTransmissionIsNeverDrivenByItsOwnOutput(GameTestHelper helper) {
		line(helper, MOTOR, 7, Gears.FIRST);
		helper.runAtTickTime(20, () -> RotationPropagator.handleAdded(helper.getLevel(), helper.absolutePos(MOTOR.east()),
			helper.getBlockEntity(MOTOR.east())));
		helper.runAtTickTime(30, () -> helper.setBlock(MOTOR, Blocks.AIR));
		helper.runAtTickTime(60, () -> {
			helper.assertTrue(speedAt(helper, MOTOR.east()) == 0 && speedAt(helper, MOTOR.east(2)) == 0,
				"With the motor gone nothing should turn: box " + speedAt(helper, MOTOR.east()) + ", shaft "
					+ speedAt(helper, MOTOR.east(2)));
			helper.succeed();
		});
	}

	/** A packed engine has no crankshaft on the line: auto has to read the pack's own block. */
	@GameTest(template = "empty_large", batch = "pack-engine", timeoutTicks = 1500)
	public static void anAutoTransmissionBehindAPackedEngineClimbs(GameTestHelper helper) {
		PackedDesign design = PackedEngineGameTests.design(helper);
		for (BlockPos pos : BlockPos.betweenClosed(0, 1, 1, 7, 6, 5))
			helper.setBlock(pos, Blocks.AIR);
		PackedEngineBlockEntity pack = PackUnpackGameTests.runningPack(helper, design, PackSize.FIFTH);
		Direction out = pack.getBlockState()
			.getValue(PackedEngineBlock.FACING);
		BlockPos at = pack.getBlockPos()
			.subtract(helper.absolutePos(BlockPos.ZERO))
			.relative(out);
		helper.setBlock(at, CEBlocks.TRANSMISSION.getDefaultState()
			.setValue(BlockStateProperties.AXIS, out.getAxis()));
		helper.setBlock(at.relative(out), AllBlocks.SHAFT.getDefaultState()
			.setValue(BlockStateProperties.AXIS, out.getAxis()));
		TransmissionBlockEntity box = helper.getBlockEntity(at);
		box.panel.setValue(Gears.AUTO);
		helper.succeedWhen(() -> {
			helper.assertTrue(box.gear() > Gears.FIRST, "With no load auto should have climbed: gear " + box.gear()
				+ ", pack " + pack.getTheoreticalSpeed() + " rpm, capacity " + pack.publishedCapacity());
			helper.assertTrue(box.inputEnd() == out.getOpposite(), "The box should know the end the engine drives: " + box.inputEnd());
		});
	}
}
