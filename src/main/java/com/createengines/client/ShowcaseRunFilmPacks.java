package com.createengines.client;

import static com.createengines.client.ShowcaseRun.CY;
import static com.createengines.client.ShowcaseRun.CZ;
import static com.createengines.client.ShowcaseRun.axisX;
import static com.createengines.client.ShowcaseRun.set;

import java.util.ArrayList;
import java.util.List;

import com.createengines.CreateEngines;
import com.createengines.content.airflow.PortOpeningBlock;
import com.createengines.content.cylinder.CylinderBlock;
import com.createengines.content.pack.PackCasing;
import com.createengines.content.pack.PackRules;
import com.createengines.content.pack.PackSize;
import com.createengines.content.pack.PackedDesign;
import com.createengines.content.pack.PackedEngine;
import com.createengines.content.pack.PackedEngineBlock;
import com.createengines.content.pack.PackedEngineBlockEntity;
import com.createengines.content.starter.StarterBlock;
import com.createengines.content.tool.BankBuilderItem;
import com.createengines.content.tool.TimingToolItem;
import com.createengines.engine.topology.FiringPlanner;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEFluids;
import com.createengines.registry.CEPackBlocks;
import com.createengines.registry.CETwoStrokeBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.crank.HandCrankBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * The film's packed engines. Each is laid out full size out of sight, as it is in the Benchtop Designer, timed, taken as a design and
 * cleared away; {@link ShowcaseRunFilmShop} and {@link ShowcaseRunFilmTruck} then set it down packed. Part of {@link ShowcaseRunFilm}.
 */
final class ShowcaseRunFilmPacks {

	/** Where the full-size engines stand for the moment it takes: high over the set, one north of the other. */
	private static final BlockPos FOUR = new BlockPos(0, 110, -10);
	private static final BlockPos TRIPLE = new BlockPos(0, 110, -30);
	private static final int FOUR_THROWS = 4;
	private static final int TRIPLE_THROWS = 3;
	private static final int FOUR_RPM = 64;
	private static final int TRIPLE_RPM = 96;
	/** No drops, and no neighbour told: the engines are not broken, only carried off. */
	private static final int QUIETLY = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;

	/** The shop's precision diesel four, and the truck's crankcase two-stroke triple. Null until they are taken, or if refused. */
	static PackedDesign four;
	static PackedDesign triple;

	private ShowcaseRunFilmPacks() {
	}

	/** Lays both engines out. */
	static void lay(ServerLevel level, ServerPlayer player, BlockPos at) {
		ShowcaseRunBuild.bank(level, player, at.offset(FOUR), BankBuilderItem.Layout.INLINE, FOUR_THROWS,
			new ShowcaseRun.Kit(ShowcaseRun.Fuel.DIESEL, 1, true, 0, false, true, false), ShowcaseRunBuild.STAGE_STRUCTURE
				| ShowcaseRunBuild.STAGE_BANK | ShowcaseRunBuild.STAGE_FITTINGS, true);
		// The harness keeps the heads of its other engines in fuel; none of the film's are
		ShowcaseRun.TANKS.clear();
		ShowcaseRunFilmHero.governor(level, at.offset(FOUR)
			.offset(FOUR_THROWS + 2, CY + 1, CZ), FOUR_RPM);
		triple(level, player, at.offset(TRIPLE));
	}

