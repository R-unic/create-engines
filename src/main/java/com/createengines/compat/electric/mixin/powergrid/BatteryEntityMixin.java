package com.createengines.compat.electric.mixin.powergrid;

import java.util.List;

import org.patryk3211.powergrid.electricity.base.IElectricEntity;

import com.createengines.compat.electric.powergrid.InverterFeed;
import com.createengines.compat.electric.powergrid.PowerGridTerminals;
import com.createengines.content.battery.BatteryBlockEntity;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Puts the Battery in Power Grid's circuit. */
@Mixin(BatteryBlockEntity.class)
public abstract class BatteryEntityMixin implements IElectricEntity {

	@Inject(method = "addBehaviours", at = @At("TAIL"), remap = false)
	private void createEngines$powerGridTerminals(List<BlockEntityBehaviour> behaviours, CallbackInfo ci) {
		PowerGridTerminals.add((SmartBlockEntity) (Object) this, behaviours);
	}

	@Override
	public void buildCircuit(IElectricEntity.CircuitBuilder builder) {
		PowerGridTerminals.build(builder, (SmartBlockEntity) (Object) this);
	}

	@Inject(method = "tick", at = @At("TAIL"), remap = false)
	private void createEngines$feedInverters(CallbackInfo ci) {
		InverterFeed.tick((BatteryBlockEntity) (Object) this);
	}
}
