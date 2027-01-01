package com.createengines.client.designer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

import org.jetbrains.annotations.Nullable;
import org.lwjgl.opengl.GL11;
import org.slf4j.Logger;

import com.createengines.client.render.SparePose;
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
import net.neoforged.neoforge.client.model.data.ModelData;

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
	/** Every cell of the build that holds a block. Found once for each build shown: a frame asks for them a dozen times and more. */
	private List<BlockPos> all = List.of();
	private final DesignerPoser poser = new DesignerPoser();
	/** Pixels at the bottom of the view that something lies over: the build is centred and framed in what is left. */
	private int cover;
	/** The layer worked on, or -1 for all of them. */
	private int layer = -1;
	/** Blocks whose own renderer failed: they are left undrawn rather than tried every frame. */
	private final Set<BlockPos> broken = new HashSet<>();
	/** What each block's model is told of its neighbours, worked out once for each build shown. */
	private final Map<BlockPos, ModelData> data = new HashMap<>();
	/** One to each block of a row being drawn, so each keeps what it drew last. */
	private final List<DesignerGhost> ghosts = new ArrayList<>();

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
		all = standing(build);
		broken.clear();
		data.clear();
	}

	/**
	 * Turns the drive line for this frame: with {@code running}, on at {@code shaft} rotations a minute for the crank, else stood
	 * as built. See {@link DesignerPoser}.
	 */
	void pose(float shaft, boolean running) {
		if (build != null)
			poser.pose(build, shaft, running);
	}

	/** Something lies over this many pixels of the view's bottom. */
	void cover(int pixels) {
		cover = Math.max(0, pixels);
	}

	private double middleY() {
		return y + (height - cover) / 2.0;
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
		for (BlockPos cell : all)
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
		if (all.isEmpty())
			frame(new double[] {4, 0, 4}, new double[] {DesignerGrid.WIDTH - 4, 3, DesignerGrid.DEPTH - 4});
		else
			frame(all, 0);
	}

	/** Brings these cells into view with a little round them, showing every layer if the one worked on would hide any. */
	void focus(List<BlockPos> cells) {
		if (cells.isEmpty())
			return;
		for (BlockPos cell : cells)
			if (cell.getY() > top())
				layer = -1;
		frame(cells, 1);
	}

	private void frame(List<BlockPos> cells, double round) {
		double[] low = {99, 99, 99}, high = {-99, -99, -99};
		for (BlockPos cell : cells) {
			int[] at = {cell.getX(), cell.getY(), cell.getZ()};
			for (int i = 0; i < 3; i++) {
				low[i] = Math.min(low[i], at[i] - round);
				high[i] = Math.max(high[i], at[i] + 1 + round);
			}
		}
		frame(low, high);
	}

	private void frame(double[] low, double[] high) {
		camera.frame(low, high, width, Math.max(24, height - cover - 12));
	}

	/** The cells whose block is as asked. */
	List<BlockPos> where(Predicate<BlockState> wanted) {
		List<BlockPos> cells = new ArrayList<>();
		for (BlockPos cell : all) {
			BlockState state = standing(cell);
			if (state != null && wanted.test(state))
				cells.add(cell);
		}
		return cells;
	}

	/** How many cells the build is across, up and deep, or null with nothing standing. */
	int @Nullable [] box() {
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

	/** Whether the whole build can be slid one cell {@code way} and stay in the designer. */
	boolean room(Direction way) {
		return !all.isEmpty() && all.stream()
			.allMatch(cell -> DesignerGrid.holds(cell.relative(way)));
	}

	/** Whether any block stands in a layer. */
	boolean uses(int which) {
		for (BlockPos cell : all)
			if (cell.getY() == which)
				return true;
		return false;
	}

	private static List<BlockPos> standing(SchematicLevel build) {
		List<BlockPos> cells = new ArrayList<>();
		build.getBlockMap()
			.forEach((cell, state) -> {
				if (!state.isAir())
					cells.add(cell);
			});
		return cells;
	}

	/** Every cell that holds a block and is shown. */
	private List<BlockPos> cells() {
		List<BlockPos> cells = new ArrayList<>(all);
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
		return mouseY - middleY();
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

	private static double share(double of) {
		return Math.max(0, Math.min(1, of));
	}

	/**
	 * What the view marks on the build.
	 *
	 * @param pointed the cell to outline, if no block is about to go down
	 * @param placing the held block where it would go, one for each block of a row
	 * @param row     the cells of a row being drawn that takes no new blocks
	 * @param errors  blocks that stop the build working, outlined and pulsing
	 * @param warned  blocks that only do worse than they could, marked at their corners
	 * @param chosen  the blocks of the problem picked or pointed at in the pane, outlined through whatever stands before them
	 * @param linked  the cells a belt or chain has been run through so far
	 * @param shaft   the side the output shaft leaves by, or null
	 */
	record Marks(@Nullable BlockPos pointed, List<DesignerPlacing> placing, List<BlockPos> row, List<BlockPos> errors,
		List<BlockPos> warned, List<BlockPos> chosen, List<BlockPos> linked, @Nullable Direction shaft) {
	}

	/** Draws the sheet, the build and what is marked on it. */
	void render(GuiGraphics graphics, Font font, Marks marks) {
		graphics.enableScissor(x, y, x + width, y + height);
		PoseStack ms = graphics.pose();
		ms.pushPose();
		ms.translate(x + width / 2f, (float) middleY(), DEPTH);
		float scale = (float) camera.scale();
		ms.scale(scale, -scale, scale);
		ms.mulPose(Axis.XP.rotationDegrees((float) camera.pitch()));
		ms.mulPose(Axis.YP.rotationDegrees((float) camera.yaw()));
		ms.translate(-camera.centreX(), -camera.centreY(), -camera.centreZ());
		MultiBufferSource.BufferSource buffer = graphics.bufferSource();
		// The sheet is behind everything seen from above and in front of everything seen from below: drawn first or last to match
		boolean above = camera.pitch() >= 0;
		if (above && layer <= 0) {
			sheet(ms, buffer, 0, 1);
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
		faults(ms, buffer, marks, 0, floor() - 1);
		if (above && layer > 0)
			// Over the layers under it, so they are dimmed, and under the one worked on
			sheet(ms, buffer, layer, 0.55f);
		for (BlockPos cell : on)
			block(ms, buffer, cell);
		buffer.endBatch();
		for (int i = 0; build != null && i < marks.placing()
			.size(); i++) {
			if (ghosts.size() <= i)
				ghosts.add(new DesignerGhost(LIGHT));
			ghosts.get(i)
				.render(ms, buffer, build, marks.placing()
					.get(i));
		}
		faults(ms, buffer, marks, floor(), top());
		DesignerFloor.cells(ms, buffer, camera, marks.linked(), 0.03, 0xFF73CCFF);
		for (DesignerPlacing placing : marks.placing())
			DesignerFloor.cells(ms, buffer, camera, List.of(placing.cell()), 0.01, placing.fits() ? 0xFF99E680 : 0x99F0A050);
		if (marks.placing()
			.isEmpty() && marks.pointed() != null) {
			// An empty cell is a place on the floor, not a box in the air
			if (standing(marks.pointed()) == null)
				DesignerFloor.square(ms, buffer, camera, marks.pointed(), 0x99F2D999);
			else
				DesignerFloor.cells(ms, buffer, camera, List.of(marks.pointed()), 0.01, 0xFFF2D999);
		}
		DesignerFloor.cells(ms, buffer, camera, marks.row(), 0.01, 0x9999E680);
		buffer.endBatch();
		// Seen from below, last: it is in front of the build, and drawn any sooner it would hide the outlines
		if (!above)
			sheet(ms, buffer, floor(), 0.3f);
		if (!marks.chosen()
			.isEmpty()) {
			// The problem asked for is to be found, so nothing stands in front of its mark
			RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
			DesignerFloor.bold(ms, buffer, camera, marks.chosen(), 0.04, pulsed(0xFFFFE27A));
			buffer.endBatch();
		}
		ms.popPose();
		// Whatever the screen draws after the build, tooltips and the held stack above all, goes over it
		RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
		DesignerCompass.render(graphics, font, camera, x + width, y + height - cover, marks.shaft());
		graphics.flush();
		graphics.disableScissor();
	}

	/** The colour, breathing between half and full strength, a little over once a second. */
	private static int pulsed(int colour) {
		double swing = 0.5 + 0.5 * Math.sin(AnimationTickHolder.getRenderTime() * 0.25);
		int alpha = (int) Math.round((colour >>> 24) * (0.55 + 0.45 * swing));
		return alpha << 24 | colour & 0xFFFFFF;
	}

	/** The marks of the blocks at fault that stand in the layers from {@code low} to {@code high}. */
	private void faults(PoseStack ms, MultiBufferSource buffer, Marks marks, int low, int high) {
		DesignerFloor.cells(ms, buffer, camera, between(marks.errors(), low, high), 0.02, pulsed(0xFFF07050));
		DesignerFloor.corners(ms, buffer, camera, between(marks.warned(), low, high), 0.02, 0xD0F0C060);
	}

	private static List<BlockPos> between(List<BlockPos> cells, int low, int high) {
		return cells.stream()
			.filter(cell -> cell.getY() >= low && cell.getY() <= high)
			.toList();
	}

	private void sheet(PoseStack ms, MultiBufferSource.BufferSource buffer, int at, float alpha) {
		DesignerFloor.sheet(ms, buffer, at, camera.scale(), alpha, camera.pitch() >= 0 ? 0.01f : -0.01f);
	}

	private void block(PoseStack ms, MultiBufferSource buffer, BlockPos cell) {
		BlockPos at = DesignerGrid.at(cell);
		BlockState state = build.getBlockState(at);
		ms.pushPose();
		ms.translate(cell.getX(), cell.getY(), cell.getZ());
		BlockEntity entity = build.getBlockEntity(at);
		if (state.getRenderShape() == RenderShape.MODEL)
			DesignerModel.draw(ms, buffer, state, data.computeIfAbsent(cell, key -> DesignerModel.data(build, at, state, entity)), LIGHT);
		BlockEntityRenderer<BlockEntity> renderer = entity == null || broken.contains(cell) ? null : Minecraft.getInstance()
			.getBlockEntityRenderDispatcher()
			.getRenderer(entity);
		if (renderer != null)
			try {
				renderer.render(entity, AnimationTickHolder.getPartialTicks(), SparePose.of(ms), buffer, LIGHT, OverlayTexture.NO_OVERLAY);
			} catch (RuntimeException e) {
				LOGGER.warn("The benchtop designer leaves {} undrawn: it could not be drawn", state, e);
				broken.add(cell);
			}
		ms.popPose();
	}
}
