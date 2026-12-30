package com.createengines.compat.electric.electroenergetics;

import com.createengines.engine.sim.TerminalSource;
import com.george_vi.electroenergetics.devices.device.DevicesSavedData;
import com.george_vi.electroenergetics.devices.device.SimulatedDevice;
import com.george_vi.electroenergetics.devices.device.SimulatedDeviceType;
import com.george_vi.electroenergetics.foundation.device.TickingElectricalDevice;
import com.george_vi.electroenergetics.simulation.BridgeCollector;
import com.george_vi.electroenergetics.simulation.SimulationResults;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/**
 * A source between the block's two wire points. Its EMF and resistance are told it by the block's behaviour, and the voltage
 * the solve leaves is told back, so the circuit's thread never touches the block.
 */
public class TerminalDevice extends SimulatedDevice implements TickingElectricalDevice {

	volatile double emf;
	volatile double ohms = TerminalSource.OPEN_OHMS;
	volatile double volts;

	TerminalDevice(Level level, BlockPos pos, DevicesSavedData data, SimulatedDeviceType<?> type) {
		super(level, pos, data, type);
	}

	@Override
	public void preTick(BridgeCollector collector) {
		double resistance = ohms;
		if (resistance >= TerminalSource.OPEN_OHMS)
			collector.builder(pos)
				.resistor(0, 1, TerminalSource.OPEN_OHMS);
		else
			// The mod takes the resistance before the voltage, and raises its second point over its first: ours is
			// positive at the first
			collector.builder(pos)
				.voltageSourceWithResistance(1, 0, resistance, emf);
	}

	@Override
	public void postTick(SimulationResults results) {
		volts = results.getVoltageAt(pos, 0, 1);
	}
}
