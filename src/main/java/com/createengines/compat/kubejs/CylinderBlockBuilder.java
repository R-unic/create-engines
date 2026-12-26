package com.createengines.compat.kubejs;

import com.createengines.CreateEngines;
import com.createengines.api.PartBlocks;
import com.createengines.content.CasingStyle;
import com.createengines.content.Encasing;

import dev.latvian.mods.kubejs.client.VariantBlockStateGenerator;
import dev.latvian.mods.kubejs.generator.KubeAssetGenerator;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;

/**
 * {@code event.create('my_cylinder', 'create_engines:cylinder')}: a cylinder of a pack's own. Its model is the plain
 * cylinder's ({@code frame}, {@code rim} and {@code glass} textures), turned along the bore, and the plain casing cube once a
 * player clads it.
 */
public class CylinderBlockBuilder extends EffectPartBuilder {

	public CylinderBlockBuilder(ResourceLocation id) {
		super(id);
	}

	@Override
	public Block createObject() {
		return part(PartBlocks.cylinder(createProperties()));
	}

	@Override
	protected void generateBlockState(VariantBlockStateGenerator generator) {
		ResourceLocation bore = id.withPrefix("block/");
		for (Direction facing : Direction.values()) {
			String turned = "facing=" + facing.getSerializedName() + "," + Encasing.ENCASED.getName() + "=";
			generator.variant(turned + false, variant -> variant.model(bore)
				.x(Turns.x(facing))
				.y(Turns.y(facing)));
			for (CasingStyle style : Encasing.STYLE.getPossibleValues()) {
				ResourceLocation casing = CreateEngines.asResource("block/" + style.modelFolder() + "/block");
				generator.variant(turned + true + "," + Encasing.STYLE.getName() + "=" + style.getSerializedName(),
					variant -> variant.model(casing)
						.x(Turns.x(facing))
						.y(Turns.y(facing)));
			}
		}
	}

	@Override
	protected void generateBlockModels(KubeAssetGenerator generator) {
		model(generator, id, CreateEngines.asResource("block/cylinder/block"));
	}
}
