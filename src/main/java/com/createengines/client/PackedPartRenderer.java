package com.createengines.client;

import com.createengines.content.pack.PackedEngineBlockEntity;
import com.createengines.content.pack.PackedPartBlockEntity;
import com.createengines.registry.CEPackBlocks;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;

import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;

/**
 * A casing part draws nothing while its pack is there, since the pack draws the whole design. One whose pack is gone (set down by
 * a command, or left behind) is drawn as the empty casing it gives back when broken, so that it can be seen and broken.
 */
public class PackedPartRenderer extends SafeBlockEntityRenderer<PackedPartBlockEntity> {

	public PackedPartRenderer(BlockEntityRendererProvider.Context context) {
	}

	@Override
	protected void renderSafe(PackedPartBlockEntity part, float partialTicks, PoseStack ms, MultiBufferSource buffer, int light,
		int overlay) {
		BlockPos pack = part.pack();
		if (pack != null && part.getLevel()
			.getBlockEntity(pack) instanceof PackedEngineBlockEntity)
			return;
		CachedBuffers.block(CEPackBlocks.PACKED_ENGINE.getDefaultState())
			.light(light)
			.renderInto(ms, buffer.getBuffer(RenderType.solid()));
	}
}
