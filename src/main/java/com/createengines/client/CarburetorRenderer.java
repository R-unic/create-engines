package com.createengines.client;

import com.createengines.content.Encasing;
import com.createengines.content.airflow.CarburetorBlockEntity;
import com.createengines.content.airflow.CarburetorMotion;
import com.createengines.registry.CEPartialModels;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.state.BlockState;

/** A Carburetor's throttle lever and stem, posed by its {@link CarburetorMotion}. */
public class CarburetorRenderer extends SafeBlockEntityRenderer<CarburetorBlockEntity> {

	public CarburetorRenderer(BlockEntityRendererProvider.Context context) {
	}

	@Override
	protected void renderSafe(CarburetorBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer, int light,
		int overlay) {
		BlockState state = be.getBlockState();
		// Inside engine casing nothing of the carburetor shows
		if (state.hasProperty(Encasing.ENCASED) && state.getValue(Encasing.ENCASED))
			return;
		CarburetorMotion motion = be.motion();
		ms.pushPose();
		ms.translate(0.5, 0, 0.5);
		ms.mulPose(Axis.YP.rotationDegrees(motion.leverAngle(partialTicks)));
		ms.translate(-0.5, 0, -0.5);
		draw(CEPartialModels.CARBURETOR_LEVER, state, ms, buffer, light);
		ms.popPose();
		ms.pushPose();
		ms.translate(0, -motion.dip(partialTicks) / 16, 0);
		draw(CEPartialModels.CARBURETOR_STEM, state, ms, buffer, light);
		ms.popPose();
	}

	private static void draw(PartialModel part, BlockState state, PoseStack ms, MultiBufferSource buffer, int light) {
		CachedBuffers.partial(part, state)
			.light(light)
			.renderInto(ms, buffer.getBuffer(RenderType.solid()));
	}
}
