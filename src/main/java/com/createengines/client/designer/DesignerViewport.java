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
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.logging.LogUtils;
import com.mojang.math.Axis;

import net.createmod.catnip.animation.AnimationTickHolder;
import net.createmod.catnip.levelWrappers.SchematicLevel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The designer's build drawn in its screen, and what the mouse points at in it. Blocks are drawn one by one, moving parts by their
 * own renderers, over the floor grid; layers above the slice are left out, of the picture and of the pointing.
 */
final class DesignerViewport {

	private static final Logger LOGGER = LogUtils.getLogger();

	private static final int LIGHT = 0xF000F0;
	/** How far towards the viewer the build is drawn, so none of it is behind the screen's own background. */
	private static final float DEPTH = 1200;

	final int x, y, width, height;
	final DesignerCamera camera = new DesignerCamera(DesignerGrid.WIDTH / 2.0, 1.5, DesignerGrid.DEPTH / 2.0);

	private @Nullable SchematicLevel build;
	/** The highest layer shown. */
	private int slice = DesignerGrid.HEIGHT - 1;
	/** Blocks whose own renderer failed: they are left undrawn rather than tried every frame. */
	private final Set<BlockPos> broken = new HashSet<>();

	DesignerViewport(int x, int y, int width, int height) {
		this.x = x;
		this.y = y;
		this.width = width;
		this.height = height;
	}

	void show(SchematicLevel build) {
		this.build = build;
		broken.clear();
	}

	boolean holds(double mouseX, double mouseY) {
		return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
	}

	int slice() {
		return slice;
	}

	void slice(int by) {
		slice = Math.max(0, Math.min(DesignerGrid.HEIGHT - 1, slice + by));
	}

	/** Every cell that holds a block and is shown. */
	private List<BlockPos> cells() {
		List<BlockPos> cells = new ArrayList<>();
		if (build != null)
			build.getBlockMap()
				.forEach((cell, state) -> {
					if (!state.isAir() && cell.getY() <= slice)
						cells.add(cell);
				});
		return cells;
	}

	/** What the mouse points at: a block, else an empty cell of the floor, else nothing. */
	DesignerEditor.@Nullable Aim aim(double mouseX, double mouseY) {
		if (build == null || !holds(mouseX, mouseY))
			return null;
		double across = mouseX - (x + width / 2.0), down = mouseY - (y + height / 2.0);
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
			if (hit != null && hit.getLocation()
				.distanceToSqr(from) < closest) {
				closest = hit.getLocation()
					.distanceToSqr(from);
				nearest = hit;
			}
		}
		if (nearest != null) {
			Vec3 within = nearest.getLocation()
				.subtract(Vec3.atLowerCornerOf(nearest.getBlockPos()));
			return new DesignerEditor.Aim(DesignerGrid.cellOf(nearest.getBlockPos()), nearest.getDirection(),
				new Vec3(share(within.x), share(within.y), share(within.z)), camera.lookYaw(), camera.lookPitch());
		}
		// The floor, seen from above
		if (near[1] <= 0 || far[1] >= near[1])
			return null;
		double along = near[1] / (near[1] - far[1]);
		double floorX = near[0] + (far[0] - near[0]) * along, floorZ = near[2] + (far[2] - near[2]) * along;
		BlockPos cell = BlockPos.containing(floorX, 0, floorZ);
		if (!DesignerGrid.holds(cell))
			return null;
		return new DesignerEditor.Aim(cell, Direction.UP, new Vec3(share(floorX - cell.getX()), 0, share(floorZ - cell.getZ())),
			camera.lookYaw(), camera.lookPitch());
	}

	private static double share(double of) {
		return Math.max(0, Math.min(1, of));
	}

	/**
	 * Draws the floor, the build, the pointed cell and the blocks at fault.
	 */
	void render(GuiGraphics graphics, DesignerEditor.@Nullable Aim pointed, List<BlockPos> offenders) {
		graphics.fill(x, y, x + width, y + height, 0xFF1D1D21);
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
		Lighting.setupFor3DItems();
		// The floor is behind everything seen from above and in front of everything seen from below: drawn first or last to match
		boolean above = camera.pitch() >= 0;
		if (above) {
			floor(ms, buffer);
			// Lines are drawn a little towards the viewer: left in the depth buffer, the floor would cut into the blocks on it
			RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
		}
		if (build != null)
			for (BlockPos cell : cells())
				block(ms, buffer, cell);
		// Every block goes down before the outlines. The block sheets are fixed buffers, which a batch's end draws after the
		// shared one the lines use: without this the outlines would be drawn first and cut into the blocks
		buffer.endBatch();
		if (!above)
			floor(ms, buffer);
		marks(ms, buffer, pointed, offenders);
		ms.popPose();
		graphics.disableScissor();
		// Whatever the screen draws after the build, tooltips and the held stack above all, goes over it
		RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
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

	private static void floor(PoseStack ms, MultiBufferSource.BufferSource buffer) {
		VertexConsumer lines = buffer.getBuffer(RenderType.lines());
		for (int i = 0; i <= DesignerGrid.WIDTH; i++)
			LevelRenderer.renderLineBox(ms, lines, new AABB(i, 0, 0, i, 0, DesignerGrid.DEPTH), 0.45f, 0.45f, 0.5f, 0.6f);
		for (int i = 0; i <= DesignerGrid.DEPTH; i++)
			LevelRenderer.renderLineBox(ms, lines, new AABB(0, 0, i, DesignerGrid.WIDTH, 0, i), 0.45f, 0.45f, 0.5f, 0.6f);
		buffer.endBatch();
	}

	/** The outlines of the blocks at fault and of the pointed cell. */
	private static void marks(PoseStack ms, MultiBufferSource.BufferSource buffer, DesignerEditor.@Nullable Aim pointed,
		List<BlockPos> offenders) {
		VertexConsumer lines = buffer.getBuffer(RenderType.lines());
		for (BlockPos cell : offenders)
			LevelRenderer.renderLineBox(ms, lines, new AABB(cell).inflate(0.02), 1f, 0.25f, 0.2f, 1f);
		if (pointed != null)
			LevelRenderer.renderLineBox(ms, lines, new AABB(pointed.cell()).inflate(0.01), 1f, 1f, 1f, 0.9f);
		buffer.endBatch();
	}
}
