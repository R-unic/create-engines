package com.createengines.gametest;

import static com.createengines.gametest.BlueprintRigs.recordedTestEngine;
import static com.createengines.gametest.DesignerEditorGameTests.designer;
import static com.createengines.gametest.DesignerEditorGameTests.loadFuelled;

import java.util.List;

import com.createengines.CreateEngines;
import com.createengines.compat.bits.BitsChains;
import com.createengines.content.airflow.RunLock;
import com.createengines.content.airflow.RunLockedBlockEntity;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.content.cylinder.CylinderBlock;
import com.createengines.content.pack.designer.BenchtopDesignerBlockEntity;
import com.createengines.content.pack.designer.BenchtopDesignerMenu;
import com.createengines.content.pack.designer.DesignerAction;
import com.createengines.content.pack.designer.DesignerGrid;
import com.createengines.engine.blueprint.BlueprintException;
import com.createengines.engine.topology.EngineLayout;
import com.createengines.engine.topology.EngineScanner;
import com.createengines.registry.CEBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.content.kinetics.belt.BeltBlock;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.belt.item.BeltConnectorItem;
import com.simibubi.create.content.logistics.vault.ItemVaultBlockEntity;
import com.simibubi.create.foundation.blockEntity.IMultiBlockEntityContainer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The whole of a designer's build turned and nudged: the engine stays the same engine, nothing kept in a block is lost, and the
 * step can be taken back.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class DesignerShiftGameTests {

	private static final int MENU = 11;

	/** A designer with a player who has its screen open. */
	private static final class Bench {
		final GameTestHelper helper;
		final BenchtopDesignerBlockEntity designer;
		final Player player;

		Bench(GameTestHelper helper, GameType mode) {
			this.helper = helper;
			designer = designer(helper);
			player = helper.makeMockPlayer(mode);
			player.setPos(Vec3.atCenterOf(designer.getBlockPos()
				.north(2)));
			player.containerMenu = BenchtopDesignerMenu.server(MENU, player.getInventory(), designer);
		}

		boolean press(int kind, int argument) {
			return DesignerAction.button(MENU, kind, argument)
				.apply(player);
		}

		boolean turn() {
			return press(DesignerAction.ROTATE, 1);
		}

		boolean nudge(Direction way) {
			return press(DesignerAction.NUDGE, way.get3DDataValue());
		}

		CompoundTag kept() {
			return designer.build()
				.save();
		}

		void put(BlockPos cell, BlockState state) {
			designer.build()
				.level()
				.setBlock(DesignerGrid.at(cell), state, 3);
		}

		BlockEntity entity(BlockPos cell) {
			return designer.build()
				.level()
				.getBlockEntity(DesignerGrid.at(cell));
		}
	}

	private static List<BlockPos> cells(BenchtopDesignerBlockEntity designer) {
		return designer.build()
			.blocks()
			.stream()
			.map(DesignerGrid::cellOf)
			.toList();
	}

	@GameTest(template = "empty_large", timeoutTicks = 400)
	public static void fourTurnsBringAnEngineBackAsItWas(GameTestHelper helper) throws BlueprintException {
		Bench bench = new Bench(helper, GameType.SURVIVAL);
		loadFuelled(helper, bench.designer, recordedTestEngine(helper));
		// Once over, so that both sides of the comparison have been read the same way
		helper.assertTrue(bench.nudge(Direction.EAST) && bench.nudge(Direction.WEST), "The engine can be slid and slid back");
		CompoundTag before = bench.kept();
		int cylinders = bench.designer.report()
			.cylinders();
		int faults = bench.designer.report()
			.faults();

		helper.runAfterDelay(2, () -> {
			for (int turn = 1; turn <= 4; turn++) {
				helper.assertTrue(bench.turn(), "It turns, the time " + turn);
				helper.assertTrue(bench.designer.report()
					.packs() && bench.designer.report()
						.cylinders() == cylinders
					&& bench.designer.report()
						.faults() == faults,
					"Turned " + turn + " times it is the engine it was: " + bench.designer.report());
			}
			helper.assertTrue(bench.kept()
				.equals(before), "Four turns bring it back exactly: " + bench.kept() + " was " + before);
			helper.succeed();
		});
	}

	@GameTest(template = "empty_large", timeoutTicks = 400)
	public static void aTurnAndANudgeCanBeTakenBack(GameTestHelper helper) throws BlueprintException {
		Bench bench = new Bench(helper, GameType.SURVIVAL);
		loadFuelled(helper, bench.designer, recordedTestEngine(helper));
		bench.nudge(Direction.EAST);
		bench.nudge(Direction.WEST);
		CompoundTag start = bench.kept();
		helper.runAfterDelay(2, () -> {
			BlockPos corner = bench.designer.build()
				.corner();
			int blocks = cells(bench.designer).size();
			helper.assertTrue(bench.nudge(Direction.SOUTH), "It slides");
			helper.assertTrue(bench.designer.build()
				.corner()
				.equals(corner.south()) && cells(bench.designer).size() == blocks, "Every block a cell south");
			helper.assertTrue(bench.turn(), "It turns");
			helper.assertTrue(bench.press(DesignerAction.UNDO, 0) && bench.press(DesignerAction.UNDO, 0), "Both are taken back");
			helper.assertTrue(bench.kept()
				.equals(start), "It stands as it did");
			helper.succeed();
		});
	}

	@GameTest(template = "empty_large", timeoutTicks = 400)
	public static void aNudgeStopsAtTheEdgeAndTheFloor(GameTestHelper helper) {
		Bench bench = new Bench(helper, GameType.CREATIVE);
		bench.put(new BlockPos(0, 0, 3), CEBlocks.CRANKSHAFT.getDefaultState());
		bench.designer.changed();
		helper.assertTrue(!bench.nudge(Direction.WEST), "No further west");
		helper.assertTrue(!bench.nudge(Direction.DOWN), "Nor down");
		helper.assertTrue(bench.nudge(Direction.UP), "Up there is room");
		helper.assertTrue(cells(bench.designer).equals(List.of(new BlockPos(0, 1, 3))), "It was lifted: " + cells(bench.designer));

		// A lever on the floor has only the floor to hold it
		helper.assertTrue(bench.nudge(Direction.DOWN), "Back on the floor");
		bench.put(new BlockPos(4, 0, 3), Blocks.LEVER.defaultBlockState()
			.setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR));
		bench.designer.changed();
		CompoundTag standing = bench.kept();
		helper.runAfterDelay(2, () -> {
			helper.assertTrue(!bench.nudge(Direction.UP), "A lever cannot be lifted off the floor");
			helper.assertTrue(bench.kept()
				.equals(standing), "and nothing moved: " + bench.kept());
			helper.succeed();
		});
	}

	@GameTest(template = "empty_large", timeoutTicks = 200)
	public static void compatCheckABitsNBobsChainTurnsWithTheBuild(GameTestHelper helper) throws BitsChains.Refused {
		if (CompatChecks.absent(helper, BitsChains.MOD_ID))
			return;
		Bench bench = new Bench(helper, GameType.CREATIVE);
		BlockState cog = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(BitsChains.MOD_ID + ":small_flanged_cogwheel"))
			.defaultBlockState()
			.setValue(BlockStateProperties.AXIS, Direction.Axis.X);
		BlockPos near = new BlockPos(2, 2, 2), far = new BlockPos(2, 2, 6);
		bench.put(near, cog);
		bench.put(far, cog);
		BitsChains.Loop loop = BitsChains.loop(bench.designer.build()
			.level(), List.of(DesignerGrid.at(near), DesignerGrid.at(far)), new ItemStack(Items.CHAIN, 64));
		helper.assertTrue(loop != null && loop.place(bench.designer.build()
			.level(), true), "A chain runs round the two cogwheels");
		bench.designer.changed();
		helper.assertTrue(chained(bench) == 2, "Both cogwheels are on the chain: " + chained(bench));

		// Three askings to a tick: the screen is obeyed only so often
		var sequence = helper.startSequence();
		for (int turn = 1; turn <= 4; turn++) {
			int made = turn;
			sequence = sequence.thenExecuteAfter(2, () -> {
				helper.assertTrue(bench.turn(), "The build turns");
				helper.assertTrue(chained(bench) == 2, "Turned " + made + " times both are still on it: " + chained(bench));
				// And it slides as it turned: what a cogwheel keeps of its chain holds whatever cell it is in
				helper.assertTrue(bench.nudge(Direction.EAST), "It slides");
				helper.assertTrue(chained(bench) == 2, "Slid, both are still on it: " + chained(bench));
				helper.assertTrue(bench.nudge(Direction.WEST), "and back");
			});
		}
		sequence.thenSucceed();
	}

	private static long chained(Bench bench) {
		return bench.designer.build()
			.blocks()
			.stream()
			.filter(at -> BitsChains.hasChain(bench.designer.build()
				.level(), at))
			.count();
	}

	/** Trying out each side the engine can stand, with the run that rates it: a turn must not change what it makes. */
	@GameTest(template = "empty_large", timeoutTicks = 1600)
	public static void aTurnedEngineMakesTheSameTorque(GameTestHelper helper) throws BlueprintException {
		Bench bench = new Bench(helper, GameType.CREATIVE);
		loadFuelled(helper, bench.designer, BlueprintRigs.recordedTestEngineSmall(helper));
		EveryTick.run(helper, bench.designer::watch);
		float[] first = {0};
		Runnable rated = () -> helper.assertTrue(bench.designer.report()
			.figures() != null && bench.designer.report()
				.figures()
				.peakTorque() > 0, "Not rated yet: " + bench.designer.report());
		Runnable same = () -> {
			rated.run();
			float now = bench.designer.report()
				.figures()
				.peakTorque();
			helper.assertTrue(Math.abs(now - first[0]) < first[0] * 0.01, "It makes " + now + " turned, " + first[0] + " before");
		};
		helper.startSequence()
			.thenWaitUntil(rated)
			.thenExecute(() -> {
				first[0] = bench.designer.report()
					.figures()
					.peakTorque();
				helper.assertTrue(bench.turn(), "A quarter");
			})
			.thenWaitUntil(same)
			// The second quarter is the one that has to mirror the engine to keep it running its own way
			.thenExecute(() -> helper.assertTrue(bench.turn(), "Half"))
			.thenWaitUntil(same)
			.thenExecute(() -> helper.assertTrue(bench.turn(), "Three quarters"))
			.thenWaitUntil(same)
			.thenSucceed();
	}

	/**
	 * Throws at uneven angles under a flat four: a turn that ran the crank the other way round, or left a throw's angle as it was,
	 * would move a top dead centre, and with it the firing order.
	 */
	@GameTest(template = "empty_large", timeoutTicks = 200)
	public static void everyTopDeadCentreStaysWhereItWasThroughATurn(GameTestHelper helper) {
		Bench bench = new Bench(helper, GameType.CREATIVE);
		for (int x = 3; x <= 7; x++)
			bench.put(new BlockPos(x, 1, 4), (x % 2 == 0 ? CEBlocks.CRANK_THROW : CEBlocks.CRANKSHAFT).getDefaultState()
				.setValue(BlockStateProperties.AXIS, Direction.Axis.X));
		for (int x = 4; x <= 6; x += 2)
			for (Direction side : new Direction[] {Direction.NORTH, Direction.SOUTH})
				bench.put(new BlockPos(x, 1, 4).relative(side), CEBlocks.CYLINDER.getDefaultState()
					.setValue(CylinderBlock.FACING, side)
					.setValue(CylinderBlock.HAS_PISTON, true)
					.setValue(CylinderBlock.HAS_ROD, true));
		((CrankshaftBlockEntity) bench.entity(new BlockPos(6, 1, 4))).throwAngle.setValue(2);
		bench.designer.changed();
		List<Long> before = topDeadCentres(bench);
		helper.assertTrue(before.size() == 4 && before.stream()
			.distinct()
			.count() == 4, "Four cylinders, each at its own angle: " + before);

		helper.runAfterDelay(2, () -> {
			for (int turn = 1; turn <= 4; turn++) {
				helper.assertTrue(bench.turn(), "The build turns");
				List<Long> now = topDeadCentres(bench);
				helper.assertTrue(now.equals(before), "Turned " + turn + " times: " + now + " was " + before);
			}
			helper.succeed();
		});
	}

	/** Each cylinder's top dead centre in whole degrees of the crank, lowest first. */
	private static List<Long> topDeadCentres(Bench bench) {
		BlockPos crank = cells(bench.designer).stream()
			.filter(cell -> bench.entity(cell) instanceof CrankshaftBlockEntity)
			.findFirst()
			.orElseThrow();
		EngineLayout layout = EngineScanner.scan(bench.designer.build()
			.level(), DesignerGrid.at(crank));
		return layout == null ? List.of()
			: layout.cylinders()
				.stream()
				.map(cylinder -> Math.floorMod(Math.round(cylinder.tdcAngle()), 360L))
				.sorted()
				.toList();
	}

	@GameTest(template = "empty_large", timeoutTicks = 200)
	public static void aWideTankAndAVaultTurnWhole(GameTestHelper helper) {
		Bench bench = new Bench(helper, GameType.CREATIVE);
		for (int x = 2; x <= 3; x++)
			for (int z = 2; z <= 3; z++)
				bench.put(new BlockPos(x, 0, z), AllBlocks.FLUID_TANK.getDefaultState());
		for (int x = 6; x <= 8; x++)
			bench.put(new BlockPos(x, 0, 2), AllBlocks.ITEM_VAULT.getDefaultState()
				.setValue(BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.X));
		// Joined as the designer joins them, by sliding the build once
		bench.designer.changed();
		helper.assertTrue(bench.nudge(Direction.SOUTH), "The build slides");
		FluidTankBlockEntity tank = ((FluidTankBlockEntity) bench.entity(new BlockPos(2, 0, 3))).getControllerBE();
		helper.assertTrue(tank.getWidth() == 2, "Four tanks stand as one: " + tank.getWidth());
		tank.getTankInventory()
			.fill(new FluidStack(Fluids.WATER, 9000), FluidAction.EXECUTE);
		bench.designer.changed();

		helper.runAfterDelay(2, () -> {
			for (int turn = 1; turn <= 3; turn++) {
				helper.assertTrue(bench.turn(), "The build turns");
				int tanks = 0, vaults = 0;
				for (BlockPos cell : cells(bench.designer)) {
					BlockEntity entity = bench.entity(cell);
					if (entity instanceof FluidTankBlockEntity part) {
						FluidTankBlockEntity led = part.getControllerBE();
						helper.assertTrue(led != null && led.getWidth() == 2 && led.getTankInventory()
							.getFluidAmount() == 9000, "Turned " + turn + " times, one full tank of two across: " + led);
						tanks++;
					} else if (entity instanceof ItemVaultBlockEntity part) {
						helper.assertTrue(((IMultiBlockEntityContainer) part.getControllerBE()).getHeight() == 3,
							"Turned " + turn + " times, one vault of three");
						vaults++;
					}
				}
				helper.assertTrue(tanks == 4 && vaults == 3, "All of them: " + tanks + " tanks, " + vaults + " vaults");
			}
			helper.succeed();
		});
	}

	@GameTest(template = "empty_large", timeoutTicks = 200)
	public static void aBeltAndALockedManifoldTurnWithTheBuild(GameTestHelper helper) {
		Bench bench = new Bench(helper, GameType.CREATIVE);
		BlockState shaft = AllBlocks.SHAFT.getDefaultState()
			.setValue(BlockStateProperties.AXIS, Direction.Axis.X);
		BlockPos near = new BlockPos(2, 2, 2), far = new BlockPos(2, 2, 5);
		bench.put(near, shaft);
		bench.put(far, shaft);
		BeltConnectorItem.createBelts(bench.designer.build()
			.level(), DesignerGrid.at(near), DesignerGrid.at(far));
		BeltBlock.initBelt(bench.designer.build()
			.level(), DesignerGrid.at(near));
		BlockPos pipe = new BlockPos(6, 0, 2);
		bench.put(pipe, CEBlocks.INTAKE_MANIFOLD.getDefaultState());
		((RunLockedBlockEntity) bench.entity(pipe)).setRunLock(RunLock.X);
		bench.designer.changed();
		helper.assertTrue(AllItems.BELT_CONNECTOR.asStack()
			.getCount() == 1 && belts(bench) == 4, "A belt of four stands: " + belts(bench));

		helper.runAfterDelay(2, () -> {
			for (int turn = 1; turn <= 4; turn++) {
				helper.assertTrue(bench.turn(), "The build turns");
				helper.assertTrue(belts(bench) == 4, "Turned " + turn + " times the belt is whole: " + belts(bench));
				RunLock lock = cells(bench.designer).stream()
					.map(bench::entity)
					.filter(RunLockedBlockEntity.class::isInstance)
					.map(entity -> ((RunLockedBlockEntity) entity).runLock())
					.findFirst()
					.orElse(null);
				helper.assertTrue(lock == (turn % 2 == 1 ? RunLock.Z : RunLock.X), "and the lock with it: " + lock);
			}
			helper.succeed();
		});
	}

	/** The belt segments that all name one segment of the belt as the one they are led by. */
	private static int belts(Bench bench) {
		List<BeltBlockEntity> found = cells(bench.designer).stream()
			.map(bench::entity)
			.filter(BeltBlockEntity.class::isInstance)
			.map(BeltBlockEntity.class::cast)
			.toList();
		return (int) found.stream()
			.filter(belt -> belt.beltLength == 4 && belt.getController() != null && found.stream()
				.anyMatch(other -> other.getBlockPos()
					.equals(belt.getController())))
			.count();
	}
}
