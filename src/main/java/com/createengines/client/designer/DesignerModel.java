package com.createengines.client.designer;

import org.jetbrains.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;

import net.createmod.catnip.levelWrappers.SchematicLevel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.RenderTypeHelper;
import net.neoforged.neoforge.client.model.data.ModelData;

/**
 * A block's model drawn on the designer as the world draws it: with the model data its neighbours give it, which is what joins
 * one casing's texture to the next and puts the rims on Create's fluid pipes. The game's {@code renderSingleBlock}, made for a
 * block on its own, passes none.
 */
final class DesignerModel {

	private DesignerModel() {
	}

	/** What {@code state}'s model is told of the block standing, or about to stand, at {@code at}. */
	static ModelData data(SchematicLevel build, BlockPos at, BlockState state, @Nullable BlockEntity entity) {
		return model(state).getModelData(build, at, state, entity == null ? ModelData.EMPTY : entity.getModelData());
	}

	static void draw(PoseStack ms, MultiBufferSource buffer, BlockState state, ModelData data, int light) {
		BlockRenderDispatcher blocks = Minecraft.getInstance()
			.getBlockRenderer();
		BakedModel model = model(state);
		int tint = Minecraft.getInstance()
			.getBlockColors()
			.getColor(state, null, null, 0);
		for (RenderType type : model.getRenderTypes(state, RandomSource.create(42), data))
			blocks.getModelRenderer()
				.renderModel(ms.last(), buffer.getBuffer(RenderTypeHelper.getEntityRenderType(type, false)), state, model,
					(tint >> 16 & 255) / 255f, (tint >> 8 & 255) / 255f, (tint & 255) / 255f, light, OverlayTexture.NO_OVERLAY, data, type);
	}

	private static BakedModel model(BlockState state) {
		return Minecraft.getInstance()
			.getBlockRenderer()
			.getBlockModel(state);
	}
}
