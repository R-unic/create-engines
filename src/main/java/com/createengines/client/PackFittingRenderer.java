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
 * A packed engine's fittings as drawn ({@link PackFittings}): a flange on the casing's face, the runs in to the engine, a
 * joint at each turn and a collar where they go in. A pipe's are more pipe; a shaft's are shafts, turning with the one
 * outside, through small gearboxes; a starter's and a controller's are a conduit.
 */
final class PackFittingRenderer {

	/** The models one kind of fitting is drawn from. */
	private record Look(PartialModel flange, PartialModel run, PartialModel joint, PartialModel end) {
	}

	private PackFittingRenderer() {
	}

	/** Draws {@code pack}'s fittings; {@code ms} is at the pack's block and {@code from} the casing's corner from there. */
	static void draw(PackedEngineBlockEntity pack, BlockPos from, PoseStack ms, MultiBufferSource buffer, int light) {
		List<PackFittings.Fitting> all = pack.fittings()
			.all();
		if (all.isEmpty())
			return;
		float thick = pack.fittings()
			.thickness();
		ms.pushPose();
		ms.translate(from.getX(), from.getY(), from.getZ());
		for (PackFittings.Fitting fitting : all) {
			Look look = look(fitting.kind());
			Direction inward = fitting.face()
				.getOpposite();
			stretched(pack, look.flange(), fitting.at(), inward, 0, 1, 1, ms, buffer, light);
			List<PackFittingPath.Run> runs = fitting.runs();
			for (PackFittingPath.Run run : runs) {
				run(pack, fitting.kind(), look, run, thick, ms, buffer, light);
				// A joint where this run turns off the one before it
				if (!run.into())
					knuckle(pack, look.joint(), run.from(), along(run), thick, ms, buffer, light);
			}
			if (!runs.isEmpty()) {
				PackFittingPath.Run last = runs.get(runs.size() - 1);
				knuckle(pack, look.end(), last.to(), along(last), thick, ms, buffer, light);
			}
		}
		ms.popPose();
	}

	private static Look look(PackFittings.Kind kind) {
		return switch (kind) {
			case PIPE -> new Look(CEPartialModels.PACK_PIPE_FLANGE, CEPartialModels.PACK_PIPE_RUN, CEPartialModels.PACK_PIPE_JOINT,
				CEPartialModels.PACK_PIPE_END);
			case SHAFT -> new Look(CEPartialModels.PACK_SHAFT_FLANGE, CEPartialModels.PACK_SHAFT_RUN,
				CEPartialModels.PACK_SHAFT_JOINT, CEPartialModels.PACK_SHAFT_END);
			case MOUNT -> new Look(CEPartialModels.PACK_LINK_FLANGE, CEPartialModels.PACK_LINK_RUN, CEPartialModels.PACK_LINK_JOINT,
				CEPartialModels.PACK_LINK_END);
		};
	}

	/** The way a run goes. */
	private static Direction along(PackFittingPath.Run run) {
		Direction.Axis axis = Direction.Axis.values()[run.axis()];
		return Direction.fromAxisAndDirection(axis,
			run.to()[run.axis()] < run.from()[run.axis()] ? Direction.AxisDirection.NEGATIVE : Direction.AxisDirection.POSITIVE);
	}

	private static void run(PackedEngineBlockEntity pack, PackFittings.Kind kind, Look look, PackFittingPath.Run run,
		float thick, PoseStack ms, MultiBufferSource buffer, int light) {
		Direction along = along(run);
		boolean turns = kind == PackFittings.Kind.SHAFT;
		// In step with the shaft outside, whichever way along the axis the model lies
		float angle = turns ? KineticBlockEntityRenderer.getAngleForBe(pack, pack.getBlockPos(), along.getAxis())
			* along.getAxisDirection()
				.getStep()
			: 0;
		// A shaft's first run is the shaft outside going on, so it keeps its girth
		stretched(pack, look.run(), run.from(), along, angle, turns && run.into() ? 1 : thick, (float) run.length(), ms, buffer,
			light);
	}

	/** One model, its foot at {@code at}, pointing {@code along}, {@code thick} of its girth and stretched to {@code length}. */
	private static void stretched(PackedEngineBlockEntity pack, PartialModel model, double[] at, Direction along, float angle,
		float thick, float length, PoseStack ms, MultiBufferSource buffer, int light) {
		CachedBuffers.partial(model, pack.getBlockState())
			.translate(at[0], at[1], at[2])
			.rotate(along.getRotation())
			.rotateY(angle)
			.scale(thick, length, thick)
			.translate(-0.5, 0, -0.5)
			.light(light)
			.renderInto(ms, buffer.getBuffer(RenderType.solid()));
	}

	/** One model about {@code at}, pointing {@code along}, {@code thick} of its size. */
	private static void knuckle(PackedEngineBlockEntity pack, PartialModel model, double[] at, Direction along, float thick,
		PoseStack ms, MultiBufferSource buffer, int light) {
		CachedBuffers.partial(model, pack.getBlockState())
			.translate(at[0], at[1], at[2])
			.rotate(along.getRotation())
			.scale(thick, thick, thick)
			.translate(-0.5, -0.5, -0.5)
			.light(light)
			.renderInto(ms, buffer.getBuffer(RenderType.solid()));
	}
}
