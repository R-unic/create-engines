package com.createengines.client.designer;

import java.util.List;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import com.createengines.content.pack.designer.DesignerGrid;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;

/**
 * What the designer's view draws round the build: the sheet it stands on with its grid, and the outlines of cells. The grid is flat
 * strips, not lines, so it keeps its weight at every zoom and stays behind the build.
 */
final class DesignerFloor {

	/** Pixels a grid strip is wide, thin ones and every fourth. */
	private static final float THIN = 0.5f;
	private static final float THICK = 1;
	private static final int STEP = 4;
	/** Pixels an outline is wide, and the cells it is drawn towards the viewer so as not to flicker against the faces it runs along. */
	private static final float EDGE = 1;
	private static final float PROUD = 0.03f;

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

	/** The floor of one cell, a frame and a faint fill: where a block would be put. */
	static void square(PoseStack ms, MultiBufferSource buffer, DesignerCamera camera, BlockPos cell, int colour) {
		VertexConsumer quads = buffer.getBuffer(RenderType.debugQuads());
		Matrix4f pose = ms.last()
			.pose();
		float x = cell.getX(), z = cell.getZ(), y = cell.getY() + (camera.pitch() >= 0 ? 0.04f : -0.04f);
		float edge = (float) (EDGE / camera.scale());
		float alpha = (colour >>> 24) / 255f;
		quad(quads, pose, x, z, x + 1, z + 1, y - (camera.pitch() >= 0 ? 0.01f : -0.01f), colour, alpha * 0.25f);
		quad(quads, pose, x, z, x + 1, z + edge, y, colour, alpha);
		quad(quads, pose, x, z + 1 - edge, x + 1, z + 1, y, colour, alpha);
		quad(quads, pose, x, z, x + edge, z + 1, y, colour, alpha);
		quad(quads, pose, x + 1 - edge, z, x + 1, z + 1, y, colour, alpha);
	}

	/**
	 * Outlines of whole cells, a little proud of them by {@code out}, hidden where a block stands in front. Each edge is a flat strip
	 * turned to the viewer, not one of the game's lines: those are pulled a 256th of the way to the camera, which on a screen is a
	 * couple of cells, so they would show through the blocks before them.
	 */
	static void cells(PoseStack ms, MultiBufferSource buffer, DesignerCamera camera, List<BlockPos> cells, double out, int colour) {
		edges(ms, buffer, camera, cells, out, colour, 1, EDGE);
	}

	/** As {@link #cells}, twice as wide: the blocks asked after. */
	static void bold(PoseStack ms, MultiBufferSource buffer, DesignerCamera camera, List<BlockPos> cells, double out, int colour) {
		edges(ms, buffer, camera, cells, out, colour, 1, 2 * EDGE);
	}

	/** As {@link #cells}, with only a short stub of each edge at either end: a mark that leaves the block in view. */
	static void corners(PoseStack ms, MultiBufferSource buffer, DesignerCamera camera, List<BlockPos> cells, double out, int colour) {
		edges(ms, buffer, camera, cells, out, colour, 0.25f, 1.5f * EDGE);
	}

	/** The twelve edges of each cell, {@code share} of each drawn: all of it, or that much from each of its ends. */
	private static void edges(PoseStack ms, MultiBufferSource buffer, DesignerCamera camera, List<BlockPos> cells, double out, int colour,
		float share, float wide) {
		if (cells.isEmpty())
			return;
		VertexConsumer quads = buffer.getBuffer(RenderType.debugQuads());
		Matrix4f pose = ms.last()
			.pose();
		double[] eye = camera.at(0, 0, 1), middle = camera.at(0, 0, 0);
		Vector3f view = new Vector3f((float) (eye[0] - middle[0]), (float) (eye[1] - middle[1]), (float) (eye[2] - middle[2]));
		float half = (float) (wide / camera.scale()) / 2, grown = (float) out;
		for (BlockPos cell : cells)
			// Each of the twelve edges once: along each axis, at the four corners of the other two
			for (int axis = 0; axis < 3; axis++)
				for (int corner = 0; corner < 4; corner++) {
					Vector3f from = new Vector3f(cell.getX(), cell.getY(), cell.getZ()).sub(grown, grown, grown);
					int second = (axis + 1) % 3, third = (axis + 2) % 3;
					from.setComponent(second, from.get(second) + (corner & 1) * (1 + 2 * grown));
					from.setComponent(third, from.get(third) + (corner >> 1) * (1 + 2 * grown));
					Vector3f to = new Vector3f(from);
					to.setComponent(axis, to.get(axis) + 1 + 2 * grown);
					if (share >= 1)
						strip(quads, pose, view, from, to, half, colour);
					else {
						strip(quads, pose, view, from, new Vector3f(from).lerp(to, share), half, colour);
						strip(quads, pose, view, new Vector3f(to).lerp(from, share), to, half, colour);
					}
				}
	}

	/** One edge of an outline, {@code half} to each side and past each end, so the corners close. */
	private static void strip(VertexConsumer quads, Matrix4f pose, Vector3f view, Vector3f from, Vector3f to, float half, int colour) {
		Vector3f along = new Vector3f(to).sub(from)
			.normalize();
		Vector3f side = new Vector3f(along).cross(view);
		if (side.lengthSquared() < 1e-6f)
			return; // seen end on
		side.normalize(half);
		Vector3f ahead = new Vector3f(view).mul(PROUD);
		Vector3f start = new Vector3f(along).mul(-half)
			.add(from)
			.add(ahead);
		Vector3f end = new Vector3f(along).mul(half)
			.add(to)
			.add(ahead);
		vertex(quads, pose, new Vector3f(start).add(side), colour);
		vertex(quads, pose, new Vector3f(end).add(side), colour);
		vertex(quads, pose, new Vector3f(end).sub(side), colour);
		vertex(quads, pose, new Vector3f(start).sub(side), colour);
	}

	private static void vertex(VertexConsumer quads, Matrix4f pose, Vector3f at, int colour) {
		quads.addVertex(pose, at.x, at.y, at.z).setColor(colour >> 16 & 0xFF, colour >> 8 & 0xFF, colour & 0xFF, colour >>> 24);
	}
}
