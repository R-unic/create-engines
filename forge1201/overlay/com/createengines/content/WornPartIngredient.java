package com.createengines.content;

import java.util.stream.Stream;

import com.google.gson.JsonObject;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.common.crafting.AbstractIngredient;
import net.minecraftforge.common.crafting.CraftingHelper;
import net.minecraftforge.common.crafting.IIngredientSerializer;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Hand-ported (Forge 47 ingredients are classes with serializers): takes one item in a band of wear,
 * {@code {"type": "create_engines:worn_part", "item": "...", "above": 0.1, "up_to": 0.35}}, the same JSON as the main build's.
 */
public final class WornPartIngredient extends AbstractIngredient {

	/** Below any wear there is, so that a band with no lower bound takes a new part. */
	public static final double FROM_NEW = -1;

	private final Item item;
	private final double above;
	private final double upTo;

	public WornPartIngredient(Item item, double above, double upTo) {
		super(Stream.of(new Ingredient.ItemValue(shown(item, above, upTo))));
		this.item = item;
		this.above = above;
		this.upTo = upTo;
	}

	/** What a recipe viewer shows: a part at the worn end of the band. */
	private static ItemStack shown(Item item, double above, double upTo) {
		ItemStack stack = new ItemStack(item);
		return above < 0 ? stack : WearService.withWear(stack, upTo);
	}

	@Override
	public boolean test(ItemStack stack) {
		if (stack == null || !stack.is(item))
			return false;
		double wear = WearService.recycleWear(stack);
		return wear > above && wear <= upTo;
	}

	@Override
	public boolean isSimple() {
		return false;
	}

	@Override
	public IIngredientSerializer<? extends Ingredient> getSerializer() {
		return Serializer.INSTANCE;
	}

	@Override
	public JsonObject toJson() {
		JsonObject json = new JsonObject();
		json.addProperty("type", CraftingHelper.getID(Serializer.INSTANCE)
			.toString());
		json.addProperty("item", ForgeRegistries.ITEMS.getKey(item)
			.toString());
		json.addProperty("above", above);
		json.addProperty("up_to", upTo);
		return json;
	}

	public static final class Serializer implements IIngredientSerializer<WornPartIngredient> {

		public static final Serializer INSTANCE = new Serializer();

		@Override
		public WornPartIngredient parse(JsonObject json) {
			return new WornPartIngredient(GsonHelper.getAsItem(json, "item"), GsonHelper.getAsDouble(json, "above", FROM_NEW),
				GsonHelper.getAsDouble(json, "up_to", 1));
		}

		@Override
		public WornPartIngredient parse(FriendlyByteBuf buffer) {
			return new WornPartIngredient(buffer.readRegistryIdUnsafe(ForgeRegistries.ITEMS), buffer.readDouble(), buffer.readDouble());
		}

		@Override
		public void write(FriendlyByteBuf buffer, WornPartIngredient ingredient) {
			buffer.writeRegistryIdUnsafe(ForgeRegistries.ITEMS, ingredient.item);
			buffer.writeDouble(ingredient.above);
			buffer.writeDouble(ingredient.upTo);
		}
	}
}
