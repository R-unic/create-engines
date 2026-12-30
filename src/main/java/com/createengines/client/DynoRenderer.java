package com.createengines.client;

import com.createengines.content.dyno.DynoBlockEntity;
import com.createengines.registry.CEPartialModels;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;

import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

/** The needle on a Dynamometer's gauge, posed by its {@link com.createengines.content.dyno.DynoNeedle}. */
public class DynoRenderer extends SafeBlockEntityRenderer<DynoBlockEntity> {

	/** The hub the needle turns on, pixels. */
	private static final float HUB_Y = 9.4f;
	private static final float HUB_Z = 13.2f;

	public DynoRenderer(BlockEntityRendererProvider.Context context) {
	}

	@Override
	protected void renderSafe(DynoBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer, int light,
		int overlay) {
		ms.pushPose();
		ms.translate(0.5, HUB_Y / 16, HUB_Z / 16);
		ms.mulPose(Axis.ZP.rotationDegrees(be.needle()
			.angle(partialTicks)));
		ms.translate(-0.5, -HUB_Y / 16, -HUB_Z / 16);
		CachedBuffers.partial(CEPartialModels.DYNO_NEEDLE, be.getBlockState())
			.light(light)
			.renderInto(ms, buffer.getBuffer(RenderType.solid()));
		ms.popPose();
	}
}
