package com.createengines.compat.electric.powergrid;

import com.createengines.config.CEConfig;
import com.createengines.content.battery.BatteryBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;

/**
 * Power Grid's FE Inverter takes only energy pushed into it, and a Battery only offers it to be drawn: so a Battery beside an
 * inverter's input face pushes. It gives what a wire could draw, so a reserve keeps its charge.
 */
public final class InverterFeed {

	private static final ResourceLocation INVERTER = ResourceLocation.fromNamespaceAndPath("powergrid", "fe_inverter");

	private static final Direction[] SIDES = Direction.values();
	/** The place being looked at: kept, so looking allocates nothing. Ticked on the server thread only. */
	private static final BlockPos.MutableBlockPos BESIDE = new BlockPos.MutableBlockPos();

	private InverterFeed() {
	}

	public static void tick(BatteryBlockEntity battery) {
		Level level = battery.getLevel();
		if (!(level instanceof ServerLevel) || !CEConfig.BATTERY_FEEDS_INVERTERS.get())
			return;
		for (Direction side : SIDES) {
			BlockPos beside = BESIDE.setWithOffset(battery.getBlockPos(), side);
			if (!level.isLoaded(beside) || !INVERTER.equals(BuiltInRegistries.BLOCK.getKey(level.getBlockState(beside)
				.getBlock())))
				continue;
			// The inverter answers only on its input face
			IEnergyStorage inverter = level.getCapability(Capabilities.EnergyStorage.BLOCK, beside.immutable(), side.getOpposite());
			if (inverter == null || !inverter.canReceive())
				continue;
			IEnergyStorage bank = battery.energyOutput();
			int offered = bank.extractEnergy(Integer.MAX_VALUE, true);
			if (offered <= 0)
				return;
			int room = Math.max(0, Math.min(offered, inverter.receiveEnergy(offered, true)));
			if (room > 0)
				inverter.receiveEnergy(bank.extractEnergy(room, false), false);
		}
	}
}
