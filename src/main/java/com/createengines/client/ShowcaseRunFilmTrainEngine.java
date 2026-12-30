package com.createengines.client;

import static com.createengines.client.ShowcaseRun.CY;
import static com.createengines.client.ShowcaseRun.axisX;
import static com.createengines.client.ShowcaseRun.set;
import static com.createengines.client.ShowcaseRunFilmRails.RAIL;
import static com.createengines.client.ShowcaseRunFilmTrain.DECK;
import static com.createengines.client.ShowcaseRunFilmTrain.ENGINE;
import static com.createengines.client.ShowcaseRunFilmTrain.JOURNAL;
import static com.createengines.client.ShowcaseRunFilmTrain.ROOF;
import static com.createengines.client.ShowcaseRunFilmTrain.THROWS;
import static com.createengines.client.ShowcaseRunFilmTrain.theirs;
import static com.createengines.client.ShowcaseRunWorks.axisState;

import com.createengines.CreateEngines;
import com.createengines.content.airflow.PortOpeningBlock;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.content.cylinder.CylinderBlock;
import com.createengines.content.cylinder.CylinderBlockEntity;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.createengines.content.tool.BankBuilderItem;
import com.createengines.content.tool.TimingToolItem;
import com.createengines.engine.topology.CylinderFault;
import com.createengines.engine.topology.FiringPlanner;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CETwoStrokeBlocks;
import com.simibubi.create.AllBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * The film locomotive's engine: a blown two-stroke diesel, as the big American locomotives had. Three Precision Ported Cylinders,
 * a camshaft at the crank's own speed for their exhaust valves, and a Supercharger on the end of that camshaft that blows the
 * cylinders through. It turns its own fuel pump. Part of {@link ShowcaseRunFilmTrain}.
 */
final class ShowcaseRunFilmTrainEngine {

	/** The speed the locomotive's governor holds. */
	private static final int RPM = 128;
	private static final int FIRST = ENGINE + 2;
	private static final int LAST = ENGINE + THROWS + 1;
	private static final int REAR_JOURNAL = LAST + 1;
	/** The height of the camshaft and the cylinders, and of the heads and pipes over them. */
	private static final int BARREL = CY + 1;
	private static final int HEAD = CY + 2;
	/** The side the camshaft, the blower and the intake are on; the exhaust is on the other. */
	private static final int CAM = RAIL - 1;
	private static final int EXHAUST = RAIL + 1;

	private ShowcaseRunFilmTrainEngine() {
	}

	/** Everything that runs, once the frame it stands in is there. */
	static void build(ServerLevel level, ServerPlayer player, BlockPos at) {
		crank(level, at);
		// The Bank Builder fills a crank with two-strokes when the first it finds is one
		set(level, at, FIRST, BARREL, RAIL, CETwoStrokeBlocks.PORTED_CYLINDER.getDefaultState()
			.setValue(CylinderBlock.FACING, Direction.UP));
		BankBuilderItem.build(level, at.offset(FIRST, CY, RAIL), Direction.UP, BankBuilderItem.Layout.INLINE, true, player, true);
		for (int x = FIRST; x <= LAST; x++)
			ShowcaseRunFilmHero.paintBarrel(level, at.offset(x, BARREL, RAIL));
		camshaft(level, at);
		air(level, at);
		ShowcaseRunFilmHero.governor(level, at.offset(REAR_JOURNAL, BARREL, RAIL), RPM);
		ShowcaseRunFilmHero.sump(level, at.offset(JOURNAL, CY, CAM));
		ShowcaseRunFilmHero.radiator(level, at.offset(ENGINE + 3, CY, CAM));
		drive(level, at);
		fuelLine(level, at);
	}

	private static void crank(ServerLevel level, BlockPos at) {
		set(level, at, JOURNAL, CY, RAIL, axisX(CEBlocks.CRANKSHAFT.getDefaultState()));
		for (int x = FIRST; x <= LAST; x++)
			set(level, at, x, CY, RAIL, axisX(CEBlocks.CRANK_THROW.getDefaultState()));
		set(level, at, REAR_JOURNAL, CY, RAIL, axisX(CEBlocks.CRANKSHAFT.getDefaultState()));
		for (int x : new int[] {JOURNAL, REAR_JOURNAL})
			set(level, at, x, CY - 1, RAIL, ShowcaseRunFilmTrain.frame());
	}

	/** The camshaft at the crank's own speed: a pair of like cogwheels behind the engine, and a chain drive up to its line. */
	private static void camshaft(ServerLevel level, BlockPos at) {
		int cogs = REAR_JOURNAL + 1;
		set(level, at, cogs, CY, RAIL, axisX(AllBlocks.COGWHEEL.getDefaultState()));
		set(level, at, cogs, CY, CAM, axisX(AllBlocks.COGWHEEL.getDefaultState()));
		ShowcaseRunFilmWorks.chain(level, at.offset(cogs + 1, CY, CAM), at.offset(cogs + 1, BARREL, CAM), Axis.X);
		for (int x = REAR_JOURNAL; x <= cogs; x++)
			set(level, at, x, BARREL, CAM, axisX(CEBlocks.CAMSHAFT.getDefaultState()));
		// Its near end turns the blower that stands on it
		set(level, at, JOURNAL, BARREL, CAM, axisState(AllBlocks.GEARBOX.get(), Axis.Z));
	}

