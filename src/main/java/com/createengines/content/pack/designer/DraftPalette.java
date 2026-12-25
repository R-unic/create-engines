package com.createengines.content.pack.designer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

import com.createengines.CreateEngines;
import com.createengines.registry.CECreativeOrder;
import com.createengines.registry.CECreativeTabs;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

/**
 * What a draft can be built from: this mod's parts, as the creative tab orders them, and whatever the {@code draft_parts} item
 * tag adds (Create's shafts, cogwheels and pipes, another mod's). A pack or an addon adds to it with the tag.
 */
public final class DraftPalette {

	public static final TagKey<Item> PARTS = TagKey.create(Registries.ITEM, CreateEngines.asResource("draft_parts"));

	/** This mod's items that are no part of an engine. */
	private static final Set<String> NOT_PARTS = Set.of("jerry_can", "compost_cake", "nitre", "soot", "used_oil_bucket",
		"sugar_mash_bucket", "nitre_solution_bucket", "wood_liquor_bucket", "reboiler", "column_section", "catalyst_section",
		"condenser", "compression_condenser", "dyno", "transmission", "headphones", "blueprint", "framed_blueprint",
		"bank_builder", "service_kit", "creative_service_kit", "benchtop_designer", "half_pack_casing", "quarter_pack_casing",
		"eighth_pack_casing", "engine_plan", "engine_assembly", "packed_engine");

	private DraftPalette() {
	}

	public static boolean offers(Item item) {
		return ours(item) || item.builtInRegistryHolder()
			.is(PARTS);
	}

	private static boolean ours(Item item) {
		ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
		return id.getNamespace()
			.equals(CreateEngines.MOD_ID) && !NOT_PARTS.contains(id.getPath()) && CECreativeTabs.isListed(item);
	}

	/** Everything offered: this mod's first. */
	public static List<Item> items() {
		List<Item> offered = new ArrayList<>(BuiltInRegistries.ITEM.stream()
			.filter(DraftPalette::ours)
			.sorted(Comparator.comparingInt(item -> CECreativeOrder.rank(BuiltInRegistries.ITEM.getKey(item)
				.getPath())))
			.toList());
		BuiltInRegistries.ITEM.getTagOrEmpty(PARTS)
			.forEach(holder -> {
				if (!offered.contains(holder.value()))
					offered.add(holder.value());
			});
		return offered;
	}
}