	/** Three crude two-strokes that breathe through their crankcase, so there is no camshaft and nothing else to drive. */
	private static void triple(ServerLevel level, ServerPlayer player, BlockPos at) {
		int last = TRIPLE_THROWS + 1;
		set(level, at, 0, CY, CZ, axisX(AllBlocks.SHAFT.getDefaultState()));
		set(level, at, 1, CY, CZ, axisX(CEBlocks.CRANKSHAFT.getDefaultState()));
		for (int x = 2; x <= last; x++)
			set(level, at, x, CY, CZ, axisX(CEBlocks.CRANK_THROW.getDefaultState()));
		set(level, at, last + 1, CY, CZ, axisX(CEBlocks.CRANKSHAFT.getDefaultState()));
		set(level, at, last + 2, CY, CZ, axisX(CEBlocks.CAST_FLYWHEEL.getDefaultState()));
		crankcaseBank(level, player, at.offset(2, CY, CZ), TRIPLE_THROWS);
		ShowcaseRunFilmHero.governor(level, at.offset(last + 1, CY + 1, CZ), TRIPLE_RPM);
		int middle = 3;
		set(level, at, middle, CY + 2, CZ - 2, CEBlocks.AIR_INTAKE.getDefaultState()
			.setValue(PortOpeningBlock.FACING, Direction.NORTH));
		set(level, at, middle, CY + 2, CZ + 2, CEBlocks.EXHAUST_OUTLET.getDefaultState()
			.setValue(PortOpeningBlock.FACING, Direction.SOUTH));
		for (int pass = 0; pass < 2; pass++)
			for (int x = 2; x <= last; x++) {
				ShowcaseRunBuild.pipe(level, at.offset(x, CY + 2, CZ - 1), CEBlocks.INTAKE_MANIFOLD.get());
				ShowcaseRunBuild.pipe(level, at.offset(x, CY + 2, CZ + 1), CEBlocks.EXHAUST_MANIFOLD.get());
			}
	}

