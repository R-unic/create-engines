package com.createengines.compat.kubejs;

import org.jetbrains.annotations.Nullable;

import com.createengines.CreateEngines;
import com.createengines.api.PartBlocks;
import com.createengines.engine.FlywheelSpec;
import com.createengines.registry.CEDataMaps;

import dev.latvian.mods.kubejs.client.VariantBlockStateGenerator;
import dev.latvian.mods.kubejs.error.KubeRuntimeException;
import dev.latvian.mods.kubejs.generator.KubeAssetGenerator;
import dev.latvian.mods.kubejs.generator.KubeDataGenerator;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;

/**
 * {@code event.create('my_flywheel', 'create_engines:flywheel').inertia(0.6, 2.0)}: a flywheel of a pack's own on the crank
 * line. One with no {@code inertia} adds nothing to an engine. Its model is the Cast Flywheel's whole wheel, upright, which
 * the mod turns with the shaft; a model of the pack's own is drawn along the Y axis the same way.
 */
public class FlywheelBlockBuilder extends PartBlockBuilder {

	private CEDataMaps.@Nullable FlywheelProperties masses;

	public FlywheelBlockBuilder(ResourceLocation id) {
		super(id);
	}

	/** The mass on the crank. */
	public FlywheelBlockBuilder inertia(double primary) {
		return inertia(primary, 0);
	}

	/** The mass on the crank, and a second behind a spring pack that only smooths the ripple, as a Dual-Mass Flywheel's. */
	public FlywheelBlockBuilder inertia(double primary, double secondary) {
		if (!(primary >= 0 && primary <= FlywheelSpec.MAX_INERTIA && secondary >= 0
			&& secondary <= FlywheelSpec.MAX_INERTIA))
			throw new KubeRuntimeException(id + ": a flywheel's inertia is from 0 to " + FlywheelSpec.MAX_INERTIA);
		masses = new CEDataMaps.FlywheelProperties(primary, secondary);
		return this;
	}

	@Override
	public Block createObject() {
		return part(PartBlocks.flywheel(createProperties()));
	}

	@Override
	public void generateData(KubeDataGenerator generator) {
		super.generateData(generator);
		if (masses != null)
			entry(generator, CEDataMaps.FLYWHEEL, masses);
	}

	@Override
	protected void generateBlockState(VariantBlockStateGenerator generator) {
		ResourceLocation wheel = id.withPrefix("block/");
		generator.variant("axis=y", variant -> variant.model(wheel));
		generator.variant("axis=x", variant -> variant.model(wheel)
			.x(90)
			.y(90));
		generator.variant("axis=z", variant -> variant.model(wheel)
			.x(90)
			.y(180));
	}

	@Override
	protected void generateBlockModels(KubeAssetGenerator generator) {
		model(generator, id, CreateEngines.asResource("block/cast_flywheel/item"));
	}
}
