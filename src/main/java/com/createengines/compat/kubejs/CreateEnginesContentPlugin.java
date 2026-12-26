package com.createengines.compat.kubejs;

import java.util.Objects;

import com.createengines.CreateEngines;

import dev.latvian.mods.kubejs.generator.KubeDataGenerator;
import dev.latvian.mods.kubejs.plugin.KubeJSPlugin;
import dev.latvian.mods.kubejs.registry.BuilderTypeRegistry;
import dev.latvian.mods.kubejs.script.ScriptType;
import net.minecraft.core.registries.Registries;

/**
 * The half of the KubeJS plugin that changes things: the block types a startup script makes ({@code create_engines:cylinder},
 * {@code create_engines:cylinder_head}, {@code create_engines:flywheel}) and the {@link CreateEnginesDataEvents data event}.
 * Its own plugin, listed beside {@link CreateEnginesKubePlugin}, because it is for 1.21.1 only: the Forge 1.20.1 build's KubeJS
 * is a different one and that build leaves it out.
 */
public class CreateEnginesContentPlugin implements KubeJSPlugin {

	@Override
	public void init() {
		// The event belongs to the group the other plugin registers, so it has to exist before any script is read
		Objects.requireNonNull(CreateEnginesDataEvents.DATA);
	}

	@Override
	public void registerBuilderTypes(BuilderTypeRegistry registry) {
		registry.of(Registries.BLOCK, blocks -> {
			blocks.add(CreateEngines.asResource("cylinder"), CylinderBlockBuilder.class, CylinderBlockBuilder::new);
			blocks.add(CreateEngines.asResource("cylinder_head"), CylinderHeadBlockBuilder.class,
				CylinderHeadBlockBuilder::new);
			blocks.add(CreateEngines.asResource("flywheel"), FlywheelBlockBuilder.class, FlywheelBlockBuilder::new);
		});
	}

	@Override
	public void generateData(KubeDataGenerator generator) {
		if (CreateEnginesDataEvents.DATA.hasListeners())
			CreateEnginesDataEvents.DATA.post(ScriptType.SERVER, new EngineDataKubeEvent(generator));
	}
}
