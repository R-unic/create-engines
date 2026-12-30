package com.createengines.compat.electric.electroenergetics;

import com.createengines.compat.electric.TerminalBehaviour;
import com.george_vi.electroenergetics.config.CEEConfigs;
import com.george_vi.electroenergetics.devices.device.DevicesSavedData;
import com.george_vi.electroenergetics.devices.device.SimulatedDevice;
import com.george_vi.electroenergetics.foundation.device.ElectricalDeviceBlock;
import com.george_vi.electroenergetics.simulation.infrastructure.InfrastructureSavedData;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BehaviourType;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/** Create: Electro Energetics' side of the terminals. */
public class ElectroTerminalBehaviour extends TerminalBehaviour {

	public static final BehaviourType<ElectroTerminalBehaviour> TYPE = new BehaviourType<>("ElectroEnergetics");

	public ElectroTerminalBehaviour(SmartBlockEntity be) {
		super(be);
	}

	@Override
	public BehaviourType<?> getType() {
		return TYPE;
	}

	/** The level's wires and devices, looked up once: asking for them every tick would make garbage for every block. */
	private InfrastructureSavedData wires;
	private DevicesSavedData devices;

	/** Registers the block's two wire points, and its device where the block was there before the mod was. */
	@Override
	public void initialize() {
		super.initialize();
		BlockState state = blockEntity.getBlockState();
		if (!(getWorld() instanceof ServerLevel level) || !(state.getBlock() instanceof ElectricalDeviceBlock<?> block))
			return;
		devices = DevicesSavedData.load(level);
		wires = InfrastructureSavedData.load(level);
		if (devices.getDevice(getPos()) == null)
			add(devices, block, getPos());
		block.ensureNodesExist(level, getPos(), state);
	}

	private static <T extends SimulatedDevice> void add(DevicesSavedData devices, ElectricalDeviceBlock<T> block, BlockPos pos) {
		devices.addDevice(block.getDevice(), pos, new CompoundTag());
	}

	private TerminalDevice device() {
		return devices == null ? null : devices.getDevice(getPos(), TerminalDevice.class);
	}

	@Override
	protected boolean connected() {
		if (wires == null)
			return false;
		var nodes = wires.getNodesAt(getPos());
		// Walked by index, and the wires read from the node itself: this is asked every tick of every block, wired or not
		for (int i = 0; i < nodes.size(); i++)
			if (!nodes.get(i).adjacency.isEmpty())
				return device() != null;
		return false;
	}

	@Override
	protected double terminalVolts() {
		return device().volts;
	}

	/** The mod's setting is the watts one FE a tick is worth. */
	@Override
	protected double fePerWattTick() {
		return 1 / CEEConfigs.server().wattFeTConversionRate.get();
	}

	@Override
	protected void changed() {
		TerminalDevice device = device();
		if (device == null)
			return;
		device.emf = emf();
		device.ohms = ohms();
	}
}
