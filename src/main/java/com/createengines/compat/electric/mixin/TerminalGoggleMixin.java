package com.createengines.compat.electric.mixin;

import java.util.List;

import com.createengines.compat.electric.TerminalBehaviour;
import com.createengines.content.alternator.AlternatorBlockEntity;
import com.createengines.content.battery.BatteryBlockEntity;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;

import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The goggle line of the wired terminals. */
@Mixin({BatteryBlockEntity.class, AlternatorBlockEntity.class})
public abstract class TerminalGoggleMixin {

	@Inject(method = "addToGoggleTooltip", at = @At("RETURN"), remap = false)
	private void createEngines$terminals(List<Component> tooltip, boolean sneaking, CallbackInfoReturnable<Boolean> result) {
		TerminalBehaviour.addToGoggles((SmartBlockEntity) (Object) this, tooltip);
	}
}
