package com.createengines.client;

import com.createengines.content.governor.GovernorBlockEntity;
import com.createengines.content.governor.GovernorMotion;
import com.createengines.content.governor.VariableGovernorBlockEntity;
import com.createengines.registry.CEPartialModels;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

/**
 * A governor's moving parts over its casing, posed by its {@link GovernorMotion}: the spindle and its flyweights on a
 * Governor, the hand throttle on a Variable Governor.
 */
public class GovernorRenderer extends SafeBlockEntityRenderer<GovernorBlockEntity> {

	/** The hand throttle's pivot, down in the casing. */
	private static final float LEVER_Y = 11.5f;

	public GovernorRenderer(BlockEntityRendererProvider.Context context) {
	}

	/** The spindle and lever are part of the block's look, so they stay as far off as most builds are looked at from. */
	@Override
	public int getViewDistance() {
		return 128;
	}

	@Override
	protected void renderSafe(GovernorBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer, int light,
		int overlay) {
		GovernorMotion motion = be.motion();
		if (be instanceof VariableGovernorBlockEntity) {
			ms.pushPose();
			tilt(ms, 8, LEVER_Y, motion.leverAngle(partialTicks));
			draw(CEPartialModels.VARIABLE_GOVERNOR_LEVER, be, ms, buffer, light);
			ms.popPose();
			return;
		}
		float angle = motion.angle(partialTicks);
		ms.pushPose();
		turn(ms, angle);
		draw(CEPartialModels.GOVERNOR_SPINDLE, be, ms, buffer, light);
		ms.pushPose();
		ms.translate(0, motion.lift(partialTicks) * GovernorMotion.SLEEVE_RISE / 16, 0);
		draw(CEPartialModels.GOVERNOR_SLEEVE, be, ms, buffer, light);
		ms.popPose();
		for (int weight = 0; weight < 2; weight++) {
			ms.pushPose();
			turn(ms, weight * 180);
			tilt(ms, GovernorMotion.PIVOT_X, GovernorMotion.PIVOT_Y, motion.armAngle(partialTicks));
			draw(CEPartialModels.GOVERNOR_WEIGHT, be, ms, buffer, light);
			ms.popPose();
		}
		ms.popPose();
	}

	/** About the block's upright middle. */
	private static void turn(PoseStack ms, float degrees) {
		ms.translate(0.5, 0, 0.5);
		ms.mulPose(Axis.YP.rotationDegrees(degrees));
		ms.translate(-0.5, 0, -0.5);
	}

	/** About a line along z through ({@code x}, {@code y}) pixels and the block's middle. */
	private static void tilt(PoseStack ms, float x, float y, float degrees) {
		ms.translate(x / 16, y / 16, 0.5);
		ms.mulPose(Axis.ZP.rotationDegrees(degrees));
		ms.translate(-x / 16, -y / 16, -0.5);
	}

	private static void draw(PartialModel part, GovernorBlockEntity be, PoseStack ms, MultiBufferSource buffer, int light) {
		CachedBuffers.partial(part, be.getBlockState())
			.light(light)
			.renderInto(ms, buffer.getBuffer(RenderType.solid()));
	}
}
