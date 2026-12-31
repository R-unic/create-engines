package com.createengines.gametest;

import com.createengines.CreateEngines;
import com.createengines.content.pack.PackDialAction;
import com.createengines.content.pack.PackSize;
import com.createengines.content.pack.PackedEngineBlockEntity;
import com.createengines.content.pack.designer.DesignerDials;
import com.createengines.content.sump.SumpBlockEntity;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEFluids;
import com.simibubi.create.AllItems;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The dials of a Packed Engine, turned where it stands: the change takes, the engine runs on, the miniature a player sees
 * carries it, and only a player with a wrench, close enough, gets it.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class PackDialGameTests {

	/** A running test engine's pack with a pan of engine oil against its crank, its exchange off. */
	private static PackedEngineBlockEntity pack(GameTestHelper helper) {
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		helper.setBlock(TestEngine.MOTOR, Blocks.AIR);
		BlockPos pan = TestEngine.PRIMARY.south();
		helper.setBlock(pan, CEBlocks.SUMP.getDefaultState());
		((SumpBlockEntity) helper.getBlockEntity(pan)).tank()
			.fill(new FluidStack(CEFluids.ENGINE_OIL.get()
				.getSource(), 1000), FluidAction.EXECUTE);
		return PackUnpackGameTests.standingPack(helper, PackStoresGameTests.capture(helper), PackSize.THIRD);
	}

	/** The pan's cell of the design, as the miniature has it. */
	private static BlockPos pan(PackedEngineBlockEntity pack) {
		for (BlockEntity entity : pack.view()
			.level()
			.getBlockEntities())
			if (entity instanceof SumpBlockEntity)
				return entity.getBlockPos();
		throw new AssertionError("The miniature shows no pan");
	}

	/** The pan's Oil Exchange as the miniature a player sees has it. */
	private static int seen(PackedEngineBlockEntity pack) {
		SumpBlockEntity pan = (SumpBlockEntity) pack.view()
			.level()
			.getBlockEntity(pan(pack));
		return pan.exchange.getValue();
	}

	/** The pan of the running engine. */
	private static SumpBlockEntity running(PackedEngineBlockEntity pack) {
		return PackStoresGameTests.inPack(pack.engine(), SumpBlockEntity.class);
	}

	/** The number of the pan's Oil Exchange among its dials. */
	private static int exchange(PackedEngineBlockEntity pack) {
		var dials = DesignerDials.on(pack.view()
			.level(), pan(pack));
		SumpBlockEntity pan = (SumpBlockEntity) pack.view()
			.level()
			.getBlockEntity(pan(pack));
		for (int i = 0; i < dials.size(); i++)
			if (dials.get(i)
				.box() == pan.exchange)
				return i;
		throw new AssertionError("The pan has no Oil Exchange dial: " + dials.size() + " dials");
	}

	/** A survival player with {@code held} in hand, standing {@code off} blocks above the pack. */
	private static Player player(GameTestHelper helper, PackedEngineBlockEntity pack, ItemStack held, double off) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, held);
		Vec3 above = Vec3.atCenterOf(pack.getBlockPos())
			.add(0, off, 0);
		player.setPos(above.x, above.y, above.z);
		return player;
	}

	@GameTest(template = "empty_large", batch = "pack-dial", timeoutTicks = 900)
	public static void aDialTurnedOnARunningPackTakesAndItRunsOn(GameTestHelper helper) {
		PackedEngineBlockEntity pack = pack(helper);
		helper.runAfterDelay(10, () -> {
			BlockPos starter = PackRigs.starter(helper, pack, TestEngine.MOTOR_RPM);
			helper.runAfterDelay(150, () -> {
				PackRigs.clear(helper, starter);
				helper.assertTrue(pack.getSpeed() != 0, "The pack should be running");
				helper.assertTrue(running(pack).usedTank()
					.isEmpty(), "Nothing wears into used oil with the exchange off");
				PackDialAction turn = new PackDialAction(pack.getBlockPos(), pan(pack), exchange(pack), 3);
				helper.assertTrue(turn.apply(player(helper, pack, AllItems.WRENCH.asStack(), 2)), "A wrench turns it");
				helper.assertTrue(seen(pack) == 3, "The miniature shows the new setting: " + seen(pack));
				helper.runAfterDelay(200, () -> {
					helper.assertTrue(pack.getSpeed() != 0, "The engine runs on, with no starter to start it again");
					helper.assertTrue(running(pack).exchange.getValue() == 3, "on the new setting");
					helper.assertTrue(running(pack).usedTank()
						.getFluidAmount() > 0, "and makes used oil");
					helper.succeed();
				});
			});
		});
	}

	@GameTest(template = "empty_large", batch = "pack-dial", timeoutTicks = 100)
	public static void aPacksDialIsOnlyTurnedByAWrenchInReach(GameTestHelper helper) {
		PackedEngineBlockEntity pack = pack(helper);
		helper.runAfterDelay(10, () -> {
			BlockPos cell = pan(pack);
			int dial = exchange(pack);
			PackDialAction turn = new PackDialAction(pack.getBlockPos(), cell, dial, 1);
			helper.assertTrue(!turn.apply(player(helper, pack, ItemStack.EMPTY, 2)), "An empty hand turns nothing");
			helper.assertTrue(!turn.apply(player(helper, pack, AllItems.WRENCH.asStack(), 30)), "nor a wrench out of reach");
			helper.assertTrue(!PackDialAction.turn(helper.getLevel(), pack, new BlockPos(40, 40, 40), dial, 1),
				"A cell outside the design has no dial");
			helper.assertTrue(!PackDialAction.turn(helper.getLevel(), pack, cell, dial, -1), "Off is as low as it goes");
			helper.assertTrue(!PackDialAction.turn(helper.getLevel(), pack, cell, 7, 1), "A pan has no eighth dial");
			helper.assertTrue(seen(pack) == 0, "None of those turned it: " + seen(pack));
			// Twice before the engine has been built again: the second works on the design itself
			helper.assertTrue(PackDialAction.turn(helper.getLevel(), pack, cell, dial, 1), "Turned once");
			helper.assertTrue(PackDialAction.turn(helper.getLevel(), pack, cell, dial, 1), "and again at once");
			helper.assertTrue(seen(pack) == 2, "Both turns took: " + seen(pack));
			helper.runAfterDelay(5, () -> {
				helper.assertTrue(running(pack).exchange.getValue() == 2, "The engine has the setting");
				helper.succeed();
			});
		});
	}
}
