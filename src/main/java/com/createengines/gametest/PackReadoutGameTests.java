package com.createengines.gametest;

import java.util.ArrayList;
import java.util.List;

import com.createengines.CreateEngines;
import com.createengines.content.battery.BatteryBlock;
import com.createengines.content.battery.BatteryBlockEntity;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.createengines.content.display.BatteryDisplaySource;
import com.createengines.content.pack.PackReadouts;
import com.createengines.content.pack.PackSize;
import com.createengines.content.pack.PackedEngineBlockEntity;
import com.createengines.content.sump.SumpBlockEntity;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEDisplaySources;
import com.createengines.registry.CEFluids;
import com.createengines.registry.CEPackBlocks;
import com.simibubi.create.api.behaviour.display.DisplaySource;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The oil sump and the batteries inside a packed engine, read on its goggles and by a Display Link. */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class PackReadoutGameTests {

	@GameTest(template = "empty_large", batch = "pack-readouts", timeoutTicks = 400)
	public static void aPackReadsOutItsSumpAndBatteries(GameTestHelper helper) {
		TestEngine.buildSpark(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		helper.setBlock(TestEngine.MOTOR, Blocks.AIR);
		// A second battery against the first makes a bank of two, and a pan stands against the crank
		helper.setBlock(TestEngine.BATTERY.west(), CEBlocks.BATTERY.getDefaultState());
		BlockPos pan = TestEngine.PRIMARY.south();
		helper.setBlock(pan, CEBlocks.SUMP.getDefaultState());
		for (BlockPos pos : List.of(TestEngine.BATTERY, TestEngine.BATTERY.west()))
			((BatteryBlockEntity) helper.getBlockEntity(pos)).charge(BatteryBlockEntity.CAPACITY);
		oil((SumpBlockEntity) helper.getBlockEntity(pan), 300);
		PackedEngineBlockEntity pack = PackUnpackGameTests.standingPack(helper, PackStoresGameTests.capture(helper), PackSize.THIRD);
		helper.runAfterDelay(30, () -> {
			var registries = helper.getLevel()
				.registryAccess();
			// What a client makes of what it is sent
			PackedEngineBlockEntity client = new PackedEngineBlockEntity(pack.getType(), pack.getBlockPos(), pack.getBlockState());
			client.setLevel(helper.getLevel());
			client.handleUpdateTag(pack.getUpdateTag(registries), registries);
			assertRead(helper, client, pack);
			assertGoggles(helper, client);
			assertDisplayLinks(helper, pack);
			for (BatteryBlockEntity battery : PackReadouts.behind(pack, BatteryBlockEntity.class))
				battery.draw(battery.charge() * 0.4f);
			oil(sump(pack), 200);
			helper.runAfterDelay(25, () -> {
				client.handleUpdateTag(pack.getUpdatePacket()
					.getTag(), registries);
				assertRead(helper, client, pack);
				// A small change leaves the lamps as they are, so it comes without the design as seen
				for (BatteryBlockEntity battery : PackReadouts.behind(pack, BatteryBlockEntity.class))
					battery.draw(battery.charge() * 0.05f);
				oil(sump(pack), 100);
				helper.runAfterDelay(11, () -> {
					var update = pack.getUpdatePacket()
						.getTag();
					helper.assertTrue(!update.contains("Look"), "Figures alone should not send the design again");
					client.handleUpdateTag(update, registries);
					assertRead(helper, client, pack);
					helper.succeed();
				});
			});
		});
	}

	/** A line of pans in a pack is counted once by the casing, level in the miniature, and read once by the goggles. */
	@GameTest(template = "empty_large", batch = "pack-readouts", timeoutTicks = 400)
	public static void aPackCountsALineOfPansOnce(GameTestHelper helper) {
		TestEngine.buildSpark(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		helper.setBlock(TestEngine.MOTOR, Blocks.AIR);
		BlockPos pan = TestEngine.PRIMARY.south();
		helper.setBlock(pan, CEBlocks.SUMP.getDefaultState());
		helper.setBlock(pan.east(), CEBlocks.SUMP.getDefaultState());
		((SumpBlockEntity) helper.getBlockEntity(pan)).fluidCapability()
			.fill(new FluidStack(CEFluids.ENGINE_OIL.get()
				.getSource(), 600), FluidAction.EXECUTE);
		PackedEngineBlockEntity pack = PackUnpackGameTests.standingPack(helper, PackStoresGameTests.capture(helper), PackSize.THIRD);
		helper.runAfterDelay(30, () -> {
			List<SumpBlockEntity> pans = PackReadouts.behind(pack, SumpBlockEntity.class);
			helper.assertTrue(pans.size() == 2, "Both pans are packed, got " + pans.size());
			int inPans = pans.get(0)
				.tank()
				.getFluidAmount() + pans.get(1)
					.tank()
					.getFluidAmount();
			int inHeads = 0;
			for (CylinderHeadBlockEntity head : PackReadouts.behind(pack, CylinderHeadBlockEntity.class))
				inHeads += head.oilTank()
					.getFluidAmount();
			IFluidHandler casing = pack.fluidCapability(null);
			int counted = 0;
			for (int tank = 0; tank < casing.getTanks(); tank++)
				if (CEFluids.isLubricant(casing.getFluidInTank(tank)))
					counted += casing.getFluidInTank(tank)
						.getAmount();
			helper.assertTrue(inPans > 0 && counted == inPans + inHeads,
				"The casing holds " + counted + " mB of oil: " + inPans + " in the pans, " + inHeads + " in the heads");

			var registries = helper.getLevel()
				.registryAccess();
			PackedEngineBlockEntity client = new PackedEngineBlockEntity(pack.getType(), pack.getBlockPos(), pack.getBlockState());
			client.setLevel(helper.getLevel());
			client.handleUpdateTag(pack.getUpdateTag(registries), registries);
			List<BlockEntity> entities = new ArrayList<>();
			client.view()
				.level()
				.getBlockEntities()
				.forEach(entities::add);
			for (BlockEntity entity : entities)
				if (entity instanceof SumpBlockEntity sump)
					helper.assertTrue(Math.abs(sump.tank()
						.getFluidAmount() - inPans / 2) <= 10, "Each pan in the miniature shows its share, got " + sump.tank()
							.getFluidAmount() + " of " + inPans);
			helper.assertTrue(PackReadouts.shown(entities)
				.stream()
				.filter(SumpBlockEntity.class::isInstance)
				.count() == 1, "The goggles read the line once");
			helper.succeed();
		});
	}

	private static void oil(SumpBlockEntity sump, int amount) {
		sump.tank()
			.fill(new FluidStack(CEFluids.ENGINE_OIL.get()
				.getSource(), amount), FluidAction.EXECUTE);
	}

	private static SumpBlockEntity sump(PackedEngineBlockEntity pack) {
		return PackReadouts.behind(pack, SumpBlockEntity.class)
			.get(0);
	}

	/** What {@code client} holds of the sump and the batteries is what the pack's own do, lamps and all. */
	private static void assertRead(GameTestHelper helper, PackedEngineBlockEntity client, PackedEngineBlockEntity pack) {
		List<SumpBlockEntity> pans = new ArrayList<>();
		List<BatteryBlockEntity> batteries = new ArrayList<>();
		for (BlockEntity entity : client.view()
			.level()
			.getBlockEntities())
			if (entity instanceof SumpBlockEntity sump)
				pans.add(sump);
			else if (entity instanceof BatteryBlockEntity battery)
				batteries.add(battery);
		helper.assertTrue(pans.size() == 1 && batteries.size() == 2, "The client holds the pan and both batteries");
		int shown = pans.get(0)
			.tank()
			.getFluidAmount();
		int there = sump(pack).tank()
			.getFluidAmount();
		helper.assertTrue(there > 0 && Math.abs(shown - there) <= 10, "The pan reads " + shown + " mB, it holds " + there);
		BatteryBlockEntity real = PackReadouts.behind(pack, BatteryBlockEntity.class)
			.get(0);
		for (BatteryBlockEntity battery : batteries) {
			helper.assertTrue(Math.abs(battery.charge() - real.charge()) <= real.capacity() * 0.01f,
				"A battery reads " + battery.charge() + ", it holds " + real.charge());
			helper.assertTrue(battery.getBlockState()
				.getValue(BatteryBlock.CHARGE)
				.equals(real.getBlockState()
					.getValue(BatteryBlock.CHARGE)),
				"Its lamps should show the charge it has");
		}
	}

	/**
	 * One readout for the pan and one for the bank of two. The goggle text itself loads client classes, so a server test can only
	 * ask which blocks a pack's goggles read.
	 */
	private static void assertGoggles(GameTestHelper helper, PackedEngineBlockEntity client) {
		List<BlockEntity> shown = PackReadouts.shown(client.view()
			.level()
			.getBlockEntities());
		helper.assertTrue(shown.size() == 2 && shown.get(0) instanceof SumpBlockEntity && shown.get(1) instanceof BatteryBlockEntity battery
			&& battery.bank()
				.size() == 2, "The goggles should read the pan, then the bank once: " + shown);
	}

	/** Both sources are offered on the pack and on its casing, and read what is inside. */
	private static void assertDisplayLinks(GameTestHelper helper, PackedEngineBlockEntity pack) {
		var level = helper.getLevel();
		BlockPos part = null;
		for (BlockPos pos : pack.casing()
			.positions(pack.getBlockPos()))
			if (level.getBlockState(pos)
				.is(CEPackBlocks.PACKED_PART.get()))
				part = pos;
		helper.assertTrue(part != null, "The casing has a second cell");
		for (BlockPos pos : List.of(pack.getBlockPos(), part)) {
			var offered = DisplaySource.getAll(level, pos);
			helper.assertTrue(offered.contains(CEDisplaySources.SUMP_LEVELS.get())
				&& offered.contains(CEDisplaySources.BATTERY_CHARGE.get()), "Both sources are offered at " + pos + ": " + offered);
			float charge = 0, capacity = 0;
			for (BatteryBlockEntity battery : PackReadouts.behind(pack, BatteryBlockEntity.class)) {
				charge += battery.charge();
				capacity += battery.capacity();
			}
			float read = BatteryDisplaySource.fill(level.getBlockEntity(pos));			helper.assertTrue(charge > 0 && Math.abs(read - charge / capacity) < 0.001f,
				"At " + pos + " the batteries read " + read + ", they hold " + charge + " of " + capacity);
			helper.assertTrue(PackReadouts.behind(level.getBlockEntity(pos), SumpBlockEntity.class)
				.size() == 1, "The pan is found from " + pos);
		}
	}
}
