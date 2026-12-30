package com.createengines.compat.electric.mixin.powergrid;

import org.patryk3211.powergrid.electricity.base.ProxyElectricBehaviour;

import com.createengines.compat.electric.powergrid.OwnBlocks;
import com.simibubi.create.foundation.blockEntity.behaviour.BehaviourType;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * The other half of {@link ConnectorFeedMixin}: asked whose terminals it stands for, a connector facing this mod's block
 * stands for none.
 */
@Mixin(value = ProxyElectricBehaviour.class, remap = false)
public abstract class ConnectorProxyMixin {

	/** The call is to the inherited static, so it is named by the class that makes it. */
	@Redirect(method = "getMainBehaviour", at = @At(value = "INVOKE",
		target = "Lorg/patryk3211/powergrid/electricity/base/ProxyElectricBehaviour;get("
			+ "Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;"
			+ "Lcom/simibubi/create/foundation/blockEntity/behaviour/BehaviourType;)"
			+ "Lcom/simibubi/create/foundation/blockEntity/behaviour/BlockEntityBehaviour;"))
	private BlockEntityBehaviour createEngines$notOurs(BlockGetter level, BlockPos pos, BehaviourType<?> type) {
		return OwnBlocks.behaviourOfOthers(level, pos, type);
	}
}
