package com.createengines.compat.electric.powergrid;

import org.patryk3211.powergrid.collections.ModdedConfigs;
import org.patryk3211.powergrid.electricity.base.ElectricBehaviour;
import org.patryk3211.powergrid.electricity.base.IElectricEntity;
import org.patryk3211.powergrid.electricity.base.ITerminalPlacement;
import org.patryk3211.powergrid.electricity.base.TerminalBoundingBox;
import org.patryk3211.powergrid.electricity.sim.node.ProvidedVoltageSourceCoupling;

import com.createengines.compat.electric.TerminalBehaviour;
import com.createengines.registry.CELang;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BehaviourType;

import net.minecraft.core.Direction.Axis;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Create: Power Grid's side of the terminals: one voltage source between two of its wire terminals. */
public class PowerGridTerminals extends TerminalBehaviour {

	public static final BehaviourType<PowerGridTerminals> TYPE = new BehaviourType<>("PowerGrid");

	private PowerGridTerminals(SmartBlockEntity be) {
		super(be);
	}

	@Override
	public BehaviourType<?> getType() {
		return TYPE;
	}

	/** The terminals' behaviour, and Power Grid's own, which keeps their wires and their place in its circuit. */
	@SuppressWarnings("unchecked")
	public static <T extends SmartBlockEntity & IElectricEntity> void add(SmartBlockEntity be,
		java.util.List<com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour> behaviours) {
		behaviours.add(new PowerGridTerminals(be));
		behaviours.add(new WiredBehaviour((T) be));
	}

	/** Positive to negative: a source of this block's EMF and resistance, asked before every solve. */
	public static void build(IElectricEntity.CircuitBuilder builder, SmartBlockEntity be) {
		builder.setTerminalCount(2);
		var source = new ProvidedVoltageSourceCoupling(builder.terminalNode(0), builder.terminalNode(1), 1f);
		source.setVoltageProvider(() -> {
			PowerGridTerminals terminals = be.getBehaviour(TYPE);
			return terminals == null ? 0 : terminals.emf();
		});
		source.setResistanceProvider(() -> {
			PowerGridTerminals terminals = be.getBehaviour(TYPE);
			return (float) (terminals == null ? com.createengines.engine.sim.TerminalSource.OPEN_OHMS : terminals.ohms());
		});
		builder.add(source);
	}

	private ElectricBehaviour electric() {
		return blockEntity.getBehaviour(ElectricBehaviour.TYPE);
	}

	@Override
	protected boolean connected() {
		ElectricBehaviour electric = electric();
		// The map is empty on nearly every block, and walking an empty one would still make an iterator every tick
		if (electric == null || electric.getConnections()
			.isEmpty())
			return false;
		for (var wires : electric.getConnections()
			.values())
			if (!wires.isEmpty())
				return true;
		return false;
	}

	@Override
	protected double terminalVolts() {
		ElectricBehaviour electric = electric();
		return electric.getTerminal(0)
			.getVoltage()
			- electric.getTerminal(1)
				.getVoltage();
	}

	@Override
	protected double fePerWattTick() {
		return ModdedConfigs.server().electricity.forgeEnergyPerWatt.getF();
	}

	private static Component name(int terminal) {
		return CELang.translate(terminal == 0 ? "terminal.positive" : "terminal.negative")
			.component();
	}

	/** The battery's two posts on its lid, the brass one positive. */
	public static ITerminalPlacement batteryTerminal(int terminal) {
		double x = terminal == 0 ? 4 : 9.5;
		return new TerminalBoundingBox(name(terminal), x, 14, 6, x + 2.5, 16, 8.5);
	}

	/** Two places on the Alternator's case: on its top, or on its north side when the shaft stands upright. */
	public static ITerminalPlacement alternatorTerminal(BlockState state, int terminal) {
		double at = terminal == 0 ? 3.5 : 9.5;
		Axis axis = state.getValue(BlockStateProperties.AXIS);
		if (axis == Axis.X)
			return new TerminalBoundingBox(name(terminal), 6.5, 14, at, 9.5, 16, at + 3);
		if (axis == Axis.Z)
			return new TerminalBoundingBox(name(terminal), at, 14, 6.5, at + 3, 16, 9.5);
		return new TerminalBoundingBox(name(terminal), at, 6.5, 1, at + 3, 9.5, 3);
	}
}
