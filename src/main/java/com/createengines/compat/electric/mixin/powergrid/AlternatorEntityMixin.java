package com.createengines.compat.electric.mixin.powergrid;

import java.util.List;

import org.patryk3211.powergrid.electricity.base.IElectricEntity;

import com.createengines.compat.electric.powergrid.PowerGridTerminals;
import com.createengines.content.alternator.AlternatorBlockEntity;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Puts the Alternator in Power Grid's circuit. */
@Mixin(AlternatorBlockEntity.class)
public abstract class AlternatorEntityMixin implements IElectricEntity {

	@Inject(method = "addBehaviours", at = @At("TAIL"), remap = false)
	private void createEngines$powerGridTerminals(List<BlockEntityBehaviour> behaviours, CallbackInfo ci) {
		PowerGridTerminals.add((SmartBlockEntity) (Object) this, behaviours);
	}

	@Override
	public void buildCircuit(IElectricEntity.CircuitBuilder builder) {
		PowerGridTerminals.build(builder, (SmartBlockEntity) (Object) this);
	}
}
