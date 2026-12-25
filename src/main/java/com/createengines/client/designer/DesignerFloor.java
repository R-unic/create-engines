package com.createengines.client.designer;

import java.util.List;

import org.joml.Matrix4f;

import com.createengines.content.pack.designer.DesignerGrid;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;

/**
 * What the designer's view draws round the build: the sheet it stands on with its grid, the letters of the compass, and the outlines
 * of cells. The grid is flat strips, not lines, so it keeps its weight at every zoom and stays behind the build.
 */
final class DesignerFloor {

	/** Pixels a grid strip is wide, thin ones and every fourth. */
	private static final float THIN = 0.5f;
	private static final float THICK = 1;
	private static final int STEP = 4;

	private static final int SHEET = 0xFF26303A;
	private static final int THIN_INK = 0xFF35434F;
	private static final int THICK_INK = 0xFF4E6373;
	private static final int BORDER = DesignerSkin.BRASS_DARK;

	private DesignerFloor() {
	}

	/**
	 * The sheet and its grid, at the bottom of {@code layer}. {@code alpha} is its strength, 0 to 1, and {@code lift} the hair, up or
	 * down, that each part lies towards the viewer of the one under it: at one height they would flicker through each other.
	 */
	static void sheet(PoseStack ms, MultiBufferSource.BufferSource buffer, int layer, double scale, float alpha, float lift) {
		VertexConsumer quads = buffer.getBuffer(RenderType.debugQuads());
		Matrix4f pose = ms.last()
			.pose();
		int width = DesignerGrid.WIDTH, depth = DesignerGrid.DEPTH;
		quad(quads, pose, 0, 0, width, depth, layer - 2 * lift, SHEET, alpha);
		for (int pass = 0; pass < 2; pass++) {
			float half = (float) ((pass == 0 ? THIN : THICK) / scale) / 2;
			float y = layer - (1 - pass) * lift;
			for (int i = 1; i < width; i++)
				if (i % STEP == 0 == (pass == 1))
					quad(quads, pose, i - half, 0, i + half, depth, y, pass == 0 ? THIN_INK : THICK_INK, alpha);
			for (int i = 1; i < depth; i++)
				if (i % STEP == 0 == (pass == 1))
					quad(quads, pose, 0, i - half, width, i + half, y, pass == 0 ? THIN_INK : THICK_INK, alpha);
		}
		float edge = (float) (1.5 / scale);
		quad(quads, pose, -edge, -edge, width + edge, 0, layer, BORDER, alpha);
		quad(quads, pose, -edge, depth, width + edge, depth + edge, layer, BORDER, alpha);
		quad(quads, pose, -edge, 0, 0, depth, layer, BORDER, alpha);
		quad(quads, pose, width, 0, width + edge, depth, layer, BORDER, alpha);
		buffer.endBatch();
	}

	private static void quad(VertexConsumer quads, Matrix4f pose, float x0, float z0, float x1, float z1, float y, int colour, float alpha) {
		int r = colour >> 16 & 0xFF, g = colour >> 8 & 0xFF, b = colour & 0xFF, a = Math.round(255 * alpha);
		quads.addVertex(pose, x0, y, z0).setColor(r, g, b, a);
		quads.addVertex(pose, x0, y, z1).setColor(r, g, b, a);
		quads.addVertex(pose, x1, y, z1).setColor(r, g, b, a);
		quads.addVertex(pose, x1, y, z0).setColor(r, g, b, a);
	}

	/** N, E, S and W beside the sheet, so "Shaft: east" can be found. {@code x, y} is the middle of the view. */
	static void compass(GuiGraphics graphics, Font font, DesignerCamera camera, double x, double y, int layer) {
		double midX = DesignerGrid.WIDTH / 2.0, midZ = DesignerGrid.DEPTH / 2.0, out = 0.9;
		letter(graphics, font, "N", camera.project(midX, layer, -out), x, y);
		letter(graphics, font, "S", camera.project(midX, layer, DesignerGrid.DEPTH + out), x, y);
		letter(graphics, font, "W", camera.project(-out, layer, midZ), x, y);
		letter(graphics, font, "E", camera.project(DesignerGrid.WIDTH + out, layer, midZ), x, y);
	}

	private static void letter(GuiGraphics graphics, Font font, String letter, double[] at, double x, double y) {
		graphics.drawString(font, letter, (int) Math.round(x + at[0] - font.width(letter) / 2.0), (int) Math.round(y + at[1] - 4),
			DesignerSkin.BRASS, false);
	}

	/** Outlines of whole cells, a little proud of them by {@code out}. */
	static void cells(PoseStack ms, MultiBufferSource buffer, List<BlockPos> cells, double out, float r, float g, float b, float a) {
		VertexConsumer lines = buffer.getBuffer(RenderType.lines());
		for (BlockPos cell : cells)
			LevelRenderer.renderLineBox(ms, lines, new AABB(cell).inflate(out), r, g, b, a);
	}
}
