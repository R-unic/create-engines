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
 * Electro Energetics' wires clipped straight onto this mod's Battery and Alternator ({@code compat/electric}), with none of its
 * bridge blocks: what arrives at the far end is measured against what left. Part of {@code runGameTestServerElectroEnergetics};
 * without the mod each test passes at once.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class ElectroEnergeticsTerminalGameTests {

	/** Where {@link ElectroEnergeticsCompatGameTests#alternator} puts its Alternator. */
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
	public static void aBatteryChargesAnotherThroughElectroEnergeticsWiresOnTheirTerminals(GameTestHelper helper) {
		if (ElectroEnergeticsCompatGameTests.absent(helper))
			return;
		BatteryBlockEntity first = battery(helper, FIRST);
		BatteryBlockEntity second = battery(helper, SECOND);
		first.charge(first.capacity());
		int before = energy(first);
		helper.runAtTickTime(5, () -> ElectroEnergeticsCompatGameTests.wire(helper, FIRST, SECOND));
		helper.runAtTickTime(400, () -> {
			int taken = before - energy(first);
			int gained = energy(second);
			org.slf4j.LoggerFactory.getLogger(ElectroEnergeticsTerminalGameTests.class)
				.info("Electro Energetics terminals: {} FE left the first battery, {} FE reached the second", taken, gained);
			CompatChecks.settle(helper, "electroenergetics.terminals-battery", gained <= 0 ? "nothing arrived"
				: gained > taken ? "energy came out larger: " + taken + " taken, " + gained + " gained" : null);
		});
	}

	@GameTest(template = "empty", timeoutTicks = 500)
	public static void anAlternatorChargesABatteryThroughElectroEnergeticsWiresOnItsTerminals(GameTestHelper helper) {
		if (ElectroEnergeticsCompatGameTests.absent(helper))
			return;
		ElectroEnergeticsCompatGameTests.alternator(helper);
		BatteryBlockEntity far = battery(helper, FAR);
		helper.runAtTickTime(5, () -> ElectroEnergeticsCompatGameTests.wire(helper, ALTERNATOR, FAR));
		helper.runAtTickTime(400, () -> {
			org.slf4j.LoggerFactory.getLogger(ElectroEnergeticsTerminalGameTests.class)
				.info("Electro Energetics terminals: {} FE reached a battery from the Alternator", energy(far));
			CompatChecks.settle(helper, "electroenergetics.terminals-alternator",
				energy(far) > 0 ? null : "nothing arrived from the Alternator's terminals");
		});
	}

	@GameTest(template = "empty", timeoutTicks = 400)
	public static void aReserveBatteryGivesElectroEnergeticsWiresOnItsTerminalsNothing(GameTestHelper helper) {
		if (ElectroEnergeticsCompatGameTests.absent(helper))
			return;
		BatteryBlockEntity first = battery(helper, FIRST);
		BatteryBlockEntity second = battery(helper, SECOND);
		first.charge(first.capacity());
		first.setReserve(true);
		int before = energy(first);
		helper.runAtTickTime(5, () -> ElectroEnergeticsCompatGameTests.wire(helper, FIRST, SECOND));
		helper.runAtTickTime(300, () -> {
			var results = new LinkedHashMap<String, String>();
			results.put("electroenergetics.terminals-reserve", energy(first) == before && energy(second) == 0 ? null
				: "a reserve gave " + (before - energy(first)) + " FE to a wire");
			CompatChecks.settleAll(helper, results);
		});
	}
}
