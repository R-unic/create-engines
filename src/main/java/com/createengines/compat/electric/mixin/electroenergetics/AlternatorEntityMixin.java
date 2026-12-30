package com.createengines.compat.electric.mixin.electroenergetics;

import java.util.List;

import com.createengines.compat.electric.electroenergetics.ElectroTerminalBehaviour;
import com.createengines.content.alternator.AlternatorBlockEntity;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Gives the Alternator its terminals in Electro Energetics' circuit. */
@Mixin(AlternatorBlockEntity.class)
public abstract class AlternatorEntityMixin {

	@Inject(method = "addBehaviours", at = @At("TAIL"), remap = false)
	private void createEngines$electroTerminals(List<BlockEntityBehaviour> behaviours, CallbackInfo ci) {
		behaviours.add(new ElectroTerminalBehaviour((SmartBlockEntity) (Object) this));
	}
}
