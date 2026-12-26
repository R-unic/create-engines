package com.createengines.compat.kubejs;

import com.createengines.CreateEngines;
import com.createengines.api.PartBlocks;

import dev.latvian.mods.kubejs.block.BlockBuilder;
import dev.latvian.mods.kubejs.client.ModelGenerator;
import dev.latvian.mods.kubejs.generator.KubeAssetGenerator;
import dev.latvian.mods.kubejs.generator.KubeDataGenerator;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.registries.datamaps.DataMapType;

/**
 * What the script's cylinders, heads and flywheels share: the properties of this mod's own parts, the call that tells the mod
 * the block exists (through the addon API, {@link PartBlocks}), and the models.
 * <p>
 * The block is one of the mod's own classes, so KubeJS's callbacks on a block ({@code rightClick}, {@code randomTick} and the
 * like) are not called; its properties, tags, item and models work as for any block.
 */
public abstract class PartBlockBuilder extends BlockBuilder {

	protected PartBlockBuilder(ResourceLocation id) {
		super(id);
		hardness(3);
		resistance(6);
		requiresTool(true);
		mapColor(MapColor.METAL);
		soundType(SoundType.METAL);
		tagBlock(new ResourceLocation[] {ResourceLocation.withDefaultNamespace("mineable/pickaxe")});
	}

	/** Makes the block with the mod's own class and tells the mod about it, on the mod's own event bus. */
	protected Block part(Block block) {
		PartBlocks.register(ModList.get()
			.getModContainerById(CreateEngines.MOD_ID)
			.orElseThrow()
			.getEventBus(), this);
		return block;
	}

	@Override
	public BlockBehaviour.Properties createProperties() {
		// As every block of the mod: no full cube, and solid whatever its shape, so flowing water does not wash it away
		return super.createProperties()
			.noOcclusion()
			.forceSolidOn();
	}

	protected <T> void entry(KubeDataGenerator generator, DataMapType<Block, T> type, T value) {
		generator.dataMap(type, file -> file.add(get(), value));
	}

	/**
	 * A model that is the mod's own with the script's textures on it, unless the script gave its own parent or generator
	 * (KubeJS's {@code parentModel} and {@code modelGenerator}).
	 */
	protected void model(KubeAssetGenerator generator, ResourceLocation name, ResourceLocation parent) {
		generator.blockModel(name, (ModelGenerator model) -> {
			if (modelGenerator != null) {
				modelGenerator.accept(model);
				return;
			}
			model.parent(parentModel != null ? parentModel : parent);
			model.textures(textures);
		});
	}
}
