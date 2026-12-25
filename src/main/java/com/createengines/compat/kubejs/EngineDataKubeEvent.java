package com.createengines.compat.kubejs;

import com.createengines.registry.CEDataMaps;
import com.google.gson.JsonObject;

import dev.latvian.mods.kubejs.error.KubeRuntimeException;
import dev.latvian.mods.kubejs.event.KubeEvent;
import dev.latvian.mods.kubejs.generator.KubeDataGenerator;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.registries.datamaps.DataMapType;

/**
 * {@code CreateEnginesEvents.data}: the engine's data files written from a server script, without a JSON file of the pack's
 * own. Each method takes the keys of the file it stands for (docs/DATA.md). The entries are read at the same reload as any
 * data pack's, above the mod's own files and below the pack's {@code kubejs/data} folder.
 * <p>
 * A data map entry is checked when the script runs: an unknown id or a value the game would refuse is an error naming it,
 * where a JSON file with the same mistake would lose its whole data map.
 */
public class EngineDataKubeEvent implements KubeEvent {

	private final KubeDataGenerator generator;

	public EngineDataKubeEvent(KubeDataGenerator generator) {
		this.generator = generator;
	}

	/** A fluid an engine burns, by its id, or every fluid of a tag ({@code '#c:diesel'}): a {@code fuel} data map entry. */
	public void fuel(String fluid, JsonObject properties) {
		CEDataMaps.FuelProperties fuel = read(CEDataMaps.FUEL, "fuel " + fluid, properties);
		if (fluid.startsWith("#")) {
			TagKey<Fluid> tag = TagKey.create(Registries.FLUID, ResourceLocation.parse(fluid.substring(1)));
			generator.dataMap(CEDataMaps.FUEL, file -> file.addTag(tag, fuel));
		} else {
			Fluid entry = known(BuiltInRegistries.FLUID, "fluid", fluid);
			generator.dataMap(CEDataMaps.FUEL, file -> file.add(entry, fuel));
		}
	}

	/**
	 * Retunes a whole kind of cylinder ({@code create_engines:cylinder} or {@code create_engines:precision_cylinder}) or the
	 * rotary chamber ({@code create_engines:rotor_housing}): a {@code part_stats} data map entry.
	 */
	public void partStats(String block, JsonObject scales) {
		ResourceLocation id = ResourceLocation.parse(block);
		if (!id.getNamespace()
			.equals("create_engines") || !(id.getPath()
				.equals("cylinder") || id.getPath()
					.equals("precision_cylinder")
			|| id.getPath()
				.equals("rotor_housing")))
			throw new KubeRuntimeException("partStats retunes create_engines:cylinder, create_engines:precision_cylinder or "
				+ "create_engines:rotor_housing, not " + block + "; for a block of your own use partEffect");
		blockEntry(CEDataMaps.PART_STATS, "partStats " + block, block, scales);
	}

	/** A {@code part_effects} file: a precision part's ({@code create_engines:bore}) or one of the pack's own to point a block at. */
	public void partEffects(ResourceLocation file, JsonObject scales) {
		generator.json(file.withPrefix("part_effects/"), scales);
	}

	/** Points a cylinder or head block of a pack's or an addon's own at a {@code part_effects} file. */
	public void partEffect(String block, ResourceLocation effect) {
		Block entry = known(BuiltInRegistries.BLOCK, "block", block);
		generator.dataMap(CEDataMaps.PART_EFFECT, file -> file.add(entry, new CEDataMaps.PartEffectProperties(effect)));
	}

	/** The masses of a flywheel block of a pack's or an addon's own: a {@code flywheel} data map entry. */
	public void flywheel(String block, JsonObject masses) {
		blockEntry(CEDataMaps.FLYWHEEL, "flywheel " + block, block, masses);
	}

	/** What a size of Packed Engine costs, keyed by its casing item: a {@code pack_figures} data map entry. */
	public void packFigures(String item, JsonObject figures) {
		var value = read(CEDataMaps.PACK_FIGURES, "packFigures " + item, figures);
		var entry = known(BuiltInRegistries.ITEM, "item", item);
		generator.dataMap(CEDataMaps.PACK_FIGURES, file -> file.add(entry, value));
	}

	/** A {@code cam_profiles} file: when the valves open and shut. */
	public void camProfile(ResourceLocation file, JsonObject profile) {
		generator.json(file.withPrefix("cam_profiles/"), profile);
	}

	private <T> void blockEntry(DataMapType<Block, T> type, String what, String block, JsonObject json) {
		T value = read(type, what, json);
		Block entry = known(BuiltInRegistries.BLOCK, "block", block);
		generator.dataMap(type, file -> file.add(entry, value));
	}

	private <R, T> T read(DataMapType<R, T> type, String what, JsonObject json) {
		var result = type.codec()
			.parse(generator.getRegistries()
				.json(), json);
		if (result.error()
			.isPresent())
			throw new KubeRuntimeException(what + ": " + result.error()
				.get()
				.message());
		return result.getOrThrow();
	}

	private static <T> T known(Registry<T> registry, String kind, String id) {
		ResourceLocation key = ResourceLocation.parse(id);
		if (!registry.containsKey(key))
			throw new KubeRuntimeException("There is no " + kind + " " + id);
		return registry.get(key);
	}
}
