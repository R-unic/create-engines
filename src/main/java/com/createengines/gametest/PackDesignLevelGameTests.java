package com.createengines.gametest;

import java.util.ArrayList;
import java.util.List;

import com.createengines.CreateEngines;
import com.createengines.content.pack.DesignLevel;
import com.createengines.content.pack.PackRules;
import com.createengines.content.pack.PackRules.Role;
import com.createengines.content.pack.PackedEngine;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.fluids.pump.PumpBlockEntity;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;

import net.createmod.catnip.levelWrappers.SchematicLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * A design whose blocks are changed after they are placed, as on the bench: a block entity has to go with its block, or the
 * pack rules read the block that used to be there.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class PackDesignLevelGameTests {

	private static BlockPos at(BlockPos cell) {
		return PackedEngine.CORNER.offset(cell);
	}

	/** Places a block as a player editing a design does, then lets every block settle against its neighbours. */
	private static void place(SchematicLevel design, List<BlockPos> blocks, BlockPos cell, BlockState state) {
		design.setBlock(at(cell), state, Block.UPDATE_ALL);
		design.getBlockEntity(at(cell));
		if (!blocks.contains(at(cell)))
			blocks.add(at(cell));
		for (BlockPos pos : blocks) {
			BlockState old = design.getBlockState(pos);
			BlockState settled = Block.updateFromNeighbourShapes(old, design, pos);
			if (settled != old)
				design.setBlock(pos, settled, Block.UPDATE_ALL);
		}
	}

	@GameTest(template = "empty", batch = "pack-design-level")
	public static void aBlockPutWhereAnotherWasHasItsOwnBlockEntity(GameTestHelper helper) {
		SchematicLevel design = new DesignLevel(PackedEngine.CORNER, helper.getLevel());
		BlockPos cell = at(new BlockPos(1, 1, 1));
		design.setBlock(cell, AllBlocks.MECHANICAL_PUMP.getDefaultState(), Block.UPDATE_ALL);
		helper.assertTrue(design.getBlockEntity(cell) instanceof PumpBlockEntity, "A pump has its block entity");
		design.setBlock(cell, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		helper.assertTrue(design.getBlockEntity(cell) == null, "and loses it when it is taken out: " + design.getBlockEntity(cell));
		design.setBlock(cell, AllBlocks.FLUID_TANK.getDefaultState(), Block.UPDATE_ALL);
		helper.assertTrue(design.getBlockEntity(cell) instanceof FluidTankBlockEntity,
			"A tank in the pump's cell is a tank: " + design.getBlockEntity(cell));
		helper.succeed();
	}

	@GameTest(template = "empty", batch = "pack-design-level")
	public static void aTankPutWhereAPumpWasIsOnTheFluidLine(GameTestHelper helper) {
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		SchematicLevel design = new DesignLevel(PackedEngine.CORNER, helper.getLevel());
		List<BlockPos> blocks = new ArrayList<>();
		for (BlockPos cell : BlockPos.betweenClosed(new BlockPos(0, 1, 0), new BlockPos(7, 6, 6))) {
			BlockState state = helper.getBlockState(cell);
			if (!state.isAir() && !state.is(Blocks.BARRIER) && !cell.equals(TestEngine.MOTOR))
				place(design, blocks, cell.immutable(), state);
		}
		BlockPos pipe = TestEngine.HEAD.above();
		BlockPos tank = pipe.east();
		place(design, blocks, tank, AllBlocks.MECHANICAL_PUMP.getDefaultState());
		place(design, blocks, tank, Blocks.AIR.defaultBlockState());
		place(design, blocks, pipe, AllBlocks.FLUID_PIPE.getDefaultState());
		place(design, blocks, tank, AllBlocks.FLUID_TANK.getDefaultState());
		place(design, blocks, tank.east(), AllBlocks.FLUID_TANK.getDefaultState());

		PackRules.Result result = PackRules.check(design, blocks);
		helper.assertTrue(result.accepted(), "Nothing here is loose: " + result.reason() + " " + result.offenders());
		helper.assertTrue(result.roles()
			.get(at(tank.east())) == Role.FLUID, "The far end of the tank is on the fluid line");
		helper.succeed();
	}
}
