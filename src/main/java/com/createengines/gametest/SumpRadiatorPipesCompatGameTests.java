package com.createengines.gametest;

import static com.createengines.gametest.HeadPipesCompatGameTests.bend;
import static com.createengines.gametest.PackPipesCompatGameTests.pipe;
import static com.createengines.gametest.PackPipesCompatGameTests.pump;
import static com.createengines.gametest.PackPipesCompatGameTests.tank;
import static com.createengines.gametest.PackStoresGameTests.diesel;

import com.createengines.CreateEngines;
import com.createengines.compat.pipesnphysics.PumpedLine;
import com.createengines.content.jerrycan.JerryCanItem;
import com.createengines.content.radiator.RadiatorBlockEntity;
import com.createengines.content.sump.SumpBlockEntity;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEFluids;
import com.createengines.registry.CEItems;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.fluids.FluidPropagator;
import com.simibubi.create.content.fluids.FluidTransportBehaviour;
import com.simibubi.create.content.fluids.pipes.valve.FluidValveBlock;
import com.simibubi.create.content.fluids.pump.PumpBlock;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Sumps and radiators standing in the world, on pipes under Create: Pipes'n Physics ({@code PipesNPhysicsCompat}): they fill
 * as any tank would, a sump's every tank however full its others are, and nothing comes back out of them but a sump's used oil,
 * underneath or to a sucking pump ({@code PumpedLine}), to the pump alone while the pan is piped beside. The tests named {@code underPipesPhysics...} with a tank in them only pass over without the mod; to run them, put
 * its jar (3.4.0 was run) in a GameTest run's mods folder.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class SumpRadiatorPipesCompatGameTests {

	private static final String MOD = "pipesnphysics";

	private static FluidStack oil(int amount) {
		return new FluidStack(CEFluids.ENGINE_OIL.get()
			.getSource(), amount);
	}

	private static FluidStack usedOil(int amount) {
		return new FluidStack(CEFluids.USED_OIL.get()
			.getSource(), amount);
	}

	private static FluidStack coolant(int amount) {
		return new FluidStack(CEFluids.COOLANT.get()
			.getSource(), amount);
	}

	/** A pan with its oil and coolant tanks full and this much used oil. */
	private static SumpBlockEntity pan(GameTestHelper helper, BlockPos at, int used) {
		SumpBlockEntity sump = emptyPan(helper, at, used);
		sump.tank()
			.fill(oil(SumpBlockEntity.CAPACITY), FluidAction.EXECUTE);
		sump.coolantTank()
			.fill(coolant(SumpBlockEntity.COOLANT_CAPACITY), FluidAction.EXECUTE);
		return sump;
	}

	private static SumpBlockEntity emptyPan(GameTestHelper helper, BlockPos at, int used) {
		helper.setBlock(at, CEBlocks.SUMP.getDefaultState());
		SumpBlockEntity sump = (SumpBlockEntity) helper.getBlockEntity(at);
		if (used > 0)
			sump.usedTank()
				.fill(new FluidStack(CEFluids.USED_OIL.get()
					.getSource(), used), FluidAction.EXECUTE);
		return sump;
	}

	private static boolean holdsAll(SumpBlockEntity sump, int used) {
		return sump.tank()
			.getFluidAmount() == SumpBlockEntity.CAPACITY && sump.coolantTank()
				.getFluidAmount() == SumpBlockEntity.COOLANT_CAPACITY && sump.usedTank()
					.getFluidAmount() == used;
	}

	private static String held(SumpBlockEntity sump) {
		return "oil " + sump.tank()
			.getFluidAmount() + ", used " + sump.usedTank()
				.getFluidAmount() + ", coolant " + sump.coolantTank()
					.getFluidAmount() + ", pilot " + sump.pilotTank()
						.getFluidAmount();
	}

	private static RadiatorBlockEntity radiator(GameTestHelper helper, BlockPos at, int amount) {
		helper.setBlock(at, CEBlocks.RADIATOR.getDefaultState());
		RadiatorBlockEntity radiator = (RadiatorBlockEntity) helper.getBlockEntity(at);
		if (amount > 0)
			radiator.tank()
				.fill(coolant(amount), FluidAction.EXECUTE);
		return radiator;
	}

	private static int inTank(FluidTankBlockEntity tank) {
		return tank.getTankInventory()
			.getFluidAmount();
	}

	private static IFluidHandler face(GameTestHelper helper, BlockPos at, Direction side) {
		return helper.getLevel()
			.getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(at), side);
	}

	/** Under the mod a radiator gives a pipe nothing and a sump its used oil below only; asking with no side is unchanged. */
	@GameTest(template = "empty", timeoutTicks = 100)
	public static void underPipesPhysicsOnlySomeFacesOfASumpAndRadiatorGiveBack(GameTestHelper helper) {
		boolean under = ModList.get()
			.isLoaded(MOD);
		BlockPos pan = new BlockPos(2, 2, 3);
		BlockPos radiator = new BlockPos(5, 2, 3);
		emptyPan(helper, pan, 300);
		radiator(helper, radiator, 500);
		for (Direction side : Direction.values()) {
			IFluidHandler sumpFace = face(helper, pan, side);
			helper.assertTrue(sumpFace.fill(oil(100), FluidAction.EXECUTE) == 100, "A pan takes oil on " + side);
			boolean drawn = !sumpFace.drain(1, FluidAction.SIMULATE)
				.isEmpty();
			helper.assertTrue(drawn == (!under || side == Direction.DOWN), "Used oil out of a pan's " + side + ": " + drawn);
			IFluidHandler loop = face(helper, radiator, side);
			helper.assertTrue(loop.fill(coolant(10), FluidAction.EXECUTE) == 10, "A radiator takes coolant on " + side);
			drawn = !loop.drain(1, FluidAction.SIMULATE)
				.isEmpty();
			helper.assertTrue(drawn != under, "Coolant out of a radiator's " + side + ": " + drawn);
		}
		for (BlockPos at : new BlockPos[] { pan, radiator })
			helper.assertTrue(!face(helper, at, null).drain(1, FluidAction.SIMULATE)
				.isEmpty(), "With no side it gives at " + at);
		helper.succeed();
	}

	@GameTest(template = "empty", timeoutTicks = 100)
	public static void aHandStillDrawsFromASumpAndARadiator(GameTestHelper helper) {
		BlockPos pan = new BlockPos(2, 2, 3);
		BlockPos radiator = new BlockPos(5, 2, 3);
		SumpBlockEntity sump = emptyPan(helper, pan, 500);
		RadiatorBlockEntity loop = radiator(helper, radiator, 1000);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
		helper.useBlock(radiator, player);
		helper.assertTrue(player.getMainHandItem()
			.is(CEFluids.COOLANT.get()
				.getBucket()) && loop.tank()
					.isEmpty(), "A bucket draws the coolant");
		player.setItemInHand(InteractionHand.MAIN_HAND, CEItems.JERRY_CAN.asStack());
		helper.useBlock(pan, player);
		helper.assertTrue(sump.usedTank()
			.isEmpty() && JerryCanItem.handler(player.getMainHandItem())
				.getFluidInTank(0)
				.getAmount() == 500, "A Jerry Can draws the used oil");
		helper.succeed();
	}

	@GameTest(template = "empty_large", batch = "pack-pipes", timeoutTicks = 300)
	public static void underPipesPhysicsNothingRunsOutOfARadiator(GameTestHelper helper) {
		if (CompatChecks.absent(helper, MOD))
			return;
		BlockPos beside = new BlockPos(8, 4, 4);
		BlockPos pumped = new BlockPos(8, 4, 10);
		RadiatorBlockEntity first = radiator(helper, beside, 1000);
		FluidTankBlockEntity level = tank(helper, beside.west(2), 0);
		pipe(helper, beside.west(), Direction.Axis.X);
		FluidTankBlockEntity below = tank(helper, beside.east()
			.below(), 0);
		bend(helper, beside.east(), Direction.WEST, Direction.DOWN);
		RadiatorBlockEntity second = radiator(helper, pumped, 1000);
		FluidTankBlockEntity drawn = tank(helper, pumped.east(4), 0);
		pump(helper, pumped.east(2), Direction.EAST);
		helper.runAfterDelay(100, () -> {
			helper.assertTrue(first.tank()
				.getFluidAmount() == 1000 && inTank(level) == 0 && inTank(below) == 0,
				"Nothing ran into the tanks: " + first.tank()
					.getFluidAmount() + " left");
			helper.assertTrue(second.tank()
				.getFluidAmount() == 1000 && inTank(drawn) == 0, "The pump got nothing out: " + inTank(drawn));
			helper.succeed();
		});
	}

	@GameTest(template = "empty_large", batch = "pack-pipes", timeoutTicks = 300)
	public static void underPipesPhysicsTanksFillARadiator(GameTestHelper helper) {
		if (CompatChecks.absent(helper, MOD))
			return;
		BlockPos level = new BlockPos(8, 4, 4);
		BlockPos under = new BlockPos(8, 4, 10);
		BlockPos pumped = new BlockPos(8, 4, 16);
		RadiatorBlockEntity first = radiator(helper, level, 0);
		tank(helper, level.east(2), 0).getTankInventory()
			.fill(coolant(8000), FluidAction.EXECUTE);
		pipe(helper, level.east(), Direction.Axis.X);
		RadiatorBlockEntity second = radiator(helper, under, 0);
		tank(helper, under.above()
			.east(), 0)
				.getTankInventory()
				.fill(coolant(8000), FluidAction.EXECUTE);
		bend(helper, under.above(), Direction.DOWN, Direction.EAST);
		RadiatorBlockEntity third = radiator(helper, pumped, 0);
		tank(helper, pumped.east(4), 0).getTankInventory()
			.fill(coolant(8000), FluidAction.EXECUTE);
		pump(helper, pumped.east(2), Direction.WEST);
		helper.runAfterDelay(100, () -> {
			for (RadiatorBlockEntity radiator : new RadiatorBlockEntity[] { first, second, third })
				helper.assertTrue(radiator.tank()
					.getFluidAmount() == 1000, "Filled at " + radiator.getBlockPos() + ": " + radiator.tank()
						.getFluidAmount());
			helper.succeed();
		});
	}

	@GameTest(template = "empty_large", batch = "pack-pipes", timeoutTicks = 300)
	public static void underPipesPhysicsTanksFillEveryTankOfASump(GameTestHelper helper) {
		if (CompatChecks.absent(helper, MOD))
			return;
		// Each pan holds used oil, which must not run into a line and stop it
		BlockPos oiled = new BlockPos(8, 4, 8);
		SumpBlockEntity empty = emptyPan(helper, oiled, SumpBlockEntity.USED_CAPACITY);
		tank(helper, oiled.east(2), 0).getTankInventory()
			.fill(oil(8000), FluidAction.EXECUTE);
		pipe(helper, oiled.east(), Direction.Axis.X);
		tank(helper, oiled.west(2), 0).getTankInventory()
			.fill(coolant(8000), FluidAction.EXECUTE);
		pipe(helper, oiled.west(), Direction.Axis.X);
		// Pilot fuel last, into a pan whose other tanks are full, from a tank that stands lower than they do
		BlockPos full = new BlockPos(8, 4, 16);
		SumpBlockEntity filled = pan(helper, full, SumpBlockEntity.USED_CAPACITY);
		tank(helper, full.east(2), 0).getTankInventory()
			.fill(diesel(5000), FluidAction.EXECUTE);
		pipe(helper, full.east(), Direction.Axis.X);
		helper.runAfterDelay(150, () -> {
			helper.assertTrue(holdsAll(empty, SumpBlockEntity.USED_CAPACITY), "Both lines filled the pan: " + held(empty));
			helper.assertTrue(holdsAll(filled, SumpBlockEntity.USED_CAPACITY) && filled.pilotTank()
				.getFluidAmount() == SumpBlockEntity.PILOT_CAPACITY, "The pilot line filled a full pan: " + held(filled));
			helper.succeed();
		});
	}

	@GameTest(template = "empty_large", batch = "pack-pipes", timeoutTicks = 300)
	public static void underPipesPhysicsNothingRunsOutOfASumpsSides(GameTestHelper helper) {
		if (CompatChecks.absent(helper, MOD))
			return;
		BlockPos beside = new BlockPos(8, 4, 4);
		SumpBlockEntity first = pan(helper, beside, 300);
		FluidTankBlockEntity east = tank(helper, beside.east(2), 0);
		pipe(helper, beside.east(), Direction.Axis.X);
		FluidTankBlockEntity west = tank(helper, beside.west(2), 0);
		pipe(helper, beside.west(), Direction.Axis.X);
		helper.runAfterDelay(100, () -> {
			helper.assertTrue(holdsAll(first, 300) && inTank(east) == 0 && inTank(west) == 0,
				"Nothing ran into the tanks: " + held(first));
			helper.succeed();
		});
	}

	@GameTest(template = "empty_large", batch = "pack-pipes", timeoutTicks = 400)
	public static void underPipesPhysicsAPumpDrawsUsedOilFromASumpsSide(GameTestHelper helper) {
		if (CompatChecks.absent(helper, MOD))
			return;
		// Level with the pan, and lifted from under it into a tank that stands higher than the pan
		BlockPos at = new BlockPos(8, 4, 8);
		SumpBlockEntity side = pan(helper, at, SumpBlockEntity.USED_CAPACITY);
		FluidTankBlockEntity level = tank(helper, at.east(4), 0);
		pump(helper, at.east(2), Direction.EAST);
		BlockPos low = new BlockPos(8, 8, 20);
		SumpBlockEntity under = pan(helper, low, SumpBlockEntity.USED_CAPACITY);
		bend(helper, low.below(), Direction.UP, Direction.EAST);
		pump(helper, low.below()
			.east(2), Direction.EAST);
		bend(helper, low.below()
			.east(4), Direction.WEST, Direction.UP);
		pipe(helper, low.east(4), Direction.Axis.Y);
		FluidTankBlockEntity higher = tank(helper, low.east(4)
			.above(), 0);
		// The pipes hold some themselves, so the pans are topped up as an oil exchange would
		EveryTick.run(helper, () -> {
			for (SumpBlockEntity sump : new SumpBlockEntity[] { side, under })
				sump.usedTank()
					.fill(new FluidStack(CEFluids.USED_OIL.get()
						.getSource(), 5), FluidAction.EXECUTE);
		});
		helper.runAfterDelay(300, () -> {
			for (FluidTankBlockEntity tank : new FluidTankBlockEntity[] { level, higher })
				helper.assertTrue(CEFluids.isUsedOil(tank.getTankInventory()
					.getFluid()) && inTank(tank) > SumpBlockEntity.USED_CAPACITY, "The pump moved used oil: " + inTank(tank));
			for (SumpBlockEntity sump : new SumpBlockEntity[] { side, under })
				helper.assertTrue(sump.tank()
					.getFluidAmount() == SumpBlockEntity.CAPACITY && sump.coolantTank()
						.getFluidAmount() == SumpBlockEntity.COOLANT_CAPACITY, "Nothing else left the pan: " + held(sump));
			helper.succeed();
		});
	}

	/** Used oil that only turns up once the pump has long found nothing to draw, as an oil exchange makes it. */
	@GameTest(template = "empty_large", batch = "pack-pipes", timeoutTicks = 700)
	public static void underPipesPhysicsAPumpDrawsUsedOilMadeLater(GameTestHelper helper) {
		if (CompatChecks.absent(helper, MOD))
			return;
		BlockPos at = new BlockPos(8, 4, 8);
		SumpBlockEntity sump = pan(helper, at, 0);
		FluidTankBlockEntity tank = tank(helper, at.east(4), 0);
		pump(helper, at.east(2), Direction.EAST);
		helper.runAfterDelay(150, () -> {
			helper.assertTrue(inTank(tank) == 0, "Only used oil is drawn: " + inTank(tank));
			sump.usedTank()
				.fill(usedOil(SumpBlockEntity.USED_CAPACITY), FluidAction.EXECUTE);
		});
		// And again, after the first lot is gone and the line has gone quiet
		helper.runAfterDelay(350, () -> {
			helper.assertTrue(sump.usedTank()
				.isEmpty(), "The first used oil was drawn: " + held(sump) + ", tank " + inTank(tank));
			sump.usedTank()
				.fill(usedOil(300), FluidAction.EXECUTE);
		});
		helper.runAfterDelay(550, () -> {
			helper.assertTrue(sump.usedTank()
				.isEmpty(), "The second used oil was drawn: " + held(sump) + ", tank " + inTank(tank));
			helper.assertTrue(sump.tank()
				.getFluidAmount() == SumpBlockEntity.CAPACITY, "The oil stayed: " + held(sump));
			helper.succeed();
		});
	}

	/** A pump set straight against a pan's side, and one drawing from its top. */
	@GameTest(template = "empty_large", batch = "pack-pipes", timeoutTicks = 400)
	public static void underPipesPhysicsAPumpDrawsFromAPanItTouches(GameTestHelper helper) {
		if (CompatChecks.absent(helper, MOD))
			return;
		BlockPos touching = new BlockPos(8, 4, 8);
		// The pan goes where the pump's own near pipe went, so the pump touches it
		pump(helper, touching.east(), Direction.EAST);
		SumpBlockEntity first = pan(helper, touching, SumpBlockEntity.USED_CAPACITY);
		FluidTankBlockEntity beside = tank(helper, touching.east(3), 0);
		BlockPos top = new BlockPos(8, 4, 20);
		SumpBlockEntity second = pan(helper, top, SumpBlockEntity.USED_CAPACITY);
		bend(helper, top.above(), Direction.DOWN, Direction.EAST);
		pump(helper, top.above()
			.east(2), Direction.EAST);
		FluidTankBlockEntity above = tank(helper, top.above()
			.east(4), 0);
		helper.runAfterDelay(300, () -> {
			helper.assertTrue(first.usedTank()
				.isEmpty(), "A touching pump drew the used oil: " + held(first) + ", tank " + inTank(beside));
			helper.assertTrue(second.usedTank()
				.isEmpty(), "A pump drew from the top: " + held(second) + ", tank " + inTank(above));
			helper.succeed();
		});
	}

	/** A pan with little in it, its surface well under the pipe, still gives a pump its used oil from the side and the top. */
	@GameTest(template = "empty_large", batch = "pack-pipes", timeoutTicks = 400)
	public static void underPipesPhysicsAPumpDrawsUsedOilFromALowPan(GameTestHelper helper) {
		if (CompatChecks.absent(helper, MOD))
			return;
		BlockPos at = new BlockPos(8, 4, 8);
		SumpBlockEntity side = emptyPan(helper, at, 100);
		FluidTankBlockEntity level = tank(helper, at.east(4), 0);
		pump(helper, at.east(2), Direction.EAST);
		BlockPos top = new BlockPos(8, 4, 20);
		SumpBlockEntity above = emptyPan(helper, top, 100);
		bend(helper, top.above(), Direction.DOWN, Direction.EAST);
		pump(helper, top.above()
			.east(2), Direction.EAST);
		FluidTankBlockEntity higher = tank(helper, top.above()
			.east(4), 0);
		for (SumpBlockEntity sump : new SumpBlockEntity[] { side, above })
			sump.tank()
				.fill(oil(200), FluidAction.EXECUTE);
		helper.runAfterDelay(300, () -> {
			helper.assertTrue(side.usedTank()
				.isEmpty(), "Drawn from the side: " + held(side) + ", tank " + inTank(level));
			helper.assertTrue(above.usedTank()
				.isEmpty(), "Drawn from the top: " + held(above) + ", tank " + inTank(higher));
			helper.succeed();
		});
	}

	/**
	 * An oil change left to run: fresh oil piped down into the pan, a pump taking the used oil off its side, and the exchange
	 * turning one into the other a trickle at a time, as a running engine does.
	 */
	@GameTest(template = "empty_large", batch = "pack-pipes", timeoutTicks = 900)
	public static void underPipesPhysicsAnOilChangeRunsByItself(GameTestHelper helper) {
		if (CompatChecks.absent(helper, MOD))
			return;
		BlockPos at = new BlockPos(8, 4, 8);
		SumpBlockEntity sump = emptyPan(helper, at, 0);
		sump.exchange.setValue(SumpBlockEntity.EXCHANGE_RATES.length - 1);
		FluidTankBlockEntity fresh = tank(helper, at.above()
			.west(), 0);
		fresh.getTankInventory()
			.fill(oil(8000), FluidAction.EXECUTE);
		bend(helper, at.above(), Direction.DOWN, Direction.WEST);
		FluidTankBlockEntity spent = tank(helper, at.east(4), 0);
		pump(helper, at.east(2), Direction.EAST);
		double[] swapped = new double[1];
		EveryTick.run(helper, () -> swapped[0] += sump.exchange(1 / 20.0));
		helper.runAfterDelay(800, () -> {
			helper.assertTrue(swapped[0] >= 100, "The exchange kept going: " + swapped[0] + " mB, " + held(sump));
			helper.assertTrue(CEFluids.isUsedOil(spent.getTankInventory()
				.getFluid()) && inTank(spent) + sump.usedTank()
					.getFluidAmount() <= swapped[0] && sump.usedTank()
						.getFluidAmount() < 20,
				"The pump kept the pan's used oil down: " + held(sump) + ", tank " + inTank(spent) + " of " + swapped[0]);
			helper.assertTrue(sump.tank()
				.getFluidAmount() >= SumpBlockEntity.CAPACITY - 10, "Fresh oil kept coming: " + held(sump));
			helper.succeed();
		});
	}

	/** A joined row gives all its used oil to a pump on any one of its pans. */
	@GameTest(template = "empty_large", batch = "pack-pipes", timeoutTicks = 500)
	public static void underPipesPhysicsAPumpDrawsARowsUsedOil(GameTestHelper helper) {
		if (CompatChecks.absent(helper, MOD))
			return;
		BlockPos at = new BlockPos(8, 4, 8);
		SumpBlockEntity[] row = new SumpBlockEntity[3];
		for (int i = 0; i < row.length; i++)
			row[i] = pan(helper, at.south(i), SumpBlockEntity.USED_CAPACITY);
		FluidTankBlockEntity tank = tank(helper, at.south(2)
			.east(4), 0);
		pump(helper, at.south(2)
			.east(2), Direction.EAST);
		helper.runAfterDelay(400, () -> {
			for (SumpBlockEntity sump : row)
				helper.assertTrue(sump.usedTank()
					.isEmpty() && sump.tank()
						.getFluidAmount() == SumpBlockEntity.CAPACITY, "The row gave its used oil alone: " + held(sump)
							+ ", tank " + inTank(tank));
			helper.succeed();
		});
	}

	/**
	 * A pan with a line on its side as well: a pump under it still gets its used oil, whether the other line is being pumped full
	 * or goes nowhere.
	 */
	@GameTest(template = "empty_large", batch = "pack-pipes", timeoutTicks = 500)
	public static void underPipesPhysicsAPumpDrawsFromUnderAPanPipedBeside(GameTestHelper helper) {
		if (CompatChecks.absent(helper, MOD))
			return;
		BlockPos filling = new BlockPos(8, 5, 8);
		SumpBlockEntity filled = pan(helper, filling, 300);
		tank(helper, filling.west(4), 0).getTankInventory()
			.fill(oil(8000), FluidAction.EXECUTE);
		pump(helper, filling.west(2), Direction.EAST);
		BlockPos stub = new BlockPos(8, 5, 20);
		SumpBlockEntity stubbed = pan(helper, stub, 300);
		pipe(helper, stub.west(), Direction.Axis.X);
		SumpBlockEntity[] pans = { filled, stubbed };
		FluidTankBlockEntity[] drawn = new FluidTankBlockEntity[pans.length];
		BlockPos[] at = { filling, stub };
		for (int i = 0; i < at.length; i++) {
			BlockPos under = at[i].below();
			bend(helper, under, Direction.UP, Direction.EAST);
			pump(helper, under.east(2), Direction.EAST);
			drawn[i] = tank(helper, under.east(4), 0);
		}
		helper.runAfterDelay(300, () -> {
			for (int i = 0; i < pans.length; i++)
				helper.assertTrue(pans[i].usedTank()
					.isEmpty() && holdsAll(pans[i], 0) && CEFluids.isUsedOil(drawn[i].getTankInventory()
						.getFluid()), "The pump drew the used oil alone: " + held(pans[i]) + ", tank " + inTank(drawn[i]));
			helper.succeed();
		});
	}

	/** The walk itself, which needs none of the mod. */
	@GameTest(template = "empty_large", batch = "pack-pipes", timeoutTicks = 100)
	public static void onlyAPumpSuckingOnALineIsFound(GameTestHelper helper) {
		BlockPos sucking = new BlockPos(8, 4, 4);
		emptyPan(helper, sucking, 0);
		pump(helper, sucking.east(2), Direction.EAST);
		BlockPos pushing = new BlockPos(8, 4, 10);
		emptyPan(helper, pushing, 0);
		pump(helper, pushing.east(2), Direction.WEST);
		BlockPos stopped = new BlockPos(8, 4, 16);
		emptyPan(helper, stopped, 0);
		pipe(helper, stopped.east(), Direction.Axis.X);
		helper.setBlock(stopped.east(2), AllBlocks.MECHANICAL_PUMP.getDefaultState()
			.setValue(PumpBlock.FACING, Direction.EAST));
		BlockPos bent = new BlockPos(8, 6, 22);
		emptyPan(helper, bent, 0);
		bend(helper, bent.below(), Direction.UP, Direction.EAST);
		pump(helper, bent.below()
			.east(2), Direction.EAST);
		BlockPos valved = new BlockPos(8, 4, 28);
		emptyPan(helper, valved, 0);
		BlockState valve = AllBlocks.FLUID_VALVE.getDefaultState()
			.setValue(FluidValveBlock.FACING, Direction.UP);
		if (FluidValveBlock.getPipeAxis(valve) != Direction.Axis.X)
			valve = valve.cycle(FluidValveBlock.AXIS_ALONG_FIRST_COORDINATE);
		BlockState shut = valve.setValue(FluidValveBlock.ENABLED, false);
		pump(helper, valved.east(3), Direction.EAST);
		helper.runAfterDelay(20, () -> {
			helper.assertTrue(sucks(helper, sucking, Direction.EAST), "A pump pulling along the line");
			helper.assertTrue(!sucks(helper, sucking, Direction.WEST), "A face with no line");
			helper.assertTrue(!sucks(helper, pushing, Direction.EAST), "A pump pushing into the pan");
			helper.assertTrue(!sucks(helper, stopped, Direction.EAST), "A pump that is not turning");
			helper.assertTrue(sucks(helper, bent, Direction.DOWN), "A pump past a bend");
			// Set and asked in one tick: with Pipes'n Physics a fresh valve soon opens itself
			helper.setBlock(valved.east(), shut);
			helper.assertTrue(!sucks(helper, valved, Direction.EAST), "A pump past a shut valve");
			helper.setBlock(valved.east(), shut.setValue(FluidValveBlock.ENABLED, true));
			helper.assertTrue(sucks(helper, valved, Direction.EAST), "A pump past an open valve");
			helper.succeed();
		});
	}

	/** Another mod's pump, which the walk does not know by sight, is known by its suction: written here as a pump writes it. */
	@GameTest(template = "empty_large", batch = "pack-pipes", timeoutTicks = 100)
	public static void aPumpOfAnotherKindIsFoundByItsSuction(GameTestHelper helper) {
		BlockPos at = new BlockPos(8, 4, 4);
		emptyPan(helper, at, 0);
		pipe(helper, at.east(), Direction.Axis.X);
		pipe(helper, at.east(2), Direction.Axis.X);
		helper.runAfterDelay(5, () -> {
			FluidTransportBehaviour far = FluidPropagator.getPipe(helper.getLevel(), helper.absolutePos(at.east(2)));
			helper.assertTrue(!sucks(helper, at, Direction.EAST), "A line with no pressure");
			// Pressure out of the face towards the pan is a pump pushing into it
			far.addPressure(Direction.WEST, false, 16);
			helper.assertTrue(!sucks(helper, at, Direction.EAST), "A line pushed towards the pan");
			far.wipePressure();
			far.addPressure(Direction.WEST, true, 16);
			helper.assertTrue(sucks(helper, at, Direction.EAST), "A line sucked from the pan");
			far.wipePressure();
			helper.succeed();
		});
	}

	private static boolean sucks(GameTestHelper helper, BlockPos at, Direction side) {
		return PumpedLine.sucksFrom(helper.getLevel(), helper.absolutePos(at), side);
	}

	@GameTest(template = "empty_large", batch = "pack-pipes", timeoutTicks = 300)
	public static void underPipesPhysicsUsedOilDrainsFromBelowASump(GameTestHelper helper) {
		if (CompatChecks.absent(helper, MOD))
			return;
		BlockPos at = new BlockPos(8, 4, 8);
		SumpBlockEntity sump = pan(helper, at, 300);
		FluidTankBlockEntity below = tank(helper, at.below(2), 0);
		pipe(helper, at.below(), Direction.Axis.Y);
		helper.runAfterDelay(100, () -> {
			helper.assertTrue(CEFluids.isUsedOil(below.getTankInventory()
				.getFluid()) && inTank(below) == 300, "The used oil ran out underneath: " + inTank(below));
			helper.assertTrue(holdsAll(sump, 0), "The oil and coolant stayed: " + held(sump));
			helper.succeed();
		});
	}
}
