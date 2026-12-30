package com.createengines.gametest;

import java.util.LinkedHashMap;

import com.createengines.CreateEngines;
import com.createengines.content.battery.BatteryBlockEntity;
import com.createengines.engine.sim.BatteryEnergy;
import com.createengines.registry.CEBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Power Grid's wires clipped straight onto this mod's Battery and Alternator ({@code compat/electric}), with none of its
 * bridge blocks: what arrives at the far end is measured against what left. Part of {@code runGameTestServerPowerGrid};
 * without the mod each test passes at once.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class PowerGridTerminalGameTests {

	/** Where {@link PowerGridCompatGameTests#alternator} puts its Alternator. */
	private static final BlockPos ALTERNATOR = new BlockPos(2, 1, 2);
	private static final BlockPos FIRST = new BlockPos(1, 1, 4);
	private static final BlockPos SECOND = new BlockPos(5, 1, 4);
	private static final BlockPos FAR = new BlockPos(5, 1, 2);

	private static BatteryBlockEntity battery(GameTestHelper helper, BlockPos at) {
		helper.setBlock(at, CEBlocks.BATTERY.getDefaultState());
		return helper.getBlockEntity(at);
	}

	private static int energy(BatteryBlockEntity battery) {
		return BatteryEnergy.toEnergy(battery.charge());
	}

	@GameTest(template = "empty", timeoutTicks = 500)
	public static void aBatteryChargesAnotherThroughPowerGridWiresOnTheirTerminals(GameTestHelper helper) {
		if (PowerGridCompatGameTests.absent(helper))
			return;
		BatteryBlockEntity first = battery(helper, FIRST);
		BatteryBlockEntity second = battery(helper, SECOND);
		first.charge(first.capacity());
		int before = energy(first);
		helper.runAtTickTime(5, () -> PowerGridCompatGameTests.wire(helper, FIRST, SECOND));
		helper.runAtTickTime(400, () -> {
			int taken = before - energy(first);
			int gained = energy(second);
			org.slf4j.LoggerFactory.getLogger(PowerGridTerminalGameTests.class)
				.info("Power Grid terminals: {} FE left the first battery, {} FE reached the second", taken, gained);
			CompatChecks.settle(helper, "powergrid.terminals-battery", gained <= 0 ? "nothing arrived"
				: gained > taken ? "energy came out larger: " + taken + " taken, " + gained + " gained" : null);
		});
	}

	@GameTest(template = "empty", timeoutTicks = 500)
	public static void anAlternatorChargesABatteryThroughPowerGridWiresOnItsTerminals(GameTestHelper helper) {
		if (PowerGridCompatGameTests.absent(helper))
			return;
		PowerGridCompatGameTests.alternator(helper);
		BatteryBlockEntity far = battery(helper, FAR);
		helper.runAtTickTime(5, () -> PowerGridCompatGameTests.wire(helper, ALTERNATOR, FAR));
		helper.runAtTickTime(400, () -> {
			org.slf4j.LoggerFactory.getLogger(PowerGridTerminalGameTests.class)
				.info("Power Grid terminals: {} FE reached a battery from the Alternator", energy(far));
			CompatChecks.settle(helper, "powergrid.terminals-alternator",
				energy(far) > 0 ? null : "nothing arrived from the Alternator's terminals");
		});
	}

	@GameTest(template = "empty", timeoutTicks = 400)
	public static void aReserveBatteryGivesPowerGridWiresOnItsTerminalsNothing(GameTestHelper helper) {
		if (PowerGridCompatGameTests.absent(helper))
			return;
		BatteryBlockEntity first = battery(helper, FIRST);
		BatteryBlockEntity second = battery(helper, SECOND);
		first.charge(first.capacity());
		first.setReserve(true);
		int before = energy(first);
		helper.runAtTickTime(5, () -> PowerGridCompatGameTests.wire(helper, FIRST, SECOND));
		helper.runAtTickTime(300, () -> {
			var results = new LinkedHashMap<String, String>();
			results.put("powergrid.terminals-reserve", energy(first) == before && energy(second) == 0 ? null
				: "a reserve gave " + (before - energy(first)) + " FE to a wire");
			CompatChecks.settleAll(helper, results);
		});
	}

	/** Power Grid's inverter only takes what is pushed, so a Battery on its input face pushes, but not out of a reserve. */
	@GameTest(template = "empty", timeoutTicks = 300)
	public static void aBatteryOnTheInputFaceFeedsThePowerGridInverterUnlessReserved(GameTestHelper helper) {
		if (PowerGridCompatGameTests.absent(helper))
			return;
		BatteryBlockEntity open = battery(helper, FIRST);
		BatteryBlockEntity reserve = battery(helper, SECOND);
		open.charge(open.capacity());
		reserve.charge(reserve.capacity());
		reserve.setReserve(true);
		int before = energy(open);
		PowerGridCompatGameTests.inverter(helper, FIRST.east());
		PowerGridCompatGameTests.inverter(helper, SECOND.east());
		helper.runAtTickTime(100, () -> CompatChecks.settle(helper, "powergrid.battery-feeds",
			energy(open) >= before ? "a battery on the inverter's input face gave it nothing"
				: energy(reserve) < before ? "a reserve battery fed the inverter" : null));
	}
}
