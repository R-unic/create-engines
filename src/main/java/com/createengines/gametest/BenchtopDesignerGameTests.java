package com.createengines.gametest;

import static com.createengines.gametest.BlueprintRigs.recordedTestEngine;

import java.util.ArrayList;
import java.util.List;

import com.createengines.CreateEngines;
import com.createengines.content.blueprint.BlueprintBuilder;
import com.createengines.content.blueprint.RecordedBlueprint;
import com.createengines.content.pack.BenchtopDesigner;
import com.createengines.content.pack.BenchtopDesignerBlock;
import com.createengines.content.pack.PackRules;
import com.createengines.content.pack.PackSize;
import com.createengines.content.pack.PackedDesign;
import com.createengines.content.pack.PackedEngine;
import com.createengines.engine.blueprint.Blueprint;
import com.createengines.engine.blueprint.BlueprintCodec;
import com.createengines.engine.blueprint.BlueprintException;
import com.createengines.registry.CEComponents;
import com.createengines.registry.CEItems;
import com.createengines.registry.CEPackBlocks;
import com.createengines.registry.CEPackItems;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Benchtop designer, stage 1 (docs/ROADMAP-3.0.md): the benchtop designer. A recorded blueprint packs at each size into a Packed Engine
 * that holds the design and runs; a survival player pays for every part and loses nothing when it is refused; a blueprint that is
 * not one engine (none, or two) or is damaged is refused, with the reason; the block takes a blueprint and a size from the player.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class BenchtopDesignerGameTests {

	private static final BlockPos DESIGNER = new BlockPos(14, 2, 2);

	private static int carried(Player player) {
		int total = 0;
		for (int slot = 0; slot < player.getInventory()
			.getContainerSize(); slot++)
			total += player.getInventory()
				.getItem(slot)
				.getCount();
		return total;
	}

	private static ItemStack packOf(Player player) {
		for (int slot = 0; slot < player.getInventory()
			.getContainerSize(); slot++)
			if (player.getInventory()
				.getItem(slot)
				.is(CEPackBlocks.PACKED_ENGINE.asItem()))
				return player.getInventory()
					.getItem(slot);
		return ItemStack.EMPTY;
	}

	private static boolean hasPack(Player player) {
		return !packOf(player).isEmpty();
	}

	static void giveWhatItCosts(Player player, RecordedBlueprint recorded) throws BlueprintException {
		for (Blueprint.Part part : BlueprintCodec.decode(recorded.text())
			.parts())
			for (ItemStack stack : BlueprintBuilder.cost(BlueprintBuilder.stateOf(part)))
				player.getInventory()
					.add(stack.copy());
	}

	private static RecordedBlueprint recorded(Blueprint blueprint, String name) throws BlueprintException {
		return new RecordedBlueprint(BlueprintCodec.encode(blueprint), name, blueprint.parts()
			.size());
	}

	private static BlockHitResult hit(GameTestHelper helper, BlockPos at) {
		return new BlockHitResult(Vec3.atCenterOf(helper.absolutePos(at)), Direction.UP, helper.absolutePos(at), false);
	}

	@GameTest(template = "empty_large", timeoutTicks = 400)
	public static void aCreativePlayerPacksABlueprintAtEverySizeAndItRuns(GameTestHelper helper) throws BlueprintException {
		RecordedBlueprint recorded = recordedTestEngine(helper);
		Player player = helper.makeMockPlayer(GameType.CREATIVE);
		for (PackSize size : PackSize.values()) {
			BenchtopDesigner.Result result = BenchtopDesigner.pack(player, helper.getLevel(), recorded, size);
			helper.assertTrue(result.status() == BenchtopDesigner.Status.PACKED, "The designer should pack at " + size + ": " + result);
			ItemStack stack = result.packed();
			helper.assertTrue(stack.is(CEPackBlocks.PACKED_ENGINE.asItem()), "It gives a Packed Engine, not " + stack);
			CompoundTag tag = stack.get(CEComponents.PACKED_DESIGN.get());
			helper.assertTrue(tag != null && tag.getInt("PackSize") == size.ordinal(), "The item keeps its size " + size + ": " + tag);
			PackedDesign design = PackedDesign.load(tag.getCompound("Design"), helper.getLevel()
				.registryAccess());
			helper.assertTrue(design.entries()
				.size() == recorded.parts(), "The design keeps every part: " + design.entries()
					.size() + " of " + recorded.parts());
			PackedEngine engine = PackedEngine.start(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), design, size);
			helper.assertTrue(engine != null, "The packed design should start at " + size);
			for (int i = 0; i < 20; i++)
				engine.tick();
			helper.assertTrue(engine.summary() != null, "The packed engine reports itself at " + size);
		}
		helper.assertTrue(carried(player) == 0, "A creative player is not charged, and the designer hands nothing over itself");
		helper.succeed();
	}

	@GameTest(template = "empty_large", timeoutTicks = 400)
	public static void aSurvivalPlayerPaysForEveryPartAndLosesNothingWhenShort(GameTestHelper helper) throws BlueprintException {
		RecordedBlueprint recorded = recordedTestEngine(helper);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		BenchtopDesigner.Result empty = BenchtopDesigner.pack(player, helper.getLevel(), recorded, PackSize.HALF);
		helper.assertTrue(empty.status() == BenchtopDesigner.Status.MISSING && !empty.lines()
			.isEmpty() && empty.packed()
				.isEmpty(), "Empty-handed, the designer lists what is missing and makes nothing: " + empty);

		giveWhatItCosts(player, recorded);
		BenchtopDesigner.Result bare = BenchtopDesigner.pack(player, helper.getLevel(), recorded, PackSize.QUARTER);
		helper.assertTrue(bare.status() == BenchtopDesigner.Status.MISSING && bare.lines()
			.size() == 1, "Every part and no casing is still short of the casing: " + bare);
		player.getInventory()
			.add(new ItemStack(CEPackItems.QUARTER_PACK_CASING.get()));
		int all = carried(player);
		// One part short: refused, nothing taken
		ItemStack taken = ItemStack.EMPTY;
		for (int slot = 0; slot < player.getInventory()
			.getContainerSize(); slot++) {
			ItemStack held = player.getInventory()
				.getItem(slot);
			if (!held.isEmpty()) {
				taken = held.split(1);
				break;
			}
		}
		BenchtopDesigner.Result short1 = BenchtopDesigner.pack(player, helper.getLevel(), recorded, PackSize.QUARTER);
		helper.assertTrue(short1.status() == BenchtopDesigner.Status.MISSING, "One part short is refused: " + short1);
		helper.assertTrue(carried(player) == all - 1, "A refused pack takes nothing");
		player.getInventory()
			.add(taken);

		BenchtopDesigner.Result done = BenchtopDesigner.pack(player, helper.getLevel(), recorded, PackSize.QUARTER);
		helper.assertTrue(done.status() == BenchtopDesigner.Status.PACKED, "With every part, it packs: " + done);
		helper.assertTrue(carried(player) == 0, "Every part and the casing are taken: " + carried(player) + " left");
		helper.succeed();
	}

	@GameTest(template = "empty_large", timeoutTicks = 400)
	public static void aBlueprintThatIsNotOneEngineIsRefusedWithTheReason(GameTestHelper helper) throws BlueprintException {
		RecordedBlueprint engine = recordedTestEngine(helper);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		giveWhatItCosts(player, engine);
		int all = carried(player);

		// A cylinder alone is no engine
		BenchtopDesigner.Result none = BenchtopDesigner.pack(player, helper.getLevel(), recorded(new Blueprint("Lone", "", List.of(BlueprintRigs.part(0, 0, 0)), null), "Lone"),
			PackSize.HALF);
		helper.assertTrue(none.status() == BenchtopDesigner.Status.REFUSED && none.reason() == PackRules.Reason.NO_ENGINE,
			"A lone cylinder holds no engine: " + none);

		// Two copies of one engine, apart, are two engines
		Blueprint one = BlueprintCodec.decode(engine.text());
		List<Blueprint.Part> parts = new ArrayList<>(one.parts());
		for (Blueprint.Part part : one.parts())
			parts.add(new Blueprint.Part(part.x(), part.y(), part.z() + 12, part.block(), part.state(), part.dials()));
		BenchtopDesigner.Result two = BenchtopDesigner.pack(player, helper.getLevel(), recorded(new Blueprint("Two", "", parts, null), "Two"), PackSize.HALF);
		helper.assertTrue(two.status() == BenchtopDesigner.Status.REFUSED && two.reason() == PackRules.Reason.SEVERAL_ENGINES && !two.lines()
			.isEmpty(), "Two engines are refused and the second's blocks are marked: " + two);

		// Damaged text is a damaged blueprint
		BenchtopDesigner.Result bad = BenchtopDesigner.pack(player, helper.getLevel(), new RecordedBlueprint("CEBP2:not a blueprint", "Bad", 1), PackSize.HALF);
		helper.assertTrue(bad.status() == BenchtopDesigner.Status.BAD_BLUEPRINT, "Damaged text is refused: " + bad);

		helper.assertTrue(carried(player) == all, "A refusal takes nothing");
		helper.succeed();
	}

	@GameTest(template = "empty_large", timeoutTicks = 400)
	public static void theDesignerBlockPacksWhatItIsUsedWithAtItsSize(GameTestHelper helper) throws BlueprintException {
		RecordedBlueprint recorded = recordedTestEngine(helper);
		helper.setBlock(DESIGNER, CEPackBlocks.BENCHTOP_DESIGNER.getDefaultState());
		Player player = helper.makeMockPlayer(GameType.CREATIVE);
		var level = helper.getLevel();

		// A sneaking empty hand turns the size through 1/2, 1/4, 1/8 and round again
		player.setShiftKeyDown(true);
		PackSize[] seen = new PackSize[4];
		seen[0] = BenchtopDesignerBlock.sizeOf(helper.getBlockState(DESIGNER));
		for (int i = 1; i < 4; i++) {
			helper.getBlockState(DESIGNER)
				.useWithoutItem(level, player, hit(helper, DESIGNER));
			seen[i] = BenchtopDesignerBlock.sizeOf(helper.getBlockState(DESIGNER));
		}
		helper.assertTrue(seen[0] == PackSize.HALF && seen[1] == PackSize.QUARTER && seen[2] == PackSize.EIGHTH && seen[3] == PackSize.HALF,
			"The size cycles 1/2, 1/4, 1/8, 1/2: " + List.of(seen));

		// A blank blueprint does nothing; a recorded one packs at the size it is set to
		helper.getBlockState(DESIGNER)
			.useWithoutItem(level, player, hit(helper, DESIGNER));
		player.setShiftKeyDown(false);
		ItemStack blank = new ItemStack(CEItems.BLUEPRINT.get());
		player.setItemInHand(InteractionHand.MAIN_HAND, blank);
		helper.getBlockState(DESIGNER)
			.useItemOn(blank, level, player, InteractionHand.MAIN_HAND, hit(helper, DESIGNER));
		helper.assertTrue(!hasPack(player), "A blank blueprint packs nothing");

		ItemStack plan = new ItemStack(CEItems.BLUEPRINT.get());
		plan.set(CEComponents.BLUEPRINT.get(), recorded);
		player.setItemInHand(InteractionHand.MAIN_HAND, plan);
		helper.getBlockState(DESIGNER)
			.useItemOn(plan, level, player, InteractionHand.MAIN_HAND, hit(helper, DESIGNER));
		ItemStack made = packOf(player);
		helper.assertTrue(!made.isEmpty(), "The designer hands over a Packed Engine");
		helper.assertTrue(made.get(CEComponents.PACKED_DESIGN.get())
			.getInt("PackSize") == PackSize.QUARTER.ordinal(), "It is packed at the size the designer was set to");
		helper.succeed();
	}
}
