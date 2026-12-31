package com.createengines.registry;

import static com.createengines.CreateEngines.REGISTRATE;

import com.createengines.content.pack.PackSize;
import com.createengines.content.pack.assembly.EngineAssemblyItem;
import com.createengines.content.pack.assembly.EnginePlanItem;
import com.createengines.content.pack.assembly.PackCasingItem;
import com.tterrag.registrate.util.entry.ItemEntry;

import net.minecraft.world.item.Item;

/**
 * The items of the benchtop designer (3.0, docs/ROADMAP-3.0.md): the casing each size of pack is built into, the Engine Plan the
 * designer prints, and the engine a Deployer line has only half put together.
 */
public final class CEPackItems {

	public static final ItemEntry<Item> THIRD_PACK_CASING = casingItem("third_pack_casing", "Third-Size Pack Casing", PackSize.THIRD);
	public static final ItemEntry<Item> FIFTH_PACK_CASING = casingItem("fifth_pack_casing", "Fifth-Size Pack Casing",
		PackSize.FIFTH);
	public static final ItemEntry<Item> NINTH_PACK_CASING = casingItem("ninth_pack_casing", "Ninth-Size Pack Casing", PackSize.NINTH);

	/** A design as the designer printed it: what a Deployer holds to a casing, or a player to the designer. */
	public static final ItemEntry<Item> ENGINE_PLAN = REGISTRATE.item("engine_plan", p -> (Item) new EnginePlanItem(p))
		.lang("Engine Plan")
		.model((c, p) -> p.generated(c, p.modLoc("item/engine_plan")))
		.register();

	/** A casing with some of a plan's parts fitted in it. It only comes from a Deployer. */
	public static final ItemEntry<Item> ENGINE_ASSEMBLY = REGISTRATE.item("engine_assembly", p -> (Item) new EngineAssemblyItem(p))
		.properties(p -> p.stacksTo(1))
		.lang("Engine in Assembly")
		.model((c, p) -> p.generated(c, p.modLoc("item/engine_assembly")))
		.register();

	private static ItemEntry<Item> casingItem(String id, String name, PackSize size) {
		return REGISTRATE.item(id, p -> (Item) new PackCasingItem(p, size))
			.lang(name)
			.model((c, p) -> p.generated(c, p.modLoc("item/" + id)))
			.register();
	}

	/** The casing a pack of this size is built into, and gives back. */
	public static Item casing(PackSize size) {
		return switch (size) {
			case THIRD -> THIRD_PACK_CASING.get();
			case FIFTH -> FIFTH_PACK_CASING.get();
			case NINTH -> NINTH_PACK_CASING.get();
		};
	}

	public static void register() {
	}

	private CEPackItems() {
	}
}
