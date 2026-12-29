package com.createengines.content.display;

import org.jetbrains.annotations.Nullable;

import com.createengines.content.battery.BatteryBank;
import com.createengines.content.battery.BatteryBlockEntity;
import com.createengines.content.pack.PackReadouts;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkContext;

import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * A Display Link set against a battery: the charge of its whole bank (a lone battery is a bank of one) as a percentage or a progress bar, chosen in the link's settings like
 * the engine's other fill figures. A flat battery reads 0 and a full one 1. Set against a packed engine, it reads the batteries inside as one.
 */
public class BatteryDisplaySource extends EngineFillDisplaySource {

	@Override
	protected Float getProgress(DisplayLinkContext context) {
		return fill(context.getSourceBlockEntity());
	}

	/** How full the bank the block entity is in is, if it is a battery, or the batteries of a pack, from 0 flat to 1 full; 0 for anything else. */
	public static float fill(@Nullable BlockEntity source) {
		var bank = source instanceof BatteryBlockEntity battery ? battery.bank()
			: PackReadouts.behind(source, BatteryBlockEntity.class);
		float capacity = BatteryBank.capacity(bank);
		return capacity <= 0 ? 0f : Math.clamp(BatteryBank.charge(bank) / capacity, 0f, 1f);
	}
}
