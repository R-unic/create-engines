package com.createengines.gametest;

import static com.createengines.gametest.BlueprintRigs.recordedTestEngine;

import java.util.List;

import com.createengines.CreateEngines;
import com.createengines.content.WearService;
import com.createengines.content.blueprint.RecordedBlueprint;
import com.createengines.content.pack.PackSize;
import com.createengines.content.pack.PackedDesign;
import com.createengines.content.pack.PackedEngine;
import com.createengines.content.pack.assembly.PackAssemblyRecipes;
import com.createengines.content.pack.assembly.PackPlan;
import com.createengines.content.pack.designer.BenchtopDesignerBlockEntity;
import com.createengines.content.pack.designer.DesignerAssembly;
import com.createengines.content.pack.designer.DesignerCommands;
import com.createengines.content.pack.designer.DesignerEditor;
import com.createengines.engine.blueprint.BlueprintException;
import com.createengines.registry.CEComponents;
import com.createengines.registry.CEItems;
import com.createengines.registry.CEPackBlocks;
import com.createengines.registry.CEPackItems;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.content.kinetics.deployer.DeployerBlock;
import com.simibubi.create.content.kinetics.deployer.DeployerBlockEntity;
import com.simibubi.create.content.logistics.depot.DepotBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Benchtop designer, stage 3 (docs/ROADMAP-3.0.md): the Engine Plan and the Deployer line. The designer prints what stands on it for
 * one paper; a plan builds the pack by hand or a step at a time for exactly its parts and a casing; only a new part fits; a
 * half-built engine comes apart without loss; and a real powered Deployer does the steps over a depot.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class PackAssemblyGameTests {

	private static final BlockPos DESIGNER = new BlockPos(14, 2, 2);
	private static final BlockPos DEPLOYER = new BlockPos(16, 4, 8);
	private static final BlockPos DEPOT = new BlockPos(16, 2, 8);

	private static final class Held implements DesignerEditor.Hand {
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

	private static Player player(GameTestHelper helper, GameType mode) {
		Player player = helper.makeMockPlayer(mode);
		player.setPos(Vec3.atCenterOf(helper.absolutePos(DESIGNER.north(2))));
		return player;
	}

	private static int count(Player player, net.minecraft.world.item.Item item) {
		int total = 0;
		for (int slot = 0; slot < player.getInventory()
			.getContainerSize(); slot++)
			if (player.getInventory()
				.getItem(slot)
				.is(item))
				total += player.getInventory()
					.getItem(slot)
					.getCount();
		return total;
	}

	private static ItemStack first(Player player, net.minecraft.world.item.Item item) {
		for (int slot = 0; slot < player.getInventory()
			.getContainerSize(); slot++)
			if (player.getInventory()
				.getItem(slot)
				.is(item))
				return player.getInventory()
					.getItem(slot);
		return ItemStack.EMPTY;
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

	private static void give(Player player, List<PackPlan.Need> needs) {
		for (PackPlan.Need need : needs)
			for (int i = 0; i < need.count(); i++)
				player.getInventory()
					.add(new ItemStack(need.item()));
	}

	/** A designer with the recorded test engine on it. */
	private static BenchtopDesignerBlockEntity loaded(GameTestHelper helper, RecordedBlueprint recorded) {
		helper.setBlock(DESIGNER, CEPackBlocks.BENCHTOP_DESIGNER.getDefaultState());
		BenchtopDesignerBlockEntity designer = (BenchtopDesignerBlockEntity) helper.getBlockEntity(DESIGNER);
		Held held = new Held();
		ItemStack blueprint = new ItemStack(CEItems.BLUEPRINT.get());
		blueprint.set(CEComponents.BLUEPRINT.get(), recorded);
		held.stack = blueprint;
		helper.assertTrue(DesignerCommands.load(player(helper, GameType.CREATIVE), designer, held), "The blueprint loads");
		return designer;
	}

	/** The plan the designer prints of the recorded test engine. */
	private static ItemStack printed(GameTestHelper helper, RecordedBlueprint recorded) {
		BenchtopDesignerBlockEntity designer = loaded(helper, recorded);
		Player player = player(helper, GameType.CREATIVE);
		helper.assertTrue(DesignerAssembly.print(player, designer), "The design prints");
		ItemStack plan = first(player, CEPackItems.ENGINE_PLAN.get());
		helper.assertTrue(!plan.isEmpty() && PackPlan.read(plan) != null, "An Engine Plan comes out: " + plan);
		return plan.copy();
	}

	@GameTest(template = "empty_large", timeoutTicks = 400)
	public static void theDesignerPrintsForOnePaperAndKeepsTheDesign(GameTestHelper helper) throws BlueprintException {
		RecordedBlueprint recorded = recordedTestEngine(helper);
		BenchtopDesignerBlockEntity designer = loaded(helper, recorded);
		Player player = player(helper, GameType.SURVIVAL);
		helper.assertTrue(!DesignerAssembly.print(player, designer) && everything(player) == 0, "Without paper nothing is printed");
		player.getInventory()
			.add(new ItemStack(Items.PAPER, 2));
		helper.assertTrue(DesignerAssembly.print(player, designer), "With paper it prints");
		helper.assertTrue(count(player, Items.PAPER) == 1 && count(player, CEPackItems.ENGINE_PLAN.get()) == 1,
			"One paper is used for one plan: " + everything(player));
		helper.assertTrue(designer.build()
			.blocks()
			.size() == recorded.parts(), "The design stays on the designer");
		var tag = PackPlan.read(first(player, CEPackItems.ENGINE_PLAN.get()));
		helper.assertTrue(PackPlan.size(tag) == PackSize.THIRD && PackPlan.total(tag) >= recorded.parts(),
			"The plan is of the designer's size and bills every block and part: " + PackPlan.total(tag));
		helper.succeed();
	}

	@GameTest(template = "empty_large", timeoutTicks = 400)
	public static void aPlanBuildsAPackByHandForItsPartsAndACasing(GameTestHelper helper) throws BlueprintException {
		RecordedBlueprint recorded = recordedTestEngine(helper);
		ItemStack plan = printed(helper, recorded);
		var tag = PackPlan.read(plan);
		BenchtopDesignerBlockEntity designer = (BenchtopDesignerBlockEntity) helper.getBlockEntity(DESIGNER);
		Player player = player(helper, GameType.SURVIVAL);
		give(player, PackPlan.parts(tag));
		int parts = everything(player);
		helper.assertTrue(parts == PackPlan.total(tag), "The pockets hold the bill: " + parts);
		helper.assertTrue(!DesignerAssembly.build(player, designer, plan) && everything(player) == parts, "With no casing nothing is taken");
		player.getInventory()
			.add(new ItemStack(CEPackItems.FIFTH_PACK_CASING.get()));
		helper.assertTrue(!DesignerAssembly.build(player, designer, plan), "A casing of another size does not do");
		player.getInventory()
			.add(new ItemStack(CEPackItems.THIRD_PACK_CASING.get()));
		helper.assertTrue(DesignerAssembly.build(player, designer, plan), "With every part and its casing it is built");
		helper.assertTrue(everything(player) == 2 && count(player, CEPackItems.FIFTH_PACK_CASING.get()) == 1,
			"The pack and the other casing are all that is left: " + everything(player));
		helper.assertTrue(plan.getCount() == 1, "The plan is kept");

		ItemStack pack = first(player, CEPackBlocks.PACKED_ENGINE.asItem());
		CompoundTag packed = pack.get(CEComponents.PACKED_DESIGN.get());
		helper.assertTrue(packed != null && packed.getInt("PackSize") == PackSize.THIRD.ordinal(), "It is a pack of the plan's size");
		PackedDesign design = PackedDesign.load(packed.getCompound("Design"), helper.getLevel()
			.registryAccess());
		helper.assertTrue(design.entries()
			.size() == recorded.parts(), "holding every block");
		helper.assertTrue(PackedEngine.start(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), design, PackSize.THIRD) != null,
			"and it starts as an engine");
		helper.succeed();
	}

	@GameTest(template = "empty_large", timeoutTicks = 400)
	public static void aPlanLoadsOntoTheDesignerForItsParts(GameTestHelper helper) throws BlueprintException {
		RecordedBlueprint recorded = recordedTestEngine(helper);
		ItemStack plan = printed(helper, recorded);
		BenchtopDesignerBlockEntity designer = (BenchtopDesignerBlockEntity) helper.getBlockEntity(DESIGNER);
		Player player = player(helper, GameType.SURVIVAL);
		DesignerCommands.clear(player(helper, GameType.CREATIVE), helper.getLevel(), designer, drop -> {
		});
		Held held = new Held();
		held.stack = plan;
		helper.assertTrue(!DesignerCommands.load(player, designer, held) && designer.build()
			.isEmpty(), "With no parts nothing is laid out");
		give(player, PackPlan.parts(PackPlan.read(plan)));
		helper.assertTrue(DesignerCommands.load(player, designer, held), "With every part the plan loads");
		helper.assertTrue(everything(player) == 0 && held.stack.getCount() == 1, "The parts are paid and the plan is kept");
		helper.assertTrue(designer.report()
			.packs() && designer.build()
				.blocks()
				.size() == recorded.parts(), "The same engine stands on it: " + designer.report());
		helper.succeed();
	}

	@GameTest(template = "empty_large", timeoutTicks = 400)
	public static void everyStepTakesTheNextNewPartAndAHalfBuiltEngineComesApart(GameTestHelper helper) throws BlueprintException {
		ItemStack plan = printed(helper, recordedTestEngine(helper));
		var tag = PackPlan.read(plan);
		ItemStack casing = new ItemStack(CEPackItems.THIRD_PACK_CASING.get());
		helper.assertTrue(PackAssemblyRecipes.step(new ItemStack(CEPackItems.NINTH_PACK_CASING.get()), plan)
			.isEmpty(), "A casing of another size starts nothing");
		helper.assertTrue(PackAssemblyRecipes.step(casing, new ItemStack(CEPackItems.ENGINE_PLAN.get()))
			.isEmpty(), "A plan with nothing on it starts nothing");

		ItemStack made = PackAssemblyRecipes.step(casing, plan);
		helper.assertTrue(made.is(CEPackItems.ENGINE_ASSEMBLY.get()) && PackPlan.fitted(PackPlan.read(made)) == 0,
			"The plan starts an engine in its casing: " + made);
		var next = PackPlan.next(PackPlan.read(made));
		helper.assertTrue(PackAssemblyRecipes.step(made, plan)
			.isEmpty() && PackAssemblyRecipes.step(made, new ItemStack(Items.STICK))
				.isEmpty(), "Only the part it asks for fits");
		helper.assertTrue(PackAssemblyRecipes.step(made, WearService.withWear(new ItemStack(next), 0.3))
			.isEmpty(), "A worn one does not");

		ItemStack third = made;
		for (int i = 0; i < 3; i++)
			third = PackAssemblyRecipes.step(third, new ItemStack(PackPlan.next(PackPlan.read(third))));
		Player player = player(helper, GameType.SURVIVAL);
		ItemStack half = third.copy();
		helper.assertTrue(DesignerAssembly.dismantle(player, half) && half.isEmpty(), "A half-built engine comes apart");
		helper.assertTrue(everything(player) == 4 && count(player, CEPackItems.THIRD_PACK_CASING.get()) == 1,
			"giving its casing and the three parts in it: " + everything(player));

		ItemStack current = made;
		for (int i = 0; i < PackPlan.total(tag); i++) {
			helper.assertTrue(current.is(CEPackItems.ENGINE_ASSEMBLY.get()), "Still in assembly after " + i + " parts");
			current = PackAssemblyRecipes.step(current, new ItemStack(PackPlan.next(PackPlan.read(current))));
		}
		helper.assertTrue(current.is(CEPackBlocks.PACKED_ENGINE.asItem()) && current.has(CEComponents.PACKED_DESIGN.get()),
			"The last part leaves a Packed Engine: " + current);
		helper.assertTrue(!current.get(CEComponents.PACKED_DESIGN.get())
			.contains("Parts"), "which carries the design and not the bill");
		helper.succeed();
	}

	@GameTest(template = "empty_large", timeoutTicks = 200)
	public static void aPlanThatMakesNoSenseIsBlank(GameTestHelper helper) {
		ItemStack stack = new ItemStack(CEPackItems.ENGINE_PLAN.get());
		for (String id : List.of("nothing:at_all", "not an id", "minecraft:air")) {
			CompoundTag tag = new CompoundTag();
			tag.put("Design", new CompoundTag());
			ListTag parts = new ListTag();
			CompoundTag one = new CompoundTag();
			one.putString("id", id);
			one.putInt("n", 1);
			parts.add(one);
			tag.put("Parts", parts);
			stack.set(CEComponents.ENGINE_PLAN.get(), tag);
			helper.assertTrue(PackPlan.read(stack) == null, "A part that is no item makes a blank plan: " + id);
		}
		CompoundTag huge = new CompoundTag();
		huge.put("Design", new CompoundTag());
		ListTag parts = new ListTag();
		for (int i = 0; i < 2; i++) {
			CompoundTag one = new CompoundTag();
			one.putString("id", "minecraft:paper");
			one.putInt("n", Integer.MAX_VALUE);
			parts.add(one);
		}
		huge.put("Parts", parts);
		stack.set(CEComponents.ENGINE_PLAN.get(), huge);
		helper.assertTrue(PackPlan.read(stack) == null, "and so do counts no design could have");
		helper.assertTrue(PackAssemblyRecipes.step(new ItemStack(CEPackItems.THIRD_PACK_CASING.get()), stack)
			.isEmpty(), "A blank plan starts nothing");
		helper.succeed();
	}

	/** Gives the Deployer an item through its own item handler, replacing what it held. */
	private static void hold(GameTestHelper helper, ItemStack stack) {
		var handler = helper.getLevel()
			.getCapability(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK, helper.absolutePos(DEPLOYER), null);
		helper.assertTrue(handler != null, "the Deployer has an item handler");
		for (int slot = 0; slot < handler.getSlots(); slot++)
			handler.extractItem(slot, 64, false);
		helper.assertTrue(handler.insertItem(0, stack, false)
			.isEmpty(), "the Deployer took the " + stack);
	}

	@GameTest(template = "empty_large", batch = "pack-assembly", timeoutTicks = 800)
	public static void aPoweredDeployerStartsAnEngineFromAPlanAndFitsAPart(GameTestHelper helper) throws BlueprintException {
		ItemStack plan = printed(helper, recordedTestEngine(helper));
		helper.setBlock(DEPOT, AllBlocks.DEPOT.getDefaultState());
		helper.setBlock(DEPLOYER, AllBlocks.DEPLOYER.getDefaultState()
			.setValue(DeployerBlock.FACING, Direction.DOWN));
		DeployerBlockEntity deployer = (DeployerBlockEntity) helper.getBlockEntity(DEPLOYER);
		DepotBehaviour depot = BlockEntityBehaviour.get((net.minecraft.world.level.block.entity.BlockEntity) helper.getBlockEntity(DEPOT),
			DepotBehaviour.TYPE);
		int start = 5;
		helper.runAfterDelay(start, () -> {
			hold(helper, plan.copy());
			depot.setHeldItem(new TransportedItemStack(new ItemStack(CEPackItems.THIRD_PACK_CASING.get())));
			// A speed set by hand, with no network behind it, is cleared again within 60 ticks: keep it turning
			EveryTick.run(helper, () -> deployer.setSpeed(32));
		});
		helper.runAfterDelay(start + 300, () -> {
			ItemStack started = depot.getHeldItemStack();
			helper.assertTrue(started.is(CEPackItems.ENGINE_ASSEMBLY.get()), "The casing is now an engine in assembly: " + started);
			ItemStack held = deployer.getPlayer()
				.getMainHandItem();
			helper.assertTrue(held.is(CEPackItems.ENGINE_PLAN.get()) && held.getCount() == 1, "The Deployer keeps the plan: " + held);
			hold(helper, new ItemStack(PackPlan.next(PackPlan.read(started))));
		});
		helper.runAfterDelay(start + 600, () -> {
			ItemStack fitted = depot.getHeldItemStack();
			helper.assertTrue(fitted.is(CEPackItems.ENGINE_ASSEMBLY.get()) && PackPlan.fitted(PackPlan.read(fitted)) == 1,
				"The Deployer fitted the part it asked for: " + fitted);
			helper.assertTrue(deployer.getPlayer()
				.getMainHandItem()
				.isEmpty(), "and used it up: " + deployer.getPlayer()
					.getMainHandItem());
			helper.succeed();
		});
	}
}
