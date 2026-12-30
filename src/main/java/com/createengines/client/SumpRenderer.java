package com.createengines.client;

import com.createengines.content.sump.SumpBlockEntity;
import com.createengines.content.sump.SumpOil;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;

import net.createmod.catnip.animation.AnimationTickHolder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.fluids.FluidStack;

/** The oil in a sump, seen through its windows like the fluid in a tank: see {@link SumpOil}. */
public class SumpRenderer extends SafeBlockEntityRenderer<SumpBlockEntity> {

	/** The sides of the oil, pixels in from the block's: just inside the posts' outer faces. */
	private static final float LOW = 2.25f;
	private static final float HIGH = 13.75f;

	public SumpRenderer(BlockEntityRendererProvider.Context context) {
	}

	@Override
	protected void renderSafe(SumpBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer, int light,
		int overlay) {
		FluidStack oil = be.shownOil();
		float share = be.oilShare(partialTicks);
		if (oil.isEmpty() || share < 0.001f)
			return;
		IClientFluidTypeExtensions look = IClientFluidTypeExtensions.of(oil.getFluid());
		ResourceLocation still = look.getStillTexture(oil);
		if (still == null)
			return;
		TextureAtlasSprite sprite = Minecraft.getInstance()
			.getTextureAtlas(InventoryMenu.BLOCK_ATLAS)
			.apply(still);

		int tint = look.getTintColor(oil);
		float condition = be.oilCondition();
		int red = (int) ((tint >> 16 & 0xFF) * SumpOil.darkening(condition, 0));
		int green = (int) ((tint >> 8 & 0xFF) * SumpOil.darkening(condition, 1));
		int blue = (int) ((tint & 0xFF) * SumpOil.darkening(condition, 2));
		Paint paint = new Paint(sprite, red, green, blue, light);

		float time = AnimationTickHolder.getRenderTime(be.getLevel());
		boolean turning = be.oilSlops();
		float roughness = be.oilRoughness();
		// The surface's corners: west-north, west-south, east-south, east-north
		float wn = SumpOil.corner(share, -1, -1, time, turning, roughness);
		float ws = SumpOil.corner(share, -1, 1, time, turning, roughness);
		float es = SumpOil.corner(share, 1, 1, time, turning, roughness);
		float en = SumpOil.corner(share, 1, -1, time, turning, roughness);

		VertexConsumer out = buffer.getBuffer(RenderType.cutout());
		PoseStack.Pose pose = ms.last();
		float floor = SumpOil.FLOOR;

		paint.corner(out, pose, LOW, wn, LOW, 0, 0, 0, 1, 0);
		paint.corner(out, pose, LOW, ws, HIGH, 0, 1, 0, 1, 0);
		paint.corner(out, pose, HIGH, es, HIGH, 1, 1, 0, 1, 0);
		paint.corner(out, pose, HIGH, en, LOW, 1, 0, 0, 1, 0);

		side(out, pose, paint, LOW, LOW, wn, HIGH, LOW, en, floor, 0, -1);
		side(out, pose, paint, HIGH, HIGH, es, LOW, HIGH, ws, floor, 0, 1);
		side(out, pose, paint, LOW, HIGH, ws, LOW, LOW, wn, floor, -1, 0);
		side(out, pose, paint, HIGH, LOW, en, HIGH, HIGH, es, floor, 1, 0);
	}

	/** One side of the oil, from the corner at (x0, z0) to the one at (x1, z1) as seen from outside, right to left. */
	private static void side(VertexConsumer out, PoseStack.Pose pose, Paint paint, float x0, float z0, float top0, float x1,
		float z1, float top1, float floor, int normalX, int normalZ) {
		paint.corner(out, pose, x0, top0, z0, 0, 1 - top0 / 16, normalX, 0, normalZ);
		paint.corner(out, pose, x1, top1, z1, 1, 1 - top1 / 16, normalX, 0, normalZ);
		paint.corner(out, pose, x1, floor, z1, 1, 1 - floor / 16, normalX, 0, normalZ);
		paint.corner(out, pose, x0, floor, z0, 0, 1 - floor / 16, normalX, 0, normalZ);
	}

	private record Paint(TextureAtlasSprite sprite, int red, int green, int blue, int light) {

		/** A vertex at (x, y, z) pixels, at (u, v) as shares of the sprite. */
		private void corner(VertexConsumer out, PoseStack.Pose pose, float x, float y, float z, float u, float v, int normalX,
			int normalY, int normalZ) {
			// Read off the sprite's edges, which means the same on every version of the game
			float atU = Mth.lerp(u, sprite.getU0(), sprite.getU1());
			float atV = Mth.lerp(v, sprite.getV0(), sprite.getV1());
			out.addVertex(pose, x / 16, y / 16, z / 16)
				.setColor(red, green, blue, 255)
				.setUv(atU, atV)
				.setLight(light)
				.setNormal(pose, normalX, normalY, normalZ);
		}
	}
}
