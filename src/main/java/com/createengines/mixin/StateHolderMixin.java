package com.createengines.mixin;

import java.util.Map;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.createengines.state.CompactStates;
import com.google.common.collect.Table;

import net.minecraft.world.level.block.state.StateHolder;
import net.minecraft.world.level.block.state.properties.Property;

/**
 * Gives this mod's block states the small neighbour table of {@link CompactStates}, once vanilla has built its own. Left out
 * with FerriteCore installed, which replaces this method itself (see {@code MixinGate}).
 */
@Mixin(StateHolder.class)
public abstract class StateHolderMixin<O, S> {

	@Shadow
	@Final
	protected O owner;

	@Shadow
	private Table<Property<?>, Comparable<?>, S> neighbours;

	@Inject(method = "populateNeighbours", at = @At("TAIL"))
	private void create_engines$compact(Map<Map<Property<?>, Comparable<?>>, S> states, CallbackInfo ci) {
		neighbours = CompactStates.compact(owner, ((StateHolder<?, ?>) (Object) this).getValues(), states, neighbours);
	}
}
