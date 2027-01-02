package com.createengines.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import com.createengines.CreateEngines;
import com.createengines.api.EngineMilestoneEvent;
import com.createengines.api.EngineStateChangeEvent;
import com.createengines.content.pack.DesignLevel;
import com.createengines.content.pack.PackRules;
import com.createengines.content.pack.PackRules.Role;
import com.createengines.content.pack.PackSize;
import com.createengines.content.pack.PackView;
import com.createengines.content.pack.PackedDesign;
import com.createengines.content.pack.PackedEngine;
import com.createengines.content.pack.PackedEngineBlockEntity;
import com.createengines.content.pack.designer.DesignerBuild;
import com.createengines.engine.EngineState;
import com.createengines.engine.LoadedBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.fluids.pump.PumpBlockEntity;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;

import net.createmod.catnip.levelWrappers.SchematicLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.ChunkSource;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.Event;
import net.neoforged.neoforge.common.NeoForge;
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

	/**
	 * A design level's chunk source builds a whole new chunk for every question put to it, and a pack's parts look each other
	 * up every tick, so none of those lookups may reach it.
	 */
	@GameTest(template = "empty", batch = "pack-design-level")
	public static void lookingUpAPartOfADesignBuildsNoChunk(GameTestHelper helper) {
		int[] asked = new int[1];
		SchematicLevel design = new DesignLevel(PackedEngine.CORNER, helper.getLevel()) {
			@Override
			public ChunkSource getChunkSource() {
				asked[0]++;
				return super.getChunkSource();
			}
		};
		BlockPos cell = at(new BlockPos(1, 1, 1));
		design.setBlock(cell, AllBlocks.FLUID_TANK.getDefaultState(), Block.UPDATE_ALL);
		BlockEntity tank = design.getBlockEntity(cell);
		BlockPos above = new BlockPos(cell.getX(), design.getMaxBuildHeight() + 5, cell.getZ());
		asked[0] = 0;
		helper.assertTrue(LoadedBlocks.blockEntity(design, cell) == tank && tank != null, "The tank is found");
		helper.assertTrue(LoadedBlocks.blockEntity(design, cell.east()) == null, "Air has no block entity");
		helper.assertTrue(LoadedBlocks.isLoaded(design, cell) && design.isLoaded(cell), "A design holds all of its blocks");
		helper.assertTrue(!LoadedBlocks.isLoaded(design, above) && !design.isLoaded(above)
			&& LoadedBlocks.blockEntity(design, above) == null, "Nothing is above the world");
		helper.assertTrue(asked[0] == 0, "The chunk source was asked " + asked[0] + " times");
		helper.succeed();
	}

	/**
	 * Whatever asks a level's chunks, a renderer asking whether a cylinder's crank is loaded among them, gets the one chunk built
	 * for it: a new one each time, with a level inside it, was most of what a running pack left for the garbage collector.
	 */
	@GameTest(template = "empty", batch = "pack-design-level")
	public static void everyLevelADesignIsSeenInBuildsItsChunkOnce(GameTestHelper helper) {
		PackedDesign design = PackedEngineGameTests.design(helper);
		Level world = helper.getLevel();
		List<SchematicLevel> levels = List.of(new DesignLevel(PackedEngine.CORNER, world), design.build(world, PackedEngine.CORNER),
			design.buildSeen(world, PackedEngine.CORNER), new PackView(design, world).level(),
			DesignerBuild.view(new CompoundTag(), world));
		for (SchematicLevel level : levels) {
			LevelChunk first = level.getChunk(0, 0);
			helper.assertTrue(level.hasChunk(0, 0) && level.getChunk(7, -3) == first && level.getChunk(0, 0) == first,
				"A new chunk was built for another question: " + level.getClass());
		}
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

	/**
	 * The public events are about engines that stand in the world. A pack's own engine runs in a design level, which has no
	 * server and whose positions mean nothing outside it, so no addon's or script's listener is told of it.
	 */
	@GameTest(template = "empty", batch = "pack-design-level", timeoutTicks = 600)
	public static void aPacksOwnEngineIsNotReportedToListeners(GameTestHelper helper) {
		PackedDesign design = PackedEngineGameTests.design(helper);
		PackedEngine pack = PackedEngine.start(helper.getLevel(), helper.absolutePos(new BlockPos(0, 1, 0)), design, PackSize.THIRD);
		helper.assertTrue(pack != null, "The design should start");
		List<Event> heard = new ArrayList<>();
		// Lambdas, not method references: the bus reads which event each one wants from its parameter
		Consumer<EngineStateChangeEvent> onChange = event -> heard.add(event);
		Consumer<EngineMilestoneEvent> onMilestone = event -> heard.add(event);
		NeoForge.EVENT_BUS.addListener(onChange);
		NeoForge.EVENT_BUS.addListener(onMilestone);
		try {
			// Ticked by hand, so nothing but this pack can post in between
			for (int i = 0; i < 400; i++)
				pack.tick();
		} finally {
			NeoForge.EVENT_BUS.unregister(onChange);
			NeoForge.EVENT_BUS.unregister(onMilestone);
		}
		helper.assertTrue(pack.summary() != null && pack.summary()
			.state() == EngineState.RUNNING, "The pack should run, or this checks nothing: " + pack.summary());
		helper.assertTrue(heard.isEmpty(), "A listener was told of a pack's own engine " + heard.size() + " times");
		helper.succeed();
	}

	/** A pack that is broken leaves nothing of its level in Create's table of rotation networks, which is kept for the whole session. */
	@GameTest(template = "empty", timeoutTicks = 200)
	public static void aPackThatIsGoneIsForgottenByCreate(GameTestHelper helper) {
		PackedEngineBlockEntity pack = PackUnpackGameTests.runningPack(helper, PackedEngineGameTests.design(helper), PackSize.THIRD);
		helper.runAtTickTime(60, () -> {
			var level = pack.engine()
				.level();
			helper.assertTrue(!networks().containsKey(level), "A pack at work makes no network of its own");
			// Should anything inside ever make one, the pack must take it along
			pack.engine()
				.crank()
				.setNetwork(1L);
			helper.assertTrue(networks().containsKey(level), "The network just made should be in Create's table");
			helper.getLevel()
				.removeBlock(pack.getBlockPos(), false);
			helper.assertTrue(!networks().containsKey(level), "and takes it along when it goes");
			helper.succeed();
		});
	}

	private static java.util.Map<?, ?> networks() {
		try {
			var table = com.simibubi.create.content.kinetics.TorquePropagator.class.getDeclaredField("networks");
			table.setAccessible(true);
			return (java.util.Map<?, ?>) table.get(null);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}
}
