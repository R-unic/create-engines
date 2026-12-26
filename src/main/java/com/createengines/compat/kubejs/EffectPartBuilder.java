package com.createengines.compat.kubejs;

import java.util.LinkedHashMap;
import java.util.Map;

import org.jetbrains.annotations.Nullable;

import com.createengines.engine.sim.PartEffects;
import com.createengines.registry.CEDataMaps;
import com.google.gson.JsonObject;

import dev.latvian.mods.kubejs.error.KubeRuntimeException;
import dev.latvian.mods.kubejs.generator.KubeDataGenerator;
import net.minecraft.resources.ResourceLocation;

/** A script's part that can add a part effect to its cylinder: the cylinder and the head. A flywheel has masses instead. */
public abstract class EffectPartBuilder extends PartBlockBuilder {

	private @Nullable ResourceLocation effect;
	private @Nullable JsonObject effectNumbers;

	protected EffectPartBuilder(ResourceLocation id) {
		super(id);
	}

	/**
	 * The part effect the block adds to its cylinder. Either the id of a {@code part_effects} file
	 * ({@code 'create_engines:bore'}), or the numbers themselves ({@code {compression_ratio: 1.2}}), which are then written to a
	 * file named after the block. The keys are those of {@code part_effects} files, each a scale between 0.1 and 10.
	 */
	public EffectPartBuilder partEffect(Object value) {
		effect = null;
		effectNumbers = null;
		if (value instanceof Map<?, ?> map)
			effectNumbers = numbers(map);
		else
			effect = ResourceLocation.parse(String.valueOf(value));
		return this;
	}

	/** The numbers as a part effect file, refused here and with the reason, as the game would refuse the file at a reload. */
	private JsonObject numbers(Map<?, ?> map) {
		Map<String, Double> scales = new LinkedHashMap<>();
		for (var entry : map.entrySet()) {
			if (!(entry.getValue() instanceof Number number))
				throw new KubeRuntimeException(id + ": partEffect " + entry.getKey() + " is not a number");
			scales.put(String.valueOf(entry.getKey()), number.doubleValue());
		}
		try {
			PartEffects.parse(scales);
		} catch (IllegalArgumentException refused) {
			throw new KubeRuntimeException(id + ": partEffect: " + refused.getMessage());
		}
		JsonObject json = new JsonObject();
		scales.forEach(json::addProperty);
		return json;
	}

	@Override
	public void generateData(KubeDataGenerator generator) {
		super.generateData(generator);
		ResourceLocation named = effect;
		if (effectNumbers != null) {
			generator.json(id.withPrefix("part_effects/"), effectNumbers);
			named = id;
		}
		if (named != null)
			entry(generator, CEDataMaps.PART_EFFECT, new CEDataMaps.PartEffectProperties(named));
	}
}
