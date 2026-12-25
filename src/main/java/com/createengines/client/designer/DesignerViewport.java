package com.createengines.client.designer;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.jetbrains.annotations.Nullable;
import org.lwjgl.opengl.GL11;
import org.slf4j.Logger;

import com.createengines.content.pack.designer.DesignerEditor;
import com.createengines.content.pack.designer.DesignerGrid;
import com.createengines.content.pack.designer.DesignerPlacing;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.logging.LogUtils;
import com.mojang.math.Axis;

import net.createmod.catnip.animation.AnimationTickHolder;
import net.createmod.catnip.levelWrappers.SchematicLevel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The designer's build drawn in its screen, and what the mouse points at in it. Blocks are drawn one by one, moving parts by their
 * own renderers, over the sheet they stand on. With a layer chosen, the ones above it are left out, of the picture and of the
 * pointing, and the sheet moves up to it, so a block can be put down there with nothing under it.
 */
final class DesignerViewport {

	private static final Logger LOGGER = LogUtils.getLogger();

	private static final int LIGHT = 0xF000F0;
	/** How far towards the viewer the build is drawn, so none of it is behind the screen's own background. */
	private static final float DEPTH = 1200;

	final int x, y, width, height;
	final DesignerCamera camera;

	private @Nullable SchematicLevel build;
	/** The layer worked on, or -1 for all of them. */
	private int layer = -1;
	/** Blocks whose own renderer failed: they are left undrawn rather than tried every frame. */
	private final Set<BlockPos> broken = new HashSet<>();
	private final DesignerGhost ghost = new DesignerGhost(LIGHT);

	DesignerViewport(int x, int y, int width, int height, DesignerCamera camera, int layer) {
		this.x = x;
		this.y = y;
		this.width = width;
		this.height = height;
		this.camera = camera;
		this.layer = layer;
	}

	static DesignerCamera newCamera() {
		return new DesignerCamera(DesignerGrid.WIDTH / 2.0, 1.5, DesignerGrid.DEPTH / 2.0);
	}

	void show(SchematicLevel build) {
		this.build = build;
		broken.clear();
	}

	@Nullable SchematicLevel build() {
		return build;
	}

	boolean holds(double mouseX, double mouseY) {
		return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
	}

	/** The layer worked on, counted from 0, or -1 for all of them. */
	int layer() {
		return layer;
	}

	void layer(int chosen) {
		layer = Math.max(-1, Math.min(DesignerGrid.HEIGHT - 1, chosen));
	}

	/** A layer up or down; up from the highest, or down from all of them, is the other. */
	void step(int by) {
		if (layer < 0)
			layer(by < 0 ? Math.max(0, highest()) : -1);
		else
			layer(layer + by >= DesignerGrid.HEIGHT ? -1 : Math.max(0, layer + by));
	}

	/** The highest layer with a block in it, or -1 with nothing standing. */
	int highest() {
		int top = -1;
		for (BlockPos cell : all())
			top = Math.max(top, cell.getY());
		return top;
	}

	private int top() {
		return layer < 0 ? DesignerGrid.HEIGHT - 1 : layer;
	}

	private int floor() {
		return Math.max(0, layer);
	}

	/** Puts the whole build in the view, or the sheet with nothing on it. */
	void frame() {
		double[] low = {4, 0, 4}, high = {DesignerGrid.WIDTH - 4, 3, DesignerGrid.DEPTH - 4};
		List<BlockPos> all = all();
		if (!all.isEmpty()) {
			low = new double[] {99, 99, 99};
			high = new double[] {0, 0, 0};
			for (BlockPos cell : all) {
				int[] at = {cell.getX(), cell.getY(), cell.getZ()};
				for (int i = 0; i < 3; i++) {
					low[i] = Math.min(low[i], at[i]);
					high[i] = Math.max(high[i], at[i] + 1);
				}
			}
		}
		camera.frame(low, high, width, height - 12);
	}

	/** How many cells the build is across, up and deep, or null with nothing standing. */
	int @Nullable [] box() {
		List<BlockPos> all = all();
		if (all.isEmpty())
			return null;
		int lowX = 99, lowY = 99, lowZ = 99, highX = 0, highY = 0, highZ = 0;
		for (BlockPos cell : all) {
			lowX = Math.min(lowX, cell.getX());
			lowY = Math.min(lowY, cell.getY());
			lowZ = Math.min(lowZ, cell.getZ());
			highX = Math.max(highX, cell.getX());
			highY = Math.max(highY, cell.getY());
			highZ = Math.max(highZ, cell.getZ());
		}
		return new int[] {highX - lowX + 1, highY - lowY + 1, highZ - lowZ + 1};
	}

	/** Whether any block stands in a layer. */
	boolean uses(int which) {
		for (BlockPos cell : all())
			if (cell.getY() == which)
				return true;
		return false;
	}

	private List<BlockPos> all() {
		List<BlockPos> cells = new ArrayList<>();
		if (build != null)
			build.getBlockMap()
				.forEach((cell, state) -> {
					if (!state.isAir())
						cells.add(cell);
				});
		return cells;
	}

