package com.createengines.client;

import static com.createengines.client.VisualSmokeTest.*;

import java.util.ArrayList;
import java.util.List;

import com.createengines.content.Encasing;
import com.createengines.content.pack.PackedDesign;
import com.createengines.registry.CEBlocks;
import com.simibubi.create.AllBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Blocks that look as they do only for what stands beside them, on the designer: Create's fluid pipes and a run of cased intake
 * manifold. Part of {@link VisualSmokeTestDesigner}; the picture is {@code designer_pipes}.
 */
final class VisualSmokeTestDesignerPipes {

	/** Beside the test engine, clear of it. */
	private static final BlockPos FROM = new BlockPos(20, 1, 0);

	private VisualSmokeTestDesignerPipes() {
	}

	/** From {@code start}, with the designer's screen open; the picture is taken 30 ticks on. */
	static void run(int start) {
		STEPS.add(new Step(start, () -> server(server -> build(server.overworld(), origin.offset(FROM)))));
		// A few ticks later, once the pipes and tanks have found each other
		STEPS.add(new Step(start + 10, () -> VisualSmokeTestDesigner.withDesigner(designer -> {
			ServerLevel level = (ServerLevel) designer.getLevel();
			BlockPos from = origin.offset(FROM);
			List<BlockPos> blocks = new ArrayList<>();
			for (BlockPos at : BlockPos.betweenClosed(from, from.offset(5, 0, 3)))
				if (!level.getBlockState(at)
					.isAir())
					blocks.add(at.immutable());
			designer.build()
				.load(PackedDesign.capture(level, blocks), new BlockPos(3, 0, 4));
			designer.changed();
		})));
		STEPS.add(new Step(start + 30, () -> VisualSmokeTestDesigner.shot("designer_pipes")));
	}

	private static void build(ServerLevel level, BlockPos from) {
		for (int x = 0; x < 3; x++) {
			BlockState cased = CEBlocks.INTAKE_MANIFOLD.getDefaultState()
				.setValue(Encasing.ENCASED, true);
			if (x > 0)
				cased = cased.setValue(com.createengines.content.airflow.ManifoldBlock.CONNECTIONS.get(Direction.WEST), true);
			if (x < 2)
				cased = cased.setValue(com.createengines.content.airflow.ManifoldBlock.CONNECTIONS.get(Direction.EAST), true);
			level.setBlock(from.offset(x, 0, 0), cased, 3);
		}
		level.setBlock(from.offset(0, 0, 2), AllBlocks.FLUID_TANK.getDefaultState(), 3);
		for (int x = 1; x < 5; x++)
			level.setBlock(from.offset(x, 0, 2), AllBlocks.FLUID_PIPE.getDefaultState(), 3);
		level.setBlock(from.offset(3, 0, 3), AllBlocks.FLUID_PIPE.getDefaultState(), 3);
		level.setBlock(from.offset(5, 0, 2), AllBlocks.FLUID_TANK.getDefaultState(), 3);
	}
}
