package com.createengines.gametest;

import java.util.List;

import com.createengines.CreateEngines;
import com.createengines.content.pack.PackCasing;
import com.createengines.content.pack.PackFittingPath;
import com.createengines.content.pack.PackFittings;
import com.createengines.content.pack.PackSize;
import com.createengines.content.pack.PackedEngineBlock;
import com.createengines.content.pack.PackedEngineBlockEntity;
import com.createengines.registry.CEPackBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.fluids.pipes.FluidPipeBlock;
import com.simibubi.create.content.kinetics.base.RotatedPillarKineticBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** A packed engine's fittings: what stands against its casing is joined to the engine inside, and only that. */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class PackFittingGameTests {

	private static final BlockPos PACK = new BlockPos(12, 2, 5);

	@GameTest(template = "empty_large", batch = "pack-fittings", timeoutTicks = 200)
	public static void aShaftAndAPipeAgainstAPackGetFittings(GameTestHelper helper) {
		helper.setBlock(PACK, CEPackBlocks.PACKED_ENGINE.getDefaultState());
		PackedEngineBlockEntity pack = (PackedEngineBlockEntity) helper.getBlockEntity(PACK);
		pack.pack(PackedEngineGameTests.design(helper), PackSize.THIRD);
		PackCasing casing = pack.casing();
		helper.assertTrue(casing != null && casing.face() != null, "The test engine has a shaft out of its box: " + casing);
		Direction out = pack.getBlockState()
			.getValue(PackedEngineBlock.FACING);
		BlockPos shaft = PACK.relative(out);
		helper.setBlock(shaft, AllBlocks.SHAFT.getDefaultState()
			.setValue(RotatedPillarKineticBlock.AXIS, out.getAxis()));
		// On top of the casing, above the pack's own column
		BlockPos pipe = PACK.above(casing.cells()
			.getY() - casing.shaft()
				.getY());
		BlockState upright = AllBlocks.FLUID_PIPE.getDefaultState();
		for (Direction side : Direction.values())
			upright = upright.setValue(FluidPipeBlock.PROPERTY_BY_DIRECTION.get(side), side.getAxis() == Direction.Axis.Y);
		// Placed without neighbour updates, which would turn a pipe with one neighbour
		helper.getLevel()
			.setBlock(helper.absolutePos(pipe), upright, 2 | 16);

		helper.runAfterDelay(20, () -> {
			PackFittings.Fitting turning = fitting(helper, pack, PackFittings.Kind.SHAFT);
			helper.assertTrue(turning.face() == out && !turning.runs()
				.isEmpty(), "The shaft is fitted on the pack's shaft face: " + turning.face());
			PackFittingPath.Run last = turning.runs()
				.get(turning.runs()
					.size() - 1);
			helper.assertTrue(inside(last.to(), casing), "Its run ends inside the casing");
			PackFittings.Fitting fed = fitting(helper, pack, PackFittings.Kind.PIPE);
			helper.assertTrue(fed.face() == Direction.UP, "The pipe is fitted on top: " + fed.face());
			BlockPos cell = helper.absolutePos(pipe.below());
			double top = pack.outline(cell)
				.max(Direction.Axis.Y);
			helper.assertTrue(top == 1, "The flange is part of the outline, up to the face: " + top);
			for (PackFittings.Fitting fitting : List.of(turning, fed))
				helper.assertTrue(collarCovered(helper, pack, casing, fitting), "The " + fitting.kind()
					+ " fitting's collar, wider than its run, is part of the outline");
			// Every particle and player against the casing asks each tick, and joining the shapes anew stopped a client dead
			VoxelShape joined = pack.outline(cell);
			helper.assertTrue(pack.outline(cell) == joined, "A cell's outline with its fittings is made once");

			helper.setBlock(pipe, Blocks.AIR);
			helper.runAfterDelay(10, () -> {
				List<PackFittings.Fitting> left = pack.fittings()
					.all();
				helper.assertTrue(left.size() == 1 && left.get(0)
					.kind() == PackFittings.Kind.SHAFT, "Only the shaft is left: " + left.size());
				VoxelShape after = pack.outline(cell);
				// The engine itself fills much of this cell, so the flange and its run are what the two differ by
				helper.assertTrue(Shapes.joinIsNotEmpty(joined, after, BooleanOp.ONLY_FIRST)
					&& !Shapes.joinIsNotEmpty(after, joined, BooleanOp.ONLY_FIRST), "The pipe's fitting is gone from the outline with it");
				helper.assertTrue(pack.outline(cell) == after, "and what is left is made once");
				helper.succeed();
			});
		});
	}

	private static PackFittings.Fitting fitting(GameTestHelper helper, PackedEngineBlockEntity pack, PackFittings.Kind kind) {
		for (PackFittings.Fitting fitting : pack.fittings()
			.all())
			if (fitting.kind() == kind)
				return fitting;
		helper.fail("No " + kind + " fitting among " + pack.fittings()
			.all()
			.size());
		return null;
	}

	/** Whether the outline holds a point of the collar at the end of {@code fitting}'s last run: just short of it, to a side. */
	private static boolean collarCovered(GameTestHelper helper, PackedEngineBlockEntity pack, PackCasing casing,
		PackFittings.Fitting fitting) {
		PackFittingPath.Run last = fitting.runs()
			.get(fitting.runs()
				.size() - 1);
		double thick = pack.fittings()
			.thickness();
		double[] point = last.to()
			.clone();
		point[last.axis()] -= Math.signum(last.to()[last.axis()] - last.from()[last.axis()]) * thick / 16;
		point[(last.axis() + 1) % 3] += 2.9 * thick / 16;
		BlockPos cell = BlockPos.containing(point[0], point[1], point[2]);
		BlockPos at = helper.absolutePos(PACK)
			.offset(casing.corner(BlockPos.ZERO))
			.offset(cell);
		Vec3 within = new Vec3(point[0] - cell.getX(), point[1] - cell.getY(), point[2] - cell.getZ());
		return pack.outline(at)
			.toAabbs()
			.stream()
			.anyMatch(box -> box.contains(within));
	}

	private static boolean inside(double[] point, PackCasing casing) {
		BlockPos cells = casing.cells();
		return point[0] >= 0 && point[1] >= 0 && point[2] >= 0 && point[0] <= cells.getX() && point[1] <= cells.getY()
			&& point[2] <= cells.getZ();
	}
}