	/** Every cell that holds a block and is shown. */
	private List<BlockPos> cells() {
		List<BlockPos> cells = all();
		cells.removeIf(cell -> cell.getY() > top());
		return cells;
	}

	/** The block in a cell, or null for an empty one. */
	@Nullable BlockState standing(BlockPos cell) {
		if (build == null)
			return null;
		BlockState state = build.getBlockMap()
			.get(cell);
		return state == null || state.isAir() ? null : state;
	}

	private double across(double mouseX) {
		return mouseX - (x + width / 2.0);
	}

	private double down(double mouseY) {
		return mouseY - (y + height / 2.0);
	}

	void zoom(double notches, double mouseX, double mouseY) {
		camera.zoom(notches, across(mouseX), down(mouseY));
	}

	/**
	 * What the mouse points at: a block, else an empty cell of the sheet, else nothing.
	 *
	 * @param placing a block is in the hand: on a chosen layer the sheet then comes before the blocks below it, since that is where
	 *                the block is to go
	 */
	DesignerEditor.@Nullable Aim aim(double mouseX, double mouseY, boolean placing) {
		if (build == null || !holds(mouseX, mouseY))
			return null;
		DesignerEditor.Aim sheet = onSheet(across(mouseX), down(mouseY));
		BlockHitResult block = onBlock(across(mouseX), down(mouseY));
		if (block == null)
			return sheet;
		BlockPos cell = DesignerGrid.cellOf(block.getBlockPos());
		if (placing && layer > 0 && sheet != null && cell.getY() < layer && standing(sheet.cell()) == null)
			return sheet;
		Vec3 within = block.getLocation()
			.subtract(Vec3.atLowerCornerOf(block.getBlockPos()));
		return new DesignerEditor.Aim(cell, block.getDirection(), new Vec3(share(within.x), share(within.y), share(within.z)),
			camera.lookYaw(), camera.lookPitch());
	}

	private @Nullable BlockHitResult onBlock(double across, double down) {
		double[] near = camera.near(across, down), far = camera.far(across, down);
		Vec3 corner = Vec3.atLowerCornerOf(DesignerGrid.at(BlockPos.ZERO));
		Vec3 from = new Vec3(near[0], near[1], near[2]).add(corner), to = new Vec3(far[0], far[1], far[2]).add(corner);
		BlockHitResult nearest = null;
		double closest = Double.MAX_VALUE;
		for (BlockPos cell : cells()) {
			BlockPos at = DesignerGrid.at(cell);
			VoxelShape shape = build.getBlockState(at)
				.getShape(build, at);
			BlockHitResult hit = (shape.isEmpty() ? Shapes.block() : shape).clip(from, to, at);
			if (hit == null)
				continue;
			double far2 = hit.getLocation()
				.distanceToSqr(from);
			if (far2 < closest) {
				closest = far2;
				nearest = hit;
			}
		}
		return nearest;
	}

	/** The cell of the sheet under a place of the view, seen from above. */
	private DesignerEditor.@Nullable Aim onSheet(double across, double down) {
		double[] at = camera.pitch() <= 0 ? null : camera.onPlane(across, down, 1, floor());
		if (at == null)
			return null;
		BlockPos cell = new BlockPos((int) Math.floor(at[0]), floor(), (int) Math.floor(at[2]));
		if (!DesignerGrid.holds(cell))
			return null;
		return new DesignerEditor.Aim(cell, Direction.UP, new Vec3(share(at[0] - cell.getX()), 0, share(at[2] - cell.getZ())),
			camera.lookYaw(), camera.lookPitch());
	}

	/** The cell the mouse is over in the plane through {@code from} that faces {@code face}, or null outside the grid. */
	@Nullable BlockPos along(BlockPos from, Direction face, double mouseX, double mouseY) {
		int axis = face.getAxis()
			.ordinal();
		int level = from.get(face.getAxis());
		double[] at = camera.onPlane(across(mouseX), down(mouseY), axis, level + 0.5);
		if (at == null)
			return null;
		at[axis] = level;
		BlockPos cell = new BlockPos((int) Math.floor(at[0]), (int) Math.floor(at[1]), (int) Math.floor(at[2]));
		return DesignerGrid.holds(cell) ? cell : null;
	}

	private static double share(double of) {
		return Math.max(0, Math.min(1, of));
	}

