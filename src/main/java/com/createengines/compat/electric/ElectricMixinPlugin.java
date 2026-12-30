package com.createengines.compat.electric;

import java.util.List;
import java.util.Set;

import net.neoforged.fml.loading.LoadingModList;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/**
 * Gives this mod's Battery and Alternator the interfaces of another mod's circuit only where that mod is installed: the mixins
 * in {@code mixin.powergrid} and {@code mixin.electroenergetics} name its types, so without it they must not be applied.
 */
public class ElectricMixinPlugin implements IMixinConfigPlugin {

	private static boolean loaded(String mod) {
		return LoadingModList.get()
			.getModFileById(mod) != null;
	}

	@Override
	public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
		if (mixinClassName.contains(".mixin.powergrid."))
			return loaded("powergrid");
		if (mixinClassName.contains(".mixin.electroenergetics."))
			return loaded("electroenergetics");
		return loaded("powergrid") || loaded("electroenergetics");
	}

	@Override
	public void onLoad(String mixinPackage) {}

	@Override
	public String getRefMapperConfig() {
		return null;
	}

	@Override
	public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}

	@Override
	public List<String> getMixins() {
		return null;
	}

	@Override
	public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}

	@Override
	public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}
}
