package com.createengines.client;

import java.util.List;

import com.createengines.content.sump.SumpBlockEntity;
import com.createengines.content.sump.SumpJoin;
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
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * The oil in a sump, seen through its windows like the fluid in a tank: see {@link SumpOil}. In a line of pans it runs to the
 * block's edge on each joined side, so that it is seen as one body of oil.
 */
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

		BlockState state = be.getBlockState();
		float west = SumpJoin.joined(state, Direction.WEST) ? 0 : LOW;
		float east = SumpJoin.joined(state, Direction.EAST) ? 16 : HIGH;
		float north = SumpJoin.joined(state, Direction.NORTH) ? 0 : LOW;
		float south = SumpJoin.joined(state, Direction.SOUTH) ? 16 : HIGH;
		// The line slops as one: each corner tilts by where it lies along the whole of it
		Direction.Axis axis = SumpJoin.axis(state);
		int index = 0, length = 1;
		if (axis != null && be.getLevel() != null) {
			List<BlockPos> line = SumpJoin.line(be.getLevel()::getBlockState, be.getBlockPos());
			index = Math.max(0, line.indexOf(be.getBlockPos()));
			length = line.size();
		}
		boolean alongX = axis == Direction.Axis.X;
		boolean alongZ = axis == Direction.Axis.Z;
		float westward = alongX ? SumpOil.along(west, LOW, index, length) : -1;
		float eastward = alongX ? SumpOil.along(east, LOW, index, length) : 1;
		float northward = alongZ ? SumpOil.along(north, LOW, index, length) : -1;
		float southward = alongZ ? SumpOil.along(south, LOW, index, length) : 1;
		// The surface's corners: west-north, west-south, east-south, east-north
		float wn = SumpOil.corner(share, westward, northward, time, turning, roughness);
		float ws = SumpOil.corner(share, westward, southward, time, turning, roughness);
		float es = SumpOil.corner(share, eastward, southward, time, turning, roughness);
		float en = SumpOil.corner(share, eastward, northward, time, turning, roughness);

		VertexConsumer out = buffer.getBuffer(RenderType.cutout());
		PoseStack.Pose pose = ms.last();
		float floor = SumpOil.FLOOR;

		paint.corner(out, pose, west, wn, north, west / 16, north / 16, 0, 1, 0);
		paint.corner(out, pose, west, ws, south, west / 16, south / 16, 0, 1, 0);
		paint.corner(out, pose, east, es, south, east / 16, south / 16, 0, 1, 0);
		paint.corner(out, pose, east, en, north, east / 16, north / 16, 0, 1, 0);

		side(out, pose, paint, west, north, wn, east, north, en, floor, 0, -1);
		side(out, pose, paint, east, south, es, west, south, ws, floor, 0, 1);
		side(out, pose, paint, west, south, ws, west, north, wn, floor, -1, 0);
		side(out, pose, paint, east, north, en, east, south, es, floor, 1, 0);
	}

	/** One side of the oil, from the corner at (x0, z0) to the one at (x1, z1) as seen from outside, right to left. */
	private static void side(VertexConsumer out, PoseStack.Pose pose, Paint paint, float x0, float z0, float top0, float x1,
		float z1, float top1, float floor, int normalX, int normalZ) {
		// The texture lies where it would on a whole block, so that it runs on from pan to pan
		float u0 = (normalX == 0 ? x0 : z0) / 16;
		float u1 = (normalX == 0 ? x1 : z1) / 16;
		paint.corner(out, pose, x0, top0, z0, u0, 1 - top0 / 16, normalX, 0, normalZ);
		paint.corner(out, pose, x1, top1, z1, u1, 1 - top1 / 16, normalX, 0, normalZ);
		paint.corner(out, pose, x1, floor, z1, u1, 1 - floor / 16, normalX, 0, normalZ);
		paint.corner(out, pose, x0, floor, z0, u0, 1 - floor / 16, normalX, 0, normalZ);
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
