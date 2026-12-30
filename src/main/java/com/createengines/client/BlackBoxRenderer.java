package com.createengines.client;

import com.createengines.content.blackbox.BlackBoxBlockEntity;
import com.createengines.content.blackbox.BlackBoxLamp;
import com.createengines.registry.CEPartialModels;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

/** The lamp on a Black Box's lid, in the colour its {@link BlackBoxLamp} says. */
public class BlackBoxRenderer extends SafeBlockEntityRenderer<BlackBoxBlockEntity> {

	public BlackBoxRenderer(BlockEntityRendererProvider.Context context) {
	}

	@Override
	protected void renderSafe(BlackBoxBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer, int light,
		int overlay) {
		BlackBoxLamp.Colour colour = be.lamp();
		boolean lit = BlackBoxLamp.lit(colour, AnimationTickHolder.getTicks(be.getLevel()));
		PartialModel lamp = !lit ? CEPartialModels.BLACK_BOX_LAMP
			: colour == BlackBoxLamp.Colour.STALLED ? CEPartialModels.BLACK_BOX_LAMP_RED : CEPartialModels.BLACK_BOX_LAMP_GREEN;
		CachedBuffers.partial(lamp, be.getBlockState())
			.light(lit ? LightTexture.FULL_BRIGHT : light)
			.renderInto(ms, buffer.getBuffer(RenderType.solid()));
	}
}
