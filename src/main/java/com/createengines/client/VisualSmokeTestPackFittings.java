package com.createengines.client;

import static com.createengines.client.VisualSmokeTest.STEPS;
import static com.createengines.client.VisualSmokeTest.origin;
import static com.createengines.client.VisualSmokeTest.server;
import static com.createengines.client.VisualSmokeTest.shot;
import static com.createengines.client.VisualSmokeTest.view;

import java.util.ArrayList;
import java.util.List;

import com.createengines.client.VisualSmokeTest.Step;
import com.createengines.content.pack.PackCasing;
import com.createengines.content.pack.PackSize;
import com.createengines.content.pack.PackedDesign;
import com.createengines.content.pack.PackedEngine;
import com.createengines.content.pack.PackedEngineBlock;
import com.createengines.content.pack.PackedEngineBlockEntity;
import com.createengines.content.pack.controller.PackControllerBlock;
import com.createengines.content.starter.StarterBlock;
import com.createengines.gametest.TestEngine;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEPackBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.fluids.pipes.FluidPipeBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * A pack of each size with everything that plugs into one against it (a shaft, pipes above and at a side, a starter, a Pack
 * Controller), pictured close to from three sides: the fittings, for a person to look at.
 */
final class VisualSmokeTestPackFittings {

	/** How far apart the packs stand, and how far from the rest of the run. */
	private static final int APART = 6, ASIDE = 16;

	private VisualSmokeTestPackFittings() {
	}

	/** Takes {@code design}'s pictures from {@code start}; the last is taken by {@code start + LASTS}. */
	static final int LASTS = 240;

	static void run(int start, List<PackedDesign> design) {
		List<BlockPos> corners = new ArrayList<>();
		List<PackCasing> casings = new ArrayList<>();
		STEPS.add(new Step(start, () -> server(server -> {
			ServerLevel level = server.overworld();
			for (PackSize size : PackSize.values()) {
				BlockPos corner = origin.offset(size.ordinal() * APART, 1, ASIDE);
				PackCasing casing = PackedEngine.casing(level, design.get(0), size);
				set(level, corner.offset(casing.shaft()), CEPackBlocks.PACKED_ENGINE.getDefaultState()
					.setValue(PackedEngineBlock.FACING, Direction.EAST));
				if (level.getBlockEntity(corner.offset(casing.shaft())) instanceof PackedEngineBlockEntity pack)
					pack.pack(design.get(0), size);
				corners.add(corner);
				casings.add(casing);
				plug(level, corner, casing);
			}
		})));
		for (PackSize size : PackSize.values()) {
			int i = size.ordinal();
			int at = start + 40 + i * 64;
			String name = "packs_fittings_" + size.name()
				.toLowerCase(java.util.Locale.ROOT);
			// The shaft's and a pipe's side, the starter's and the controller's, and down on the top pipe
			STEPS.add(new Step(at, () -> lookFrom(casings.get(i), i, 1.6, 0.5, 1.4)));
			STEPS.add(new Step(at + 20, () -> shot(name)));
			STEPS.add(new Step(at + 22, () -> lookFrom(casings.get(i), i, -1.5, 0.6, -1.4)));
			STEPS.add(new Step(at + 42, () -> shot(name + "_back")));
			STEPS.add(new Step(at + 44, () -> lookFrom(casings.get(i), i, 1.3, 1.6, -0.9)));
			STEPS.add(new Step(at + 62, () -> shot(name + "_top")));
		}
	}

	/** Looks at the middle of the {@code i}th pack's casing from {@code (dx, dy, dz)} off its corner on those sides. */
	private static void lookFrom(PackCasing casing, int i, double dx, double dy, double dz) {
		BlockPos cells = casing.cells();
		double x = i * APART + cells.getX() / 2.0, y = 1 + cells.getY() / 2.0, z = ASIDE + cells.getZ() / 2.0;
		double offX = dx + Math.signum(dx) * cells.getX() / 2.0, offY = dy + cells.getY() / 2.0;
		double offZ = dz + Math.signum(dz) * cells.getZ() / 2.0;
		float yaw = (float) Math.toDegrees(Math.atan2(offX, -offZ));
		float pitch = (float) Math.toDegrees(Math.atan2(offY, Math.hypot(offX, offZ)));
		// The camera is the player's eyes, above its feet
		view(x + offX, y + offY - 1.62, z + offZ, yaw, pitch);
	}

	private static void plug(ServerLevel level, BlockPos corner, PackCasing casing) {
		BlockPos pack = corner.offset(casing.shaft());
		set(level, pack.east(), TestEngine.axisX(AllBlocks.SHAFT.getDefaultState()));
		set(level, pack.east(2), TestEngine.axisX(AllBlocks.SHAFT.getDefaultState()));
		int top = casing.cells()
			.getY();
		int south = casing.cells()
			.getZ();
		pipe(level, corner.above(top), Direction.Axis.Y);
		pipe(level, corner.south(south), Direction.Axis.Z);
		// The starter alone, unpowered: its drive would stand in front of the pictures
		set(level, corner.north(), CEBlocks.STARTER.getDefaultState()
			.setValue(StarterBlock.FACING, Direction.SOUTH));
		set(level, corner.west(), CEPackBlocks.PACK_CONTROLLER.getDefaultState()
			.setValue(PackControllerBlock.FACING, Direction.EAST));
	}

	/** A pipe open along {@code axis}, placed without neighbour updates, which would turn one with one neighbour. */
	private static void pipe(ServerLevel level, BlockPos at, Direction.Axis axis) {
		BlockState state = AllBlocks.FLUID_PIPE.getDefaultState()
			.setValue(BlockStateProperties.WATERLOGGED, false);
		for (Direction side : Direction.values())
			state = state.setValue(FluidPipeBlock.PROPERTY_BY_DIRECTION.get(side), side.getAxis() == axis);
		level.setBlock(at, state, 2 | 16);
	}

	private static void set(ServerLevel level, BlockPos at, BlockState state) {
		level.setBlock(at, state, Block.UPDATE_ALL);
	}
}
