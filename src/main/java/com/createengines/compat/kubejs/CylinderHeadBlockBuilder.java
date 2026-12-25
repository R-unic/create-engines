package com.createengines.compat.kubejs;

import com.createengines.CreateEngines;
import com.createengines.api.PartBlocks;
import com.createengines.content.EngineGlow;
import com.createengines.content.head.CylinderHeadBlock;
import com.createengines.content.head.HeadModels;

import dev.latvian.mods.kubejs.client.VariantBlockStateGenerator;
import dev.latvian.mods.kubejs.generator.KubeAssetGenerator;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;

/**
 * {@code event.create('my_head', 'create_engines:cylinder_head')}: a cylinder head of a pack's own. It has a model for each
 * combination of fitted parts, each the plain head's with the script's textures ({@code side}, {@code top}, {@code panel},
 * {@code deck}, {@code cover}), so an injector or a plug shows as it does on the mod's head.
 */
public class CylinderHeadBlockBuilder extends EffectPartBuilder {

	private static final boolean[] NO_YES = {false, true};

	public CylinderHeadBlockBuilder(ResourceLocation id) {
		super(id);
	}

	@Override
	public Block createObject() {
		return part(PartBlocks.cylinderHead(createProperties()));
	}

	@Override
	public BlockBehaviour.Properties createProperties() {
		return super.createProperties()
			.lightLevel(EngineGlow::light);
	}

	/** The block's own model is the bare head's; each fitted one sits in a folder of the block's name. */
	private ResourceLocation modelName(String suffix) {
		return suffix.isEmpty() ? id : id.withSuffix("/" + suffix);
	}

	@Override
	protected void generateBlockState(VariantBlockStateGenerator generator) {
		for (Direction facing : Direction.values())
			for (boolean injector : NO_YES)
				for (boolean plug : NO_YES)
					for (boolean assist : NO_YES)
						for (boolean coil : NO_YES)
							for (boolean plasma : NO_YES) {
								ResourceLocation model = modelName(HeadModels.suffix(injector, plug, assist, coil, plasma))
									.withPrefix("block/");
								String key = "facing=" + facing.getSerializedName()
									+ "," + CylinderHeadBlock.HAS_INJECTOR.getName() + "=" + injector
									+ "," + CylinderHeadBlock.HAS_SPARK_PLUG.getName() + "=" + plug
									+ "," + CylinderHeadBlock.HAS_ASSIST.getName() + "=" + assist
									+ "," + CylinderHeadBlock.HAS_COIL.getName() + "=" + coil
									+ "," + CylinderHeadBlock.PLASMA.getName() + "=" + plasma;
								generator.variant(key, variant -> variant.model(model)
									.x(Turns.x(facing))
									.y(Turns.y(facing)));
							}
	}

	@Override
	protected void generateBlockModels(KubeAssetGenerator generator) {
		for (boolean injector : NO_YES)
			for (boolean plug : NO_YES)
				for (boolean assist : NO_YES)
					for (boolean coil : NO_YES)
						for (boolean plasma : NO_YES) {
							String suffix = HeadModels.suffix(injector, plug, assist, coil, plasma);
							model(generator, modelName(suffix), CreateEngines.asResource("block/cylinder_head/block"
								+ (suffix.isEmpty() ? "" : "_" + suffix)));
						}
	}
}