	/**
	 * Draws the sheet, the build, what is pointed at and the blocks at fault.
	 *
	 * @param pointed the cell to outline, if no block is about to go down
	 * @param placing the held block where it would go
	 * @param laying  the cells a row being laid still has to fill
	 * @param linked  the cells a belt or chain has been run through so far
	 */
	void render(GuiGraphics graphics, Font font, @Nullable BlockPos pointed, @Nullable DesignerPlacing placing, List<BlockPos> laying,
		List<BlockPos> offenders, List<BlockPos> linked) {
		graphics.enableScissor(x, y, x + width, y + height);
		PoseStack ms = graphics.pose();
		ms.pushPose();
		ms.translate(x + width / 2f, y + height / 2f, DEPTH);
		float scale = (float) camera.scale();
		ms.scale(scale, -scale, scale);
		ms.mulPose(Axis.XP.rotationDegrees((float) camera.pitch()));
		ms.mulPose(Axis.YP.rotationDegrees((float) camera.yaw()));
		ms.translate(-camera.centreX(), -camera.centreY(), -camera.centreZ());
		MultiBufferSource.BufferSource buffer = graphics.bufferSource();
		// The sheet is behind everything seen from above and in front of everything seen from below: drawn first or last to match
		boolean above = camera.pitch() >= 0;
		if (above && layer <= 0) {
			sheet(graphics, font, ms, buffer, 0, 1);
			// Left in the depth buffer, the sheet would cut into the blocks on it
			RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
		}
		Lighting.setupFor3DItems();
		List<BlockPos> below = new ArrayList<>(), on = new ArrayList<>();
		for (BlockPos cell : cells())
			(cell.getY() < floor() ? below : on).add(cell);
		for (BlockPos cell : below)
			block(ms, buffer, cell);
		// Every block goes down before the outlines. The block sheets are fixed buffers, which a batch's end draws after the
		// shared one the outlines use: without this an outline would be drawn first and cut into the blocks
		buffer.endBatch();
		// Marked before the layer's sheet goes over them, which dims their outlines with them
		faults(ms, buffer, offenders.stream()
			.filter(cell -> cell.getY() < floor())
			.toList());
		if (above && layer > 0)
			// Over the layers under it, so they are dimmed, and under the one worked on
			sheet(graphics, font, ms, buffer, layer, 0.55f);
		for (BlockPos cell : on)
			block(ms, buffer, cell);
		buffer.endBatch();
		if (placing != null && build != null)
			ghost.render(ms, buffer, build, placing);
		faults(ms, buffer, offenders.stream()
			.filter(cell -> cell.getY() >= floor() && cell.getY() <= top())
			.toList());
		DesignerFloor.cells(ms, buffer, camera, linked, 0.03, 0xFF73CCFF);
		if (placing != null)
			DesignerFloor.cells(ms, buffer, camera, List.of(placing.cell()), 0.01, placing.fits() ? 0xFF99E680 : 0xFFFF594D);
		else if (pointed != null)
			DesignerFloor.cells(ms, buffer, camera, List.of(pointed), 0.01, 0xFFF2D999);
		DesignerFloor.cells(ms, buffer, camera, laying, 0.01, 0x9999E680);
		buffer.endBatch();
		// Seen from below, last: it is in front of the build, and drawn any sooner it would hide the outlines
		if (!above)
			sheet(graphics, font, ms, buffer, floor(), 0.3f);
		ms.popPose();
		graphics.disableScissor();
		// Whatever the screen draws after the build, tooltips and the held stack above all, goes over it
		RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
	}

	/** The red outlines of the blocks at fault. */
	private void faults(PoseStack ms, MultiBufferSource buffer, List<BlockPos> cells) {
		DesignerFloor.cells(ms, buffer, camera, cells, 0.02, 0xFFFF4D38);
	}

	private void sheet(GuiGraphics graphics,Font font, PoseStack ms, MultiBufferSource.BufferSource buffer, int at, float alpha) {
		DesignerFloor.sheet(ms, buffer, at, camera.scale(), alpha, camera.pitch() >= 0 ? 0.01f : -0.01f);
		// The letters face the viewer, so they are drawn on the screen, not on the sheet
		ms.pushPose();
		ms.setIdentity();
		DesignerFloor.compass(graphics, font, camera, x + width / 2.0, y + height / 2.0, at);
		graphics.flush();
		ms.popPose();
	}

	private void block(PoseStack ms, MultiBufferSource buffer, BlockPos cell) {
		BlockPos at = DesignerGrid.at(cell);
		BlockState state = build.getBlockState(at);
		ms.pushPose();
		ms.translate(cell.getX(), cell.getY(), cell.getZ());
		if (state.getRenderShape() == RenderShape.MODEL)
			Minecraft.getInstance()
				.getBlockRenderer()
				.renderSingleBlock(state, ms, buffer, LIGHT, OverlayTexture.NO_OVERLAY);
		BlockEntity entity = build.getBlockEntity(at);
		BlockEntityRenderer<BlockEntity> renderer = entity == null || broken.contains(cell) ? null : Minecraft.getInstance()
			.getBlockEntityRenderDispatcher()
			.getRenderer(entity);
		if (renderer != null)
			try {
				renderer.render(entity, AnimationTickHolder.getPartialTicks(), ms, buffer, LIGHT, OverlayTexture.NO_OVERLAY);
			} catch (RuntimeException e) {
				LOGGER.warn("The benchtop designer leaves {} undrawn: it could not be drawn", state, e);
				broken.add(cell);
			}
		ms.popPose();
	}
}
