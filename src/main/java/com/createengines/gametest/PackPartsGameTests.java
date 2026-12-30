package com.createengines.gametest;

import java.util.ArrayList;
import java.util.List;

import com.createengines.CreateEngines;
import com.createengines.content.battery.BatteryBlock;
import com.createengines.content.battery.BatteryBlockEntity;
import com.createengines.content.blackbox.BlackBoxBlockEntity;
import com.createengines.content.pack.PackCasing;
import com.createengines.content.pack.PackSize;
import com.createengines.content.pack.PackedDesign;
import com.createengines.content.pack.PackedEngine;
import com.createengines.content.pack.PackedEngineBlockEntity;
import com.createengines.content.radiator.RadiatorBlockEntity;
import com.createengines.engine.sim.Radiator;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEPackBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.fan.EncasedFanBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The parts of a packed engine that do something of their own, which the pack has to run since no server ticks its design. */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class PackPartsGameTests {

	/** Under the crank, with a clear line out to the north, south, east and down. */
	private static final BlockPos RADIATOR = new BlockPos(3, 1, 2);
	private static final BlockPos PACK = new BlockPos(3, 2, 9);

	/** The test engine, and whatever {@code extra} adds to it, as a design. */
	private static PackedDesign design(GameTestHelper helper, Runnable extra) {
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		helper.setBlock(TestEngine.MOTOR, Blocks.AIR);
		extra.run();
		List<BlockPos> blocks = new ArrayList<>();
		for (int x = 0; x <= 7; x++)
			for (int y = 1; y <= 6; y++)
				for (int z = 1; z <= 5; z++)
					if (!helper.getBlockState(new BlockPos(x, y, z))
						.isAir())
						blocks.add(helper.absolutePos(new BlockPos(x, y, z)));
		return PackedDesign.capture(helper.getLevel(), blocks);
	}

	private static PackedEngine start(GameTestHelper helper, PackedDesign design, int ticks) {
		PackedEngine pack = PackedEngine.start(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), design, PackSize.THIRD);
		helper.assertTrue(pack != null, "The design should start");
		for (int i = 0; i < ticks; i++)
			pack.tick();
		return pack;
	}

	@GameTest(template = "empty", batch = "pack-parts", timeoutTicks = 600)
	public static void aFanInAPackBlowsOnItsRadiatorAndTakesItsShare(GameTestHelper helper) {
		PackedDesign design = design(helper, () -> {
			helper.setBlock(RADIATOR, CEBlocks.RADIATOR.getDefaultState());
			helper.setBlock(new BlockPos(4, 1, 2), AllBlocks.ENCASED_FAN.getDefaultState()
				.setValue(EncasedFanBlock.FACING, Direction.WEST));
			helper.setBlock(new BlockPos(5, 1, 2), TestEngine.axisX(AllBlocks.COGWHEEL.getDefaultState()));
		});
		PackedEngine pack = start(helper, design, 200);
		RadiatorBlockEntity radiator = PackRigs.inside(design, pack, RadiatorBlockEntity.class);
		helper.assertTrue(radiator.air() == Radiator.Air.FAN, "The fan in the design should blow on the radiator: " + radiator.air());
		float ratio = Math.abs(pack.ports()
			.ratio());
		// An Encased Fan asks 2 SU for each RPM, and this one turns with the crank
		float made = pack.crank()
			.publishedCapacity() / ratio;
		helper.assertTrue(made > 2 / ratio && Math.abs(pack.capacity() - made) < 0.01f && Math.abs(pack.load() - 2 / ratio) < 0.01f,
			"The pack should offer what its engine makes, " + made + ", with its fan's stress on the shaft: offers "
				+ pack.capacity() + ", takes " + pack.load());
		helper.succeed();
	}

	@GameTest(template = "empty_large", batch = "pack-parts", timeoutTicks = 600)
	public static void aFanAtAPacksCasingBlowsOnARadiatorThatSeesOut(GameTestHelper helper) {
		PackedDesign design = design(helper, () -> helper.setBlock(RADIATOR, CEBlocks.RADIATOR.getDefaultState()));
		helper.setBlock(PACK, CEPackBlocks.PACKED_ENGINE.getDefaultState()
			.setValue(DirectionalKineticBlock.FACING, Direction.EAST));
		PackedEngineBlockEntity pack = (PackedEngineBlockEntity) helper.getBlockEntity(PACK);
		pack.pack(design, PackSize.THIRD);
		helper.runAfterDelay(5, () -> {
			PackCasing casing = pack.casing();
			BlockPos corner = casing.corner(pack.getBlockPos());
			// The crank is above the radiator, so a fan over the casing cannot reach it
			BlockPos above = corner.above(casing.cells()
				.getY());
			fan(helper, above, Direction.DOWN);
			helper.runAfterDelay(60, () -> {
				RadiatorBlockEntity radiator = PackRigs.inside(design, pack.engine(), RadiatorBlockEntity.class);
				helper.assertTrue(radiator.air() == Radiator.Air.STILL, "A fan it cannot see should do nothing: " + radiator.air());
				PackRigs.set(helper, above, Blocks.AIR.defaultBlockState());
				PackRigs.set(helper, above.above(), Blocks.AIR.defaultBlockState());
				fan(helper, corner.north(), Direction.SOUTH);
				helper.runAfterDelay(60, () -> {
					helper.assertTrue(radiator.air() == Radiator.Air.FAN, "A fan at an open side should blow on it: " + radiator.air());
					helper.succeed();
				});
			});
		});
	}

	/** An Encased Fan at {@code at} blowing the way {@code blowing} points, turned by a creative motor behind it. World positions. */
	private static void fan(GameTestHelper helper, BlockPos at, Direction blowing) {
		PackRigs.set(helper, at, AllBlocks.ENCASED_FAN.getDefaultState()
			.setValue(EncasedFanBlock.FACING, blowing));
		BlockPos behind = at.relative(blowing.getOpposite());
		PackRigs.set(helper, behind, AllBlocks.CREATIVE_MOTOR.getDefaultState()
			.setValue(CreativeMotorBlock.FACING, blowing));
		// The motor turns its shaft the way it faces; a fan blows the way it faces when that turns it forwards
		((CreativeMotorBlockEntity) helper.getLevel()
			.getBlockEntity(behind)).generatedSpeed.setValue(blowing.getAxisDirection()
				.getStep() * 128);
	}

	@GameTest(template = "empty", batch = "pack-parts", timeoutTicks = 600)
	public static void aPacksBlackBoxRecordsItsEngine(GameTestHelper helper) {
		PackedDesign design = design(helper,
			() -> helper.setBlock(new BlockPos(3, 3, 2), CEBlocks.BLACK_BOX.getDefaultState()));
		PackedEngine pack = start(helper, design, 200);
		BlackBoxBlockEntity box = PackRigs.inside(design, pack, BlackBoxBlockEntity.class);
		helper.assertTrue(box.engineFound() && box.recorder()
			.size() >= 9, "The box should record once a second: " + box.recorder()
				.size());
		BlackBoxBlockEntity saved = PackRigs.inside(design, start(helper, pack.snapshot(), 0), BlackBoxBlockEntity.class);
		helper.assertTrue(saved.recorder()
			.size() == box.recorder()
				.size(), "The tape is saved with the design: " + saved.recorder()
					.size());
		helper.succeed();
	}

	/** In a batch of its own: the cold it sets is one setting every battery reads. */
	@GameTest(template = "empty", batch = "pack-cold", timeoutTicks = 600)
	public static void aPacksBatteryShowsItsChargeAndFeelsTheCold(GameTestHelper helper) {
		TestEngine.buildSpark(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		((BatteryBlockEntity) helper.getBlockEntity(TestEngine.BATTERY)).charge(BatteryBlockEntity.CAPACITY);
		helper.setBlock(TestEngine.MOTOR, Blocks.AIR);
		List<BlockPos> blocks = new ArrayList<>();
		for (int x = 0; x <= 7; x++)
			for (int y = 1; y <= 6; y++)
				for (int z = 1; z <= 5; z++)
					if (!helper.getBlockState(new BlockPos(x, y, z))
						.isAir())
						blocks.add(helper.absolutePos(new BlockPos(x, y, z)));
		PackedDesign design = PackedDesign.capture(helper.getLevel(), blocks);
		BatteryBlockEntity.biomeTemperatureOverride = -0.5f;
		try {
			PackedEngine pack = start(helper, design, 40);
			BatteryBlockEntity battery = PackRigs.inside(design, pack, BatteryBlockEntity.class);
			helper.assertTrue(battery.coldness() > 0, "A pack's battery should feel the cold: " + battery.coldness());
			helper.assertTrue(battery.getBlockState()
				.getValue(BatteryBlock.CHARGE) > 0, "Its lamps should show its charge");
		} finally {
			BatteryBlockEntity.biomeTemperatureOverride = null;
		}
		helper.succeed();
	}
}
