package com.createengines.compat.electric;

import java.util.List;

import com.createengines.content.GoggleLines;
import com.createengines.content.alternator.AlternatorBlockEntity;
import com.createengines.content.battery.BatteryBlockEntity;
import com.createengines.engine.sim.TerminalElectrics;
import com.createengines.engine.sim.TerminalSource;
import com.createengines.registry.CELang;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.energy.IEnergyStorage;

/**
 * The two wire terminals of a Battery or an Alternator in another mod's circuit. Each mod's subclass reads its circuit; this
 * books what crossed the terminals against the block's own Forge Energy, so the rules of that (a reserve is not drawn on, a
 * bank its Alternator feeds takes nothing from a wire) hold for a terminal as they do for a cable.
 */
public abstract class TerminalBehaviour extends BlockEntityBehaviour {

	private static final int SYNC_INTERVAL = 10;

	protected final TerminalSource source = new TerminalSource();
	private double regulated = TerminalElectrics.ALTERNATOR_VOLTS;
	private boolean wired;
	/** What the goggles show, and the clients were last told. */
	private float shownVolts;
	private float shownAmps;
	private int ticks;

	protected TerminalBehaviour(SmartBlockEntity be) {
		super(be);
	}

	/** Whether any wire is on a terminal. Asked on the server, every tick. */
	protected abstract boolean connected();

	/** The voltage from the positive terminal to the negative in the last solve. */
	protected abstract double terminalVolts();

	/** What this mod's own bridge blocks make of a watt: Forge Energy each tick. */
	protected abstract double fePerWattTick();

	/** Called after {@link #source} has been stepped or opened, for a circuit that is told rather than asks. */
	protected void changed() {}

	public double emf() {
		return source.emf();
	}

	public double ohms() {
		return source.ohms();
	}

	/** The amps out of the positive terminal at the last tick: negative while the block is being charged. */
	public double amps() {
		return source.amps();
	}

	@Override
	public void tick() {
		super.tick();
		// A battery packed into an engine is in a world of its own, where there are no wires
		if (!(getWorld() instanceof ServerLevel))
			return;
		boolean now = connected();
		if (now)
			step();
		else if (wired) {
			source.disconnect();
			changed();
		}
		boolean was = wired;
		wired = now;
		if (now != was || ++ticks % SYNC_INTERVAL == 0 && moved())
			sync();
	}

	private void step() {
		double rate = fePerWattTick();
		if (blockEntity instanceof BatteryBlockEntity battery) {
			source.step(terminalVolts(), TerminalElectrics.batteryVolts(battery.chargeFraction()),
				TerminalElectrics.batteryOhms(battery.tier(), battery.coldness()), rate, store(battery.energyOutput()));
		} else if (blockEntity instanceof AlternatorBlockEntity alternator) {
			double most = rate > 0 ? alternator.energyPerTick() / rate : 0;
			regulated = TerminalElectrics.regulate(regulated, source.emf() * source.amps(), most);
			source.step(terminalVolts(), regulated, TerminalElectrics.ALTERNATOR_OHMS, rate, buffer(alternator));
		}
		changed();
	}

	private static TerminalSource.Store store(IEnergyStorage energy) {
		return new TerminalSource.Store() {
			@Override
			public int take(int amount) {
				return energy.extractEnergy(amount, false);
			}

			@Override
			public int give(int amount) {
				return energy.receiveEnergy(amount, false);
			}

			@Override
			public boolean canGive() {
				return energy.extractEnergy(1, true) > 0;
			}

			@Override
			public boolean canTake() {
				return energy.receiveEnergy(1, true) > 0;
			}
		};
	}

	/** An Alternator's buffer, offered only while its shaft is making something: a stopped one is an open circuit. */
	private static TerminalSource.Store buffer(AlternatorBlockEntity alternator) {
		TerminalSource.Store energy = store(alternator.energyOutput());
		return new TerminalSource.Store() {
			@Override
			public int take(int amount) {
				return energy.take(amount);
			}

			@Override
			public int give(int amount) {
				return 0;
			}

			@Override
			public boolean canGive() {
				return alternator.energyPerTick() > 0 && energy.canGive();
			}

			@Override
			public boolean canTake() {
				return false;
			}
		};
	}

	private boolean moved() {
		return Math.abs(source.volts() - shownVolts) >= 0.1 || Math.abs(source.amps() - shownAmps) >= 0.1;
	}

	private void sync() {
		shownVolts = (float) source.volts();
		shownAmps = (float) source.amps();
		blockEntity.sendData();
	}

	private String key(String name) {
		return "Terminals" + getType().getName() + name;
	}

	@Override
	public void write(CompoundTag nbt, HolderLookup.Provider registries, boolean clientPacket) {
		super.write(nbt, registries, clientPacket);
		if (!clientPacket || !wired)
			return;
		nbt.putFloat(key("Volts"), shownVolts);
		nbt.putFloat(key("Amps"), shownAmps);
	}

	@Override
	public void read(CompoundTag nbt, HolderLookup.Provider registries, boolean clientPacket) {
		super.read(nbt, registries, clientPacket);
		if (!clientPacket)
			return;
		wired = nbt.contains(key("Volts"));
		shownVolts = nbt.getFloat(key("Volts"));
		shownAmps = nbt.getFloat(key("Amps"));
	}

	/** The goggle lines of a block's wired terminals: none while nothing is wired to it. */
	public static void addToGoggles(SmartBlockEntity be, List<Component> tooltip) {
		for (BlockEntityBehaviour behaviour : be.getAllBehaviours())
			if (behaviour instanceof TerminalBehaviour terminals && terminals.wired)
				GoggleLines.add(CELang.translate("goggles.terminals", round(terminals.shownVolts), round(terminals.shownAmps))
					.style(ChatFormatting.AQUA), tooltip, 1);
	}

	private static String round(float value) {
		return String.format(java.util.Locale.ROOT, "%.1f", value);
	}
}
