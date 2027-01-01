package com.createengines;

import java.util.List;
import java.util.Set;

import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import net.neoforged.fml.loading.LoadingModList;

/**
 * Says which of the mod's mixins are applied. All are, but for the one that changes how chunks are unloaded, which only a
 * GameTest run asks for (gradle/compat-rows.gradle), and the block state one beside FerriteCore. Mixin reads this before the
 * game is there, so it names no game class (the loader's list of mods is already filled).
 */
public final class MixinGate implements IMixinConfigPlugin {

	@Override
	public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
		// FerriteCore overwrites the same method and reads neighbours its own way, for every block
		if (mixinClassName.endsWith(".StateHolderMixin"))
			return LoadingModList.get()
				.getModFileById("ferritecore") == null;
		return !mixinClassName.endsWith(".GameTestUnloadMixin") || Boolean.getBoolean("create_engines.boundedUnloads");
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