	/** Air down from the roof, through the blower and along the heads; the exhaust along their other side and up through the roof. */
	private static void air(ServerLevel level, BlockPos at) {
		set(level, at, ENGINE, ROOF, CAM, CEBlocks.AIR_INTAKE.getDefaultState()
			.setValue(PortOpeningBlock.FACING, Direction.UP));
		set(level, at, JOURNAL, HEAD, CAM, axisState(CEBlocks.SUPERCHARGER.get(), Axis.Y));
		for (int pass = 0; pass < 2; pass++) {
			ShowcaseRunBuild.pipe(level, at.offset(ENGINE, HEAD, CAM), CEBlocks.INTAKE_MANIFOLD.get());
			for (int x = FIRST; x <= LAST; x++)
				ShowcaseRunBuild.pipe(level, at.offset(x, HEAD, CAM), CEBlocks.INTAKE_MANIFOLD.get());
		}
		set(level, at, REAR_JOURNAL, ROOF + 1, RAIL, CEBlocks.EXHAUST_OUTLET.getDefaultState()
			.setValue(PortOpeningBlock.FACING, Direction.UP));
		for (int pass = 0; pass < 2; pass++) {
			for (int x = FIRST; x <= REAR_JOURNAL; x++)
				ShowcaseRunBuild.pipe(level, at.offset(x, HEAD, EXHAUST), CEBlocks.EXHAUST_MANIFOLD.get());
			ShowcaseRunBuild.pipe(level, at.offset(REAR_JOURNAL, HEAD, RAIL), CEBlocks.EXHAUST_MANIFOLD.get());
			ShowcaseRunBuild.pipe(level, at.offset(REAR_JOURNAL, ROOF, RAIL), CEBlocks.EXHAUST_MANIFOLD.get());
		}
	}

	/**
	 * A chain drive from the crank's end down to the transmission and up to the fuel pump. A second one across the frame joins it to the
	 * shaft that comes out of the locomotive's side, which is how the dock's donkey engine turns all of this to start it.
	 */
	private static void drive(ServerLevel level, BlockPos at) {
		ShowcaseRunFilmWorks.chain(level, at.offset(ENGINE, 1, RAIL), at.offset(ENGINE, BARREL, RAIL), Axis.X);
		ShowcaseRunFilmWorks.chain(level, at.offset(ENGINE - 1, 1, CAM), at.offset(ENGINE - 1, 1, RAIL), Axis.X);
		set(level, at, ENGINE, 1, CAM, axisState(AllBlocks.GEARBOX.get(), Axis.Y));
	}

	/** The pump over the first journal, and the riser that brings it diesel, which is the post behind the cab. */
	private static void fuelLine(ServerLevel level, BlockPos at) {
		set(level, at, JOURNAL, BARREL, RAIL, axisX(AllBlocks.COGWHEEL.getDefaultState()));
		for (int y = DECK; y < HEAD; y++)
			set(level, at, ENGINE, y, EXHAUST, theirs("create:encased_fluid_pipe", "up", "true", "down", "true"));
		set(level, at, ENGINE, HEAD, EXHAUST, theirs("create:encased_fluid_pipe", "down", "true", "north", "true"));
		ShowcaseRunWorks.pump(level, at, JOURNAL, HEAD, RAIL, Direction.EAST);
		ShowcaseRunWorks.pipes(level, at, new int[][] {{JOURNAL, 1, EXHAUST}, {ENGINE, 1, EXHAUST}, {ENGINE, HEAD, RAIL}});
	}

	/** Times the engine. It needs no priming: whatever turns it to start it turns its fuel pump too. */
	static void ready(ServerLevel level, BlockPos at) {
		TimingToolItem.apply(level, at.offset(JOURNAL, CY, RAIL), FiringPlanner.Style.SMOOTH);
	}

	/** How the engine is before it is part of a train, and what is wrong with each cylinder. */
	static void report(ServerLevel level, BlockPos at) {
		if (!(level.getBlockEntity(at.offset(JOURNAL, CY, RAIL)) instanceof CrankshaftBlockEntity crank))
			return;
		BlockPos[] barrels = new BlockPos[THROWS];
		for (int i = 0; i < THROWS; i++)
			barrels[i] = at.offset(FIRST + i, BARREL, RAIL);
		CreateEngines.LOGGER.info("Film locomotive: {}, blower {}", report(level, crank, barrels), ShowcaseRunFilmWorks.speed(level, at.offset(JOURNAL, HEAD, CAM)));
	}

	/** An engine's state and its cylinders', for the log. */
	static String report(ServerLevel level, CrankshaftBlockEntity crank, BlockPos... barrels) {
		if (crank.summary() == null)
			return "no engine";
		StringBuilder text = new StringBuilder(crank.summary()
			.state() + " " + Math.round(crank.summary()
				.rpm()) + " rpm, cause " + crank.summary()
					.cause());
		for (BlockPos barrel : barrels)
			if (level.getBlockEntity(barrel) instanceof CylinderBlockEntity cylinder && cylinder.status() != null) {
				text.append("; ")
					.append(cylinder.status()
						.result());
				for (CylinderFault fault : CylinderFault.values())
					if (fault.in(cylinder.status()
						.faults()))
						text.append(' ')
							.append(fault);
				text.append(" timing ")
					.append(cylinder.status()
						.timingError());
				if (level.getBlockEntity(barrel.above()) instanceof CylinderHeadBlockEntity head)
					text.append(" fuel ")
						.append(head.tank()
							.getFluidAmount())
						.append(" oil ")
						.append(head.oilTank()
							.getFluidAmount());
			}
		return text.toString();
	}
}
