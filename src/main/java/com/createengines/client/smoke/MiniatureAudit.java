package com.createengines.client.smoke;

import java.util.Map;

import com.createengines.client.PackedEngineRenderer;
import com.createengines.mixin.FlywheelAngleAccess;
import com.createengines.smoke.SmokeReport;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;

import net.createmod.catnip.levelWrappers.SchematicLevel;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** The blocks of a packed engine's miniature, which are drawn but live in no world and are never ticked. */
final class MiniatureAudit {

	private MiniatureAudit() {
	}

	/** Create draws its Flywheel's wheel at an angle only a tick moves: in a miniature it has to follow its shaft all the same. */
	static void flywheel(SmokeReport report) {
		var level = Minecraft.getInstance().level;
		if (level == null) {
			report.skip("models", "a flywheel in a miniature turns", "not in a world");
			return;
		}
		SchematicLevel design = new SchematicLevel(level);
		design.setBlock(BlockPos.ZERO, AllBlocks.FLYWHEEL.getDefaultState()
			.setValue(BlockStateProperties.AXIS, Axis.X), 3);
		if (!(design.getBlockEntity(BlockPos.ZERO) instanceof KineticBlockEntity wheel
			&& wheel instanceof FlywheelAngleAccess drawn)) {
			report.check("models", "a flywheel in a miniature turns", false, "no flywheel whose angle can be read");
			return;
		}
		PackedEngineRenderer.turn(design, Map.of(BlockPos.ZERO, 1f), 37);
		float shaft = (float) Math.toDegrees(KineticBlockEntityRenderer.getAngleForBe(wheel, BlockPos.ZERO, Axis.X));
		report.check("models", "a flywheel in a miniature turns with its shaft", Math.abs(drawn.createEngines$angle() - shaft) < 0.01f,
			"the wheel is drawn at " + drawn.createEngines$angle() + " degrees, its shaft at " + shaft);
	}
}
