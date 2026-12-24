package com.createengines.gametest;

import static com.createengines.gametest.BlueprintRigs.recordedTestEngine;

import java.util.List;

import com.createengines.CreateEngines;
import com.createengines.content.WearService;
import com.createengines.content.blueprint.RecordedBlueprint;
import com.createengines.content.cylinder.CylinderBlock;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.createengines.content.pack.PackRules;
import com.createengines.content.pack.PackSize;
import com.createengines.content.pack.bench.BenchAction;
import com.createengines.content.pack.bench.BenchCommands;
import com.createengines.content.pack.bench.BenchEditor;
import com.createengines.content.pack.bench.BenchGrid;
import com.createengines.content.pack.bench.EngineBenchBlockEntity;
import com.createengines.content.pack.bench.EngineBenchMenu;
import com.createengines.engine.blueprint.BlueprintException;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEComponents;
import com.createengines.registry.CEFluids;
import com.createengines.registry.CEItems;
import com.createengines.registry.CEPackBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Benchtop designer, stage 2 (docs/ROADMAP-3.0.md): the bench's editor, on the server. Blocks placed, parts fitted and taken
 * out move items exactly as in the world; a blueprint and a packed engine load onto the bench and pack again; a broken bench
 * hands everything back; and an ask from the screen is obeyed only for a player who has the bench open.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class BenchEditorGameTests {

	private static final BlockPos BENCH = new BlockPos(14, 2, 2);
	private static final BlockPos CELL = new BlockPos(2, 0, 2);

	/** A blueprint with {@code recorded} in it. */
	private static ItemStack blueprint(RecordedBlueprint recorded) {
		ItemStack stack = new ItemStack(CEItems.BLUEPRINT.get());
		stack.set(CEComponents.BLUEPRINT.get(), recorded);
		return stack;
	}

	private static RecordedBlueprint recordedOn(ItemStack stack) {
		return stack.get(CEComponents.BLUEPRINT.get());
	}

	private static final class Held implements BenchEditor.Hand {
		ItemStack stack = ItemStack.EMPTY;

		@Override
		public ItemStack get() {
			return stack;
		}

		@Override
		public void set(ItemStack next) {
			stack = next;
		}
	}

	private static EngineBenchBlockEntity bench(GameTestHelper helper) {
		helper.setBlock(BENCH, CEPackBlocks.ENGINE_BENCH.getDefaultState());
		return (EngineBenchBlockEntity) helper.getBlockEntity(BENCH);
	}

	private static Player player(GameTestHelper helper, GameType mode) {
		Player player = helper.makeMockPlayer(mode);
		player.setPos(Vec3.atCenterOf(helper.absolutePos(BENCH.north(2))));
		return player;
	}

	private static boolean edit(GameTestHelper helper, Player player, EngineBenchBlockEntity bench, BenchEditor.Op op, BlockPos cell,
		Direction face, Held held) {
		boolean changed = BenchEditor.apply(player, helper.getLevel(), bench.getBlockPos(), bench.build(), op,
			new BenchEditor.Aim(cell, face, new Vec3(0.5, face == Direction.UP ? 1 : 0.5, 0.5), 0, 45), held,
			drop -> player.getInventory()
				.add(drop));
		if (changed)
			bench.changed();
		return changed;
	}

	private static BlockState standing(EngineBenchBlockEntity bench, BlockPos cell) {
		return bench.build()
			.level()
			.getBlockState(BenchGrid.at(cell));
	}

	private static int count(Player player, ItemStack like) {
		int total = 0;
		for (int slot = 0; slot < player.getInventory()
			.getContainerSize(); slot++)
			if (ItemStack.isSameItem(player.getInventory()
				.getItem(slot), like))
				total += player.getInventory()
					.getItem(slot)
					.getCount();
		return total;
	}

	private static int everything(Player player) {
		int total = 0;
		for (int slot = 0; slot < player.getInventory()
			.getContainerSize(); slot++)
			total += player.getInventory()
				.getItem(slot)
				.getCount();
		return total;
	}

	@GameTest(template = "empty_large", timeoutTicks = 200)
	public static void aBlockAndItsPartsArePaidForAndHandedBackWithTheirWear(GameTestHelper helper) {
		EngineBenchBlockEntity bench = bench(helper);
		Player player = player(helper, GameType.SURVIVAL);
		Held held = new Held();
		ItemStack cylinder = CEBlocks.CYLINDER.asStack();

		held.stack = CEBlocks.CYLINDER.asStack(2);
		helper.assertTrue(edit(helper, player, bench, BenchEditor.Op.USE, CELL, Direction.UP, held), "A cylinder goes on the floor");
		helper.assertTrue(standing(bench, CELL).is(CEBlocks.CYLINDER.get()), "It stands in the cell: " + standing(bench, CELL));
		helper.assertTrue(held.stack.getCount() == 1, "One cylinder was paid: " + held.stack);

		ItemStack worn = WearService.withWear(CEItems.PISTON.asStack(), 0.4);
		held.stack = worn.copy();
		edit(helper, player, bench, BenchEditor.Op.USE, CELL, Direction.UP, held);
		helper.assertTrue(standing(bench, CELL).getValue(CylinderBlock.HAS_PISTON), "The piston is fitted");
		helper.assertTrue(held.stack.isEmpty(), "The piston left the hand: " + held.stack);

		edit(helper, player, bench, BenchEditor.Op.TAKE_PART, CELL, Direction.UP, held);
		helper.assertTrue(!standing(bench, CELL).getValue(CylinderBlock.HAS_PISTON), "The piston is out again");
		ItemStack back = ItemStack.EMPTY;
		for (int slot = 0; slot < player.getInventory()
			.getContainerSize(); slot++)
			if (player.getInventory()
				.getItem(slot)
				.is(CEItems.PISTON.get()))
				back = player.getInventory()
					.getItem(slot);
		helper.assertTrue(back.getCount() == 1 && Math.abs(WearService.wearOf(back) - 0.4) < 1e-6,
			"It comes back with the wear it had, mended by nothing: " + back + " " + WearService.wearOf(back));

		edit(helper, player, bench, BenchEditor.Op.TAKE_BLOCK, CELL, Direction.UP, held);
		helper.assertTrue(bench.build()
			.isEmpty(), "The bench is empty again");
		helper.assertTrue(count(player, cylinder) == 1 && everything(player) == 2,
			"The cylinder and the piston came back, and nothing else: " + everything(player));
		helper.succeed();
	}

	@GameTest(template = "empty_large", timeoutTicks = 400)
	public static void aBlueprintLoadsForEveryPartAndTakingItApartGivesThemAll(GameTestHelper helper) throws BlueprintException {
		RecordedBlueprint recorded = recordedTestEngine(helper);
		EngineBenchBlockEntity bench = bench(helper);
		Player player = player(helper, GameType.SURVIVAL);
		Held held = new Held();
		held.stack = blueprint(recorded);

		helper.assertTrue(!BenchCommands.load(player, bench, held) && bench.build()
			.isEmpty(), "With no parts, nothing is loaded");

		EngineBenchGameTests.giveWhatItCosts(player, recorded);
		int paid = everything(player);
		helper.assertTrue(BenchCommands.load(player, bench, held), "With every part it loads");
		helper.assertTrue(everything(player) == 0, "Every part is taken: " + everything(player) + " left");
		helper.assertTrue(bench.build()
			.blocks()
			.size() == recorded.parts(), "Every part stands: " + bench.build()
				.blocks()
				.size() + " of " + recorded.parts());
		helper.assertTrue(bench.report()
			.packs() && bench.report()
				.cylinders() > 0, "The bench finds one engine in it: " + bench.report());

		BenchCommands.clear(player, helper.getLevel(), bench, drop -> player.getInventory()
			.add(drop));
		helper.assertTrue(bench.build()
			.isEmpty(), "Cleared, nothing stands");
		helper.assertTrue(everything(player) == paid, "Every part comes back: " + everything(player) + " of " + paid);
		helper.succeed();
	}

	@GameTest(template = "empty_large", timeoutTicks = 400)
	public static void whatIsBuiltPacksAndAPackGoesBackOnTheBench(GameTestHelper helper) throws BlueprintException {
		RecordedBlueprint recorded = recordedTestEngine(helper);
		EngineBenchBlockEntity bench = bench(helper);
		Player player = player(helper, GameType.CREATIVE);
		Held held = new Held();
		held.stack = blueprint(recorded);
		BenchCommands.load(player, bench, held);

		Held blank = new Held();
		blank.stack = new ItemStack(CEItems.BLUEPRINT.get());
		helper.assertTrue(BenchCommands.record(player, bench, blank) && recordedOn(blank.stack)
			.parts() == recorded.parts(), "The bench records what stands on it: " + blank.stack);

		helper.assertTrue(BenchCommands.pack(player, bench), "What stands packs");
		helper.assertTrue(bench.build()
			.isEmpty() && bench.report()
				.empty(), "Packing empties the bench");
		ItemStack pack = ItemStack.EMPTY;
		for (int slot = 0; slot < player.getInventory()
			.getContainerSize(); slot++)
			if (player.getInventory()
				.getItem(slot)
				.is(CEPackBlocks.PACKED_ENGINE.asItem()))
				pack = player.getInventory()
					.getItem(slot);
		helper.assertTrue(!pack.isEmpty(), "The player is handed a Packed Engine");

		Player survival = player(helper, GameType.SURVIVAL);
		held.stack = pack.copy();
		helper.assertTrue(BenchCommands.load(survival, bench, held), "A Packed Engine loads back onto the bench");
		helper.assertTrue(held.stack.isEmpty(), "and is used up doing so: " + held.stack);
		helper.assertTrue(bench.build()
			.blocks()
			.size() == recorded.parts(), "with all its blocks");
		helper.assertTrue(!BenchCommands.load(survival, bench, held), "A bench that holds a build takes no other");
		helper.succeed();
	}

	/** The recorded engine loaded onto the bench, with fuel poured into its head. */
	private static void loadFuelled(GameTestHelper helper, EngineBenchBlockEntity bench, RecordedBlueprint recorded) {
		Held held = new Held();
		held.stack = blueprint(recorded);
		BenchCommands.load(player(helper, GameType.CREATIVE), bench, held);
		helper.assertTrue(!bench.report()
			.fuelled(), "A blueprint brings no fuel");
		for (BlockPos at : bench.build()
			.blocks())
			if (bench.build()
				.level()
				.getBlockEntity(at) instanceof CylinderHeadBlockEntity head)
				head.tank()
					.fill(new FluidStack(CEFluids.DIESEL.get()
						.getSource(), 250), FluidAction.EXECUTE);
		bench.changed();
		helper.assertTrue(bench.report()
			.fuelled(), "Fuel poured into a head is seen");
	}

	@GameTest(template = "empty_large", timeoutTicks = 600)
	public static void aFuelledBuildIsRatedAtTheBenchsSize(GameTestHelper helper) throws BlueprintException {
		RecordedBlueprint recorded = BlueprintRigs.recordedTestEngineSmall(helper);
		EngineBenchBlockEntity bench = bench(helper);
		loadFuelled(helper, bench, recorded);
		EveryTick.run(helper, bench::watch);
		helper.succeedWhen(() -> helper.assertTrue(bench.report()
			.figures() != null && bench.report()
				.figures()
				.peakTorque() > 0, "The build is rated: " + bench.report()));
	}

	@GameTest(template = "empty_large", timeoutTicks = 600)
	public static void aBuildThatMakesNoPowerIsSaidToNotLeftMeasuring(GameTestHelper helper) throws BlueprintException {
		// The tuned recording: its throw angle was moved without retiming it, so it makes no torque
		RecordedBlueprint recorded = recordedTestEngine(helper);
		EngineBenchBlockEntity bench = bench(helper);
		loadFuelled(helper, bench, recorded);
		EveryTick.run(helper, bench::watch);
		helper.succeedWhen(() -> helper.assertTrue(bench.report()
			.measured() && bench.report()
				.figures() == null, "The build is found to make nothing: " + bench.report()));
	}

	@GameTest(template = "empty_large", timeoutTicks = 200)
	public static void theBenchObeysOnlyAPlayerWhoHasItOpenAndOnlyInsideItsGrid(GameTestHelper helper) {
		EngineBenchBlockEntity bench = bench(helper);
		Player player = player(helper, GameType.CREATIVE);
		BenchEditor.Aim floor = new BenchEditor.Aim(CELL, Direction.UP, new Vec3(0.5, 0, 0.5), 0, 45);
		ItemStack cylinder = CEBlocks.CYLINDER.asStack(1);

		helper.assertTrue(!BenchAction.edit(7, BenchEditor.Op.USE, floor)
			.apply(player), "A player with no bench open is not obeyed");
		EngineBenchMenu menu = EngineBenchMenu.server(7, player.getInventory(), bench);
		player.containerMenu = menu;
		menu.setCarried(cylinder.copy());
		helper.assertTrue(!BenchAction.edit(8, BenchEditor.Op.USE, floor)
			.apply(player), "Nor for another screen's id");
		for (BlockPos outside : List.of(new BlockPos(-1, 0, 0), new BlockPos(BenchGrid.WIDTH, 0, 0), new BlockPos(0, BenchGrid.HEIGHT, 0)))
			helper.assertTrue(!BenchAction.edit(7, BenchEditor.Op.USE, new BenchEditor.Aim(outside, Direction.UP, Vec3.ZERO, 0, 0))
				.apply(player), "Nor outside the grid: " + outside);
		helper.assertTrue(bench.build()
			.isEmpty(), "Nothing was built by any of those");

		// A new tick's allowance: the asks above spent this one's
		helper.runAfterDelay(1, () -> {
			helper.assertTrue(!new BenchAction(7, 0, 0, CELL, 1, Float.NaN, 0, 0, 0, 45)
				.apply(player), "A place that is no number is not obeyed");
			helper.assertTrue(!new BenchAction(7, 99, 0, CELL, 1, 0, 0, 0, 0, 45).apply(player), "Nor an ask that does not exist");
			helper.assertTrue(BenchAction.edit(7, BenchEditor.Op.USE, floor)
				.apply(player), "The bench's own player is obeyed");
			helper.assertTrue(standing(bench, CELL).is(CEBlocks.CYLINDER.get()), "and the cylinder stands");
			helper.assertTrue(!BenchAction.button(7, BenchAction.SIZE, 9)
				.apply(player), "A size that does not exist is not obeyed");
			helper.assertTrue(!BenchAction.button(7, BenchAction.SIZE, PackSize.EIGHTH.ordinal())
				.apply(player), "and after that many asks in one tick, neither is a good one");
			helper.runAfterDelay(1, () -> {
				helper.assertTrue(BenchAction.button(7, BenchAction.SIZE, PackSize.EIGHTH.ordinal())
					.apply(player) && bench.packSize() == PackSize.EIGHTH, "The next tick it is");
				player.setPos(Vec3.atCenterOf(helper.absolutePos(BENCH)
					.north(40)));
				helper.assertTrue(!BenchAction.button(7, BenchAction.CLEAR, 0)
					.apply(player) && !bench.build()
						.isEmpty(), "A player who has walked away is not obeyed");
				helper.succeed();
			});
		});
	}

	@GameTest(template = "empty_large", timeoutTicks = 400)
	public static void aBrokenBenchHandsBackWhatItHeld(GameTestHelper helper) throws BlueprintException {
		RecordedBlueprint recorded = recordedTestEngine(helper);
		EngineBenchBlockEntity bench = bench(helper);
		Held held = new Held();
		held.stack = blueprint(recorded);
		BenchCommands.load(player(helper, GameType.CREATIVE), bench, held);
		bench.stash()
			.setStackInSlot(0, CEItems.PISTON.asStack(3));
		helper.assertTrue(bench.report()
			.reason() == PackRules.Reason.NONE, "An engine stands on it: " + bench.report());

		helper.setBlock(BENCH, net.minecraft.world.level.block.Blocks.AIR);
		AABB round = new AABB(helper.absolutePos(BENCH)).inflate(3);
		int pistons = 0, cylinders = 0;
		for (ItemEntity item : helper.getLevel()
			.getEntitiesOfClass(ItemEntity.class, round)) {
			if (item.getItem()
				.is(CEItems.PISTON.get()))
				pistons += item.getItem()
					.getCount();
			if (item.getItem()
				.is(CEBlocks.CYLINDER.asItem()))
				cylinders += item.getItem()
					.getCount();
		}
		helper.assertTrue(cylinders > 0, "The build's blocks drop");
		helper.assertTrue(pistons > 3, "with their parts and what was in the stash: " + pistons + " pistons");
		helper.succeed();
	}
}
