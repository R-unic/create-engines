package com.createengines.content.pack.controller;

import com.createengines.CreateEngines;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.INamedIconOptions;
import com.simibubi.create.foundation.gui.AllIcons;

/**
 * What a Pack Controller can be set to control: one kind of part that reads redstone. The order is saved with the block: add at
 * the end only.
 */
public enum ControlTarget implements INamedIconOptions {
	THROTTLE(AllIcons.I_PRIORITY_VERY_HIGH),
	GOVERNOR(AllIcons.I_ROTATE_CCW),
	FUEL_CUT(AllIcons.I_STOP),
	COMPRESSION_BRAKE(AllIcons.I_PAUSE),
	EXHAUST_BRAKE(AllIcons.I_DISABLE),
	TURBO(AllIcons.I_ACTIVE),
	SUPERCHARGER(AllIcons.I_PASSIVE),
	NITROUS(AllIcons.I_PLAY);

	private final AllIcons icon;

	ControlTarget(AllIcons icon) {
		this.icon = icon;
	}

	@Override
	public AllIcons getIcon() {
		return icon;
	}

	@Override
	public String getTranslationKey() {
		return CreateEngines.MOD_ID + ".pack_control." + name().toLowerCase(java.util.Locale.ROOT);
	}
}
