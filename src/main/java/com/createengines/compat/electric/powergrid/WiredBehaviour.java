package com.createengines.compat.electric.powergrid;

import org.patryk3211.powergrid.electricity.base.ElectricBehaviour;
import org.patryk3211.powergrid.electricity.base.IElectricEntity;

import com.createengines.content.pack.DesignLevel;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;

/**
 * Power Grid's behaviour, kept out of its circuit for a block packed into an engine: that block's world is never ticked or
 * unloaded as far as Power Grid knows, so the network it would make for it would be held for good.
 */
final class WiredBehaviour extends ElectricBehaviour {

	<T extends SmartBlockEntity & IElectricEntity> WiredBehaviour(T be) {
		super(be);
	}

	private boolean packed() {
		return getWorld() instanceof DesignLevel;
	}

	@Override
	public void initialize() {
		if (!packed())
			super.initialize();
	}

	@Override
	public void unload() {
		if (!packed())
			super.unload();
	}

	@Override
	public void remove() {
		if (!packed())
			super.remove();
	}
}
