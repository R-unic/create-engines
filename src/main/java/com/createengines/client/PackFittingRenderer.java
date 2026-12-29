package com.createengines.client;

import java.util.List;

import com.createengines.content.pack.PackFittingPath;
import com.createengines.content.pack.PackFittings;
import com.createengines.content.pack.PackedEngineBlockEntity;
import com.createengines.registry.CEPartialModels;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/**
 * A packed engine's fittings as drawn ({@link PackFittings}): a flange on the casing's face and the runs in to the engine. A
 * shaft's first run turns with the shaft it takes; the cases that carry it across stand still.
 */
final class PackFittingRenderer {

	private PackFittingRenderer() {
	}

	/** Draws {@code pack}'s fittings; {@code ms} is at the pack's block and {@code from} the casing's corner from there. */
	static void draw(PackedEngineBlockEntity pack, BlockPos from, PoseStack ms, MultiBufferSource buffer, int light) {
		List<PackFittings.Fitting> all = pack.fittings()
			.all();
		if (all.isEmpty())
			return;
		ms.pushPose();
		ms.translate(from.getX(), from.getY(), from.getZ());
		for (PackFittings.Fitting fitting : all) {
			Direction inward = fitting.face()
				.getOpposite();
			part(pack, CEPartialModels.PACK_FLANGE, fitting.at(), inward, 0, 1, 1, ms, buffer, light);
			for (PackFittingPath.Run run : fitting.runs())
				run(pack, fitting.kind(), run, ms, buffer, light);
		}
		ms.popPose();
	}

	private static void run(PackedEngineBlockEntity pack, PackFittings.Kind kind, PackFittingPath.Run run, PoseStack ms,
		MultiBufferSource buffer, int light) {
		Direction.Axis axis = Direction.Axis.values()[run.axis()];
		Direction along = Direction.fromAxisAndDirection(axis,
			run.to()[run.axis()] < run.from()[run.axis()] ? Direction.AxisDirection.NEGATIVE : Direction.AxisDirection.POSITIVE);
		boolean turns = kind == PackFittings.Kind.SHAFT && run.into();
		PartialModel model = turns ? CEPartialModels.PACK_SHAFT_RUN
			: kind == PackFittings.Kind.PIPE ? CEPartialModels.PACK_PIPE_RUN : CEPartialModels.PACK_LINK_RUN;
		// In step with the shaft outside, whichever way along the axis the model lies
		float angle = turns ? KineticBlockEntityRenderer.getAngleForBe(pack, pack.getBlockPos(), axis)
			* along.getAxisDirection()
				.getStep()
			: 0;
		float thick = pack.fittings()
			.thickness();
		part(pack, model, run.from(), along, angle, turns ? 1 : thick, (float) run.length(), ms, buffer, light);
		if (!run.into()) {
			// A joint where this run turns off the one before it
			double[] corner = run.from();
			CachedBuffers.partial(CEPartialModels.PACK_JOINT, pack.getBlockState())
				.translate(corner[0], corner[1], corner[2])
				.scale(thick, thick, thick)
				.translate(-0.5, -0.5, -0.5)
				.light(light)
				.renderInto(ms, buffer.getBuffer(RenderType.solid()));
		}
	}

	/** One model, its foot at {@code at}, pointing {@code along}, {@code thick} of its girth and stretched to {@code length}. */
	private static void part(PackedEngineBlockEntity pack, PartialModel model, double[] at, Direction along, float angle, float thick,
		float length, PoseStack ms, MultiBufferSource buffer, int light) {
		CachedBuffers.partial(model, pack.getBlockState())
			.translate(at[0], at[1], at[2])
			.rotate(along.getRotation())
			.rotateY(angle)
			.scale(thick, length, thick)
			.translate(-0.5, 0, -0.5)
			.light(light)
			.renderInto(ms, buffer.getBuffer(RenderType.solid()));
	}
}
