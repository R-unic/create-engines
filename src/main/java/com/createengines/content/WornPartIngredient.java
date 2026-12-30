package com.createengines.content;

import java.util.stream.Stream;

import com.createengines.registry.CERecipes;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.crafting.ICustomIngredient;
import net.neoforged.neoforge.common.crafting.IngredientType;

/**
 * A recipe ingredient that takes one item in a band of wear: {@code {"type": "create_engines:worn_part", "item": "...", "above": 0.1,
 * "up_to": 0.35}}. The recycling recipes use it to give less back for a more worn part. With the wear mode off every part counts as new
 * (see {@link WearService#recycleWear}), so only the band from 0 matches.
 */
public record WornPartIngredient(Item item, double above, double upTo) implements ICustomIngredient {

	/** Below any wear there is, so that a band with no lower bound takes a new part. */
	public static final double FROM_NEW = -1;

	public static final MapCodec<WornPartIngredient> CODEC = RecordCodecBuilder.mapCodec(instance -> instance
		.group(BuiltInRegistries.ITEM.byNameCodec()
			.fieldOf("item")
			.forGetter(WornPartIngredient::item),
			Codec.DOUBLE.optionalFieldOf("above", FROM_NEW)
				.forGetter(WornPartIngredient::above),
			Codec.DOUBLE.optionalFieldOf("up_to", 1.0)
				.forGetter(WornPartIngredient::upTo))
		.apply(instance, WornPartIngredient::new));

	@Override
	public boolean test(ItemStack stack) {
		if (!stack.is(item))
			return false;
		double wear = WearService.recycleWear(stack);
		return wear > above && wear <= upTo;
	}

	/** What a recipe viewer shows: a part at the worn end of the band, so the four recipes can be told apart by their wear bar. */
	@Override
	public Stream<ItemStack> getItems() {
		ItemStack shown = new ItemStack(item);
		return Stream.of(above < 0 ? shown : WearService.withWear(shown, upTo));
	}

	@Override
	public boolean isSimple() {
		return false;
	}

	@Override
	public IngredientType<?> getType() {
		return CERecipes.WORN_PART.get();
	}
}
