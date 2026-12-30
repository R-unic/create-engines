package com.createengines.registry;

import static com.createengines.CreateEngines.REGISTRATE;
import static com.createengines.registry.CEBlockstates.*;

import com.createengines.content.pack.BenchtopDesignerBlock;
import com.createengines.content.pack.PackedEngineBlock;
import com.createengines.content.pack.PackedEngineItem;
import com.createengines.content.pack.PackedPartBlock;
import com.createengines.content.pack.controller.PackControllerBlock;
import com.simibubi.create.api.behaviour.display.DisplaySource;
import com.simibubi.create.foundation.data.AssetLookup;
import com.simibubi.create.foundation.data.BlockStateGen;
import com.simibubi.create.foundation.data.ModelGen;
import com.simibubi.create.foundation.data.SharedProperties;
import com.simibubi.create.foundation.data.TagGen;
import com.simibubi.create.foundation.block.ProperWaterloggedBlock;
import com.tterrag.registrate.util.entry.BlockEntry;

import net.minecraft.world.level.material.MapColor;

/**
 * The blocks of the benchtop designer (3.0, docs/ROADMAP-3.0.md). The Packed Engine is in the creative tab empty: one with a
 * design comes only from the designer or a Deployer line, and one with none does nothing. Its item carries the design, so breaking
 * a pack loses nothing.
 */
public final class CEPackBlocks {

	/** A design running at a fraction of its size, with its shaft on the face it points at. */
	public static final BlockEntry<PackedEngineBlock> PACKED_ENGINE =
		REGISTRATE.block("packed_engine", PackedEngineBlock::new)
			.initialProperties(SharedProperties::softMetal)
			.properties(p -> part(p)
				.mapColor(MapColor.METAL)
				.dynamicShape()
				.noOcclusion())
			.transform(TagGen.pickaxeOnly())
			.blockstate((c, p) -> BlockStateGen.directionalBlockIgnoresWaterlogged(c, p, s -> AssetLookup.partialBaseModel(c, p)))
			.loot(CEBlockstates::keepsDesign)
			.transform(CEBlockstates::engineReadouts)
			.transform(DisplaySource.displaySource(CEDisplaySources.SUMP_LEVELS))
			.transform(DisplaySource.displaySource(CEDisplaySources.BATTERY_CHARGE))
			.item(PackedEngineItem::new)
			.transform(ModelGen.customItemModel())
			.register();

	/** The rest of a packed engine bigger than one block: the other cells of its casing. It has no item and drops nothing itself. */
	public static final BlockEntry<PackedPartBlock> PACKED_PART =
		REGISTRATE.block("packed_engine_part", PackedPartBlock::new)
			.initialProperties(SharedProperties::softMetal)
			.properties(p -> part(p)
				.mapColor(MapColor.METAL)
				.dynamicShape()
				.noOcclusion()
				.noLootTable())
			.transform(TagGen.pickaxeOnly())
			.blockstate((c, p) -> p.getVariantBuilder(c.get())
				.forAllStatesExcept(state -> net.neoforged.neoforge.client.model.generators.ConfiguredModel.builder()
					.modelFile(p.models()
						.getExistingFile(p.modLoc("block/packed_engine/block")))
					.build(), ProperWaterloggedBlock.WATERLOGGED))
			.transform(CEBlockstates::engineReadouts)
			.transform(DisplaySource.displaySource(CEDisplaySources.SUMP_LEVELS))
			.transform(DisplaySource.displaySource(CEDisplaySources.BATTERY_CHARGE))
			.lang("Packed Engine")
			.register();

	/** The designer's model for each size, the model engine on it smaller at each. */
	private static final String[] DESIGNER_MODELS = {"block", "block_quarter", "block_eighth"};

	/** Where a design is packed: a recorded Blueprint used on it packs that engine at the size it is set to. */
	public static final BlockEntry<BenchtopDesignerBlock> BENCHTOP_DESIGNER =
		REGISTRATE.block("benchtop_designer", BenchtopDesignerBlock::new)
			.initialProperties(SharedProperties::softMetal)
			.properties(p -> p.mapColor(MapColor.METAL)
				.noOcclusion())
			.transform(TagGen.pickaxeOnly())
			.blockstate((c, p) -> p.getVariantBuilder(c.get())
				.forAllStates(state -> net.neoforged.neoforge.client.model.generators.ConfiguredModel.builder()
					.modelFile(p.models()
						.getExistingFile(p.modLoc("block/benchtop_designer/" + DESIGNER_MODELS[state.getValue(BenchtopDesignerBlock.SIZE)])))
					// The model faces north, which is 180 in a direction's own turn
					.rotationY(((int) state.getValue(BenchtopDesignerBlock.FACING)
						.toYRot() + 180) % 360)
					.build()))
			.item()
			.transform(ModelGen.customItemModel())
			.register();

	/** Takes redstone into a packed engine: {@link PackControllerBlock}. */
	public static final BlockEntry<PackControllerBlock> PACK_CONTROLLER =
		REGISTRATE.block("pack_controller", PackControllerBlock::new)
			.initialProperties(SharedProperties::softMetal)
			.properties(p -> part(p)
				.mapColor(MapColor.METAL))
			.transform(TagGen.pickaxeOnly())
			.blockstate((c, p) -> BlockStateGen.directionalBlockIgnoresWaterlogged(c, p, s -> AssetLookup.partialBaseModel(c, p)))
			.item()
			.transform(ModelGen.customItemModel())
			.register();

	public static void register() {
	}

	private CEPackBlocks() {
	}
}