	/** Ported Cylinders and their heads on a crank along x whose first throw is at {@code first}. */
	static void crankcaseBank(ServerLevel level, ServerPlayer player, BlockPos first, int count) {
		// The Bank Builder fills a crank with two-strokes when the first it finds is one
		level.setBlock(first.above(), CETwoStrokeBlocks.PORTED_CYLINDER.getDefaultState()
			.setValue(CylinderBlock.FACING, Direction.UP), Block.UPDATE_ALL);
		BankBuilderItem.build(level, first, Direction.UP, BankBuilderItem.Layout.INLINE, false, player, true);
		// It lays the lobes the player carries, and this kind of two-stroke has no use for them
		for (BlockPos beside : BankBuilderItem.camOffsets(BankBuilderItem.Layout.INLINE, Direction.Axis.X, Direction.UP))
			for (int x = 0; x < count; x++)
				level.setBlock(first.offset(x, 0, 0)
					.offset(beside), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
	}

	static void time(ServerLevel level, BlockPos at) {
		for (BlockPos engine : new BlockPos[] {FOUR, TRIPLE})
			TimingToolItem.apply(level, at.offset(engine)
				.offset(1, CY, CZ), FiringPlanner.Style.SMOOTH);
	}

	/** Takes both engines as designs, and clears them away. */
	static void take(ServerLevel level, BlockPos at) {
		four = take(level, at.offset(FOUR), "four");
		triple = take(level, at.offset(TRIPLE), "triple");
	}

	private static PackedDesign take(ServerLevel level, BlockPos at, String name) {
		List<BlockPos> blocks = new ArrayList<>();
		// From the crank up: what stood it up and what would start it stay behind
		for (BlockPos pos : BlockPos.betweenClosed(at.offset(-2, CY, CZ - 4), at.offset(14, CY + 6, CZ + 4)))
			if (!level.getBlockState(pos)
				.isAir())
				blocks.add(pos.immutable());
		PackRules.Result verdict = PackRules.check(level, blocks);
		PackedDesign design = verdict.accepted() ? PackedDesign.capture(level, blocks) : null;
		if (design == null)
			CreateEngines.LOGGER.error("Film: the {} will not pack: {} {}", name, verdict.reason(), verdict.offenders());
		else
			CreateEngines.LOGGER.info("Film: the {} is a design of {}", name, design.size());
		for (BlockPos pos : BlockPos.betweenClosed(at.offset(-2, 0, CZ - 4), at.offset(14, CY + 6, CZ + 4)))
			level.setBlock(pos, Blocks.AIR.defaultBlockState(), QUIETLY);
		return design;
	}

	/** Sets a pack down with its casing's lowest corner at {@code corner}, and returns the cell its shaft leaves by. */
	static BlockPos place(ServerLevel level, BlockPos corner, PackedDesign design, PackSize size) {
		return placeByShaft(level, corner.offset(PackedEngine.casing(level, design, size)
			.shaft()), design, size);
	}

	/** Sets a pack down with its shaft leaving by the cell at {@code pos}. */
	static BlockPos placeByShaft(ServerLevel level, BlockPos pos, PackedDesign design, PackSize size) {
		PackCasing casing = PackedEngine.casing(level, design, size);
		level.setBlock(pos, CEPackBlocks.PACKED_ENGINE.getDefaultState()
			.setValue(PackedEngineBlock.FACING, Direction.EAST), Block.UPDATE_ALL);
		if (level.getBlockEntity(pos) instanceof PackedEngineBlockEntity pack)
			pack.pack(design, size);
		CreateEngines.LOGGER.info("Film: a pack of {} cells has its shaft at {} towards {}", casing.cells(), casing.shaft(), casing.face());
		return pos;
	}

	/** Once from a Jerry Can, as any engine that turns its own pump needs. A pack takes nothing before its first tick. */
	static void prime(ServerLevel level, BlockPos pack, Fluid... fluids) {
		if (level.getBlockEntity(pack) instanceof PackedEngineBlockEntity engine)
			for (Fluid fluid : fluids)
				engine.fluidCapability(null)
					.fill(new FluidStack(fluid, 250), IFluidHandler.FluidAction.EXECUTE);
	}

	static Fluid[] dieselOilAndWater() {
		return new Fluid[] {CEFluids.DIESEL.get()
			.getSource(), CEFluids.ENGINE_OIL.get()
				.getSource(), CEFluids.COOLANT.get()
					.getSource()};
	}

	/** Twice, since it is both their fuel and their oil. */
	static Fluid[] plantOil() {
		Fluid oil = CEFluids.PLANT_OIL.get()
			.getSource();
		return new Fluid[] {oil, oil};
	}

	/** A starter at {@code pos} that turns what is {@code towards} it, with a hand crank on its other end. */
	static void handStart(ServerLevel level, BlockPos pos, Direction towards) {
		level.setBlock(pos, CEBlocks.STARTER.getDefaultState()
			.setValue(StarterBlock.FACING, towards), Block.UPDATE_ALL);
		level.setBlock(pos.relative(towards.getOpposite()), AllBlocks.HAND_CRANK.getDefaultState()
			.setValue(BlockStateProperties.FACING, towards.getOpposite()), Block.UPDATE_ALL);
	}

	/**
	 * A pull on the hand crank of a {@link #handStart}, which a hand gives again and again until the engine catches. One that faces
	 * north or west is pulled backwards, so that every engine turns the same way.
	 */
	static void crank(ServerLevel level, BlockPos starter) {
		BlockState state = level.getBlockState(starter);
		if (!state.hasProperty(StarterBlock.FACING))
			return;
		Direction out = state.getValue(StarterBlock.FACING)
			.getOpposite();
		if (level.getBlockEntity(starter.relative(out)) instanceof HandCrankBlockEntity handle)
			handle.turn(out.getAxisDirection() == Direction.AxisDirection.NEGATIVE);
	}

	/** How a packed engine is, for the log. */
	static String report(PackedEngineBlockEntity pack) {
		return pack.summary() == null ? "no engine" : pack.summary()
			.state() + " " + Math.round(pack.summary()
				.rpm()) + " rpm, " + pack.summary()
					.firing() + " firing, cause " + pack.summary()
						.cause() + ", shaft " + pack.getSpeed() + (pack.isOverStressed() ? " (overstressed)" : "");
	}
}
