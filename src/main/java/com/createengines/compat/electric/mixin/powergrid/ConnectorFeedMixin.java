package com.createengines.compat.electric.mixin.powergrid;

import org.patryk3211.powergrid.electricity.deviceconnector.BridgeElectricBehaviour;

import com.createengines.compat.electric.powergrid.OwnBlocks;
import com.simibubi.create.foundation.blockEntity.behaviour.BehaviourType;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * A Device Connector facing a block with terminals becomes part of those terminals instead of pushing Forge Energy into it.
 * Facing this mod's Battery or Alternator it keeps pushing energy, as it did before they had terminals.
 */
@Mixin(value = BridgeElectricBehaviour.class, remap = false)
public abstract class ConnectorFeedMixin {

	/** The call is to the inherited static, so it is named by the class that makes it. */
	@Redirect(method = "constructBehaviours", at = @At(value = "INVOKE",
		target = "Lorg/patryk3211/powergrid/electricity/deviceconnector/BridgeElectricBehaviour;get("
			+ "Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;"
			+ "Lcom/simibubi/create/foundation/blockEntity/behaviour/BehaviourType;)"
			+ "Lcom/simibubi/create/foundation/blockEntity/behaviour/BlockEntityBehaviour;"))
	private BlockEntityBehaviour createEngines$notOurs(BlockGetter level, BlockPos pos, BehaviourType<?> type) {
		return OwnBlocks.behaviourOfOthers(level, pos, type);
	}
}
