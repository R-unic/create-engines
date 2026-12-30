package com.createengines.compat.electric.mixin.powergrid;

import org.patryk3211.powergrid.electricity.base.IElectric;
import org.patryk3211.powergrid.electricity.base.ITerminalPlacement;

import com.createengines.compat.electric.powergrid.PowerGridTerminals;
import com.createengines.content.alternator.AlternatorBlock;

import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;

/** Lets Power Grid's wires clip onto the Alternator. */
@Mixin(AlternatorBlock.class)
public abstract class AlternatorBlockMixin implements IElectric {

	@Override
	public int terminalCount() {
		return 2;
	}

	@Override
	public ITerminalPlacement terminal(BlockState state, int index) {
		return PowerGridTerminals.alternatorTerminal(state, index);
	}
}
