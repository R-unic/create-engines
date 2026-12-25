package com.createengines.gametest;

import com.createengines.CreateEngines;
import com.createengines.content.cylinder.CylinderBlock;
import com.createengines.content.pack.designer.BenchtopDesignerBlockEntity;
import com.createengines.content.pack.designer.BenchtopDesignerMenu;
import com.createengines.content.pack.designer.DesignerAction;
import com.createengines.content.pack.designer.DesignerBuild;
import com.createengines.content.pack.designer.DesignerContents;
import com.createengines.content.pack.designer.DesignerEditor;
import com.createengines.content.pack.designer.DesignerGrid;
import com.createengines.content.pack.designer.DraftPalette;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEItems;
import com.createengines.registry.CEPackBlocks;
import com.simibubi.create.AllBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * A draft on the benchtop designer: built with parts nobody owns, so nothing of it may ever come out, and paid for in full to
 * become real. A tick is left between asks where a test makes more than the designer answers in one.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class DesignerDraftGameTests {

	private static final BlockPos DESIGNER = new BlockPos(14, 2, 2);
	private static final BlockPos CELL = new BlockPos(2, 0, 2);
	private static final int MENU = 11;

	/** A survival player with empty pockets and the designer open. */
	private static final class Bench {

		final BenchtopDesignerBlockEntity designer;
		final Player player;
		final BenchtopDesignerMenu menu;

		Bench(GameTestHelper helper) {
			helper.setBlock(DESIGNER, CEPackBlocks.BENCHTOP_DESIGNER.getDefaultState());
			designer = (BenchtopDesignerBlockEntity) helper.getBlockEntity(DESIGNER);
			player = helper.makeMockPlayer(GameType.SURVIVAL);
			player.setPos(Vec3.atCenterOf(helper.absolutePos(DESIGNER.north(2))));
			menu = BenchtopDesignerMenu.server(MENU, player.getInventory(), designer);
			player.containerMenu = menu;
		}

		boolean draft(boolean on) {
			return DesignerAction.button(MENU, DesignerAction.DRAFT, on ? 1 : 0)
				.apply(player);
		}

		void pick(Item item) {
			DesignerAction.hold(MENU, item)
				.apply(player);
		}

		boolean edit(DesignerEditor.Op op, BlockPos cell) {
			return DesignerAction.edit(MENU, op, aim(cell))
				.apply(player);
		}

		boolean press(int kind) {
			return DesignerAction.button(MENU, kind, 0)
				.apply(player);
		}

		BlockState standing(BlockPos cell) {
			return designer.build()
				.level()
				.getBlockState(DesignerGrid.at(cell));
		}

		int blocks() {
			return designer.build()
				.blocks()
				.size();
		}

		/** Everything the player, the cursor and the stash hold. */
		int owned() {
			int count = menu.getCarried()
				.getCount();
			for (int slot = 0; slot < player.getInventory()
				.getContainerSize(); slot++)
				count += player.getInventory()
					.getItem(slot)
					.getCount();
			for (int slot = 0; slot < designer.stash()
				.getSlots(); slot++)
				count += designer.stash()
					.getStackInSlot(slot)
					.getCount();
			return count;
		}

		int dropped(GameTestHelper helper) {
			return helper.getLevel()
				.getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(DESIGNER)).inflate(3))
				.size();
		}
	}

	private static DesignerEditor.Aim aim(BlockPos cell) {
		return new DesignerEditor.Aim(cell, Direction.UP, new Vec3(0.5, 0.5, 0.5), 0, 45);
	}

	@GameTest(template = "empty_large", timeoutTicks = 200)
	public static void aDraftIsBuiltWithPartsNobodyHasAndNothingComesOfIt(GameTestHelper helper) {
		Bench bench = new Bench(helper);
		helper.startSequence()
			.thenExecute(() -> {
				helper.assertTrue(bench.draft(true), "An empty designer starts a draft");
				bench.pick(CEBlocks.CYLINDER.asItem());
				helper.assertTrue(bench.edit(DesignerEditor.Op.USE, CELL), "A part nobody has is set down");
				helper.assertTrue(DesignerAction.row(MENU, aim(CELL.south(2)), CELL.south(2)
					.east(3), 0)
					.apply(bench.player), "and a row of them");
			})
			.thenIdle(1)
			.thenExecute(() -> {
				helper.assertTrue(bench.blocks() == 5, "Five stand: " + bench.blocks());
				bench.pick(CEItems.PISTON.get());
				bench.edit(DesignerEditor.Op.USE, CELL);
				helper.assertTrue(bench.standing(CELL)
					.getValue(CylinderBlock.HAS_PISTON), "A part is fitted");
				bench.edit(DesignerEditor.Op.TAKE_PART, CELL);
				helper.assertTrue(!bench.standing(CELL)
					.getValue(CylinderBlock.HAS_PISTON), "and taken out again");
			})
			.thenIdle(1)
			.thenExecute(() -> {
				helper.assertTrue(bench.edit(DesignerEditor.Op.TAKE_BLOCK, CELL), "A block is taken off");
				helper.assertTrue(bench.press(DesignerAction.UNDO), "and put back");
				helper.assertTrue(bench.blocks() == 5, "Five again: " + bench.blocks());
				helper.assertTrue(bench.press(DesignerAction.CLEAR), "The draft is cleared");
				helper.assertTrue(bench.blocks() == 0 && bench.designer.build()
					.draft(), "It is still a draft");
				helper.assertTrue(bench.owned() == 0 && bench.dropped(helper) == 0, "Nothing was handed out: " + bench.owned());
			})
			.thenSucceed();
	}

	@GameTest(template = "empty_large", timeoutTicks = 200)
	public static void aDraftCannotBePackedAndItsBrokenDesignerDropsNoneOfIt(GameTestHelper helper) {
		Bench bench = new Bench(helper);
		bench.draft(true);
		bench.pick(CEBlocks.CYLINDER.asItem());
		bench.edit(DesignerEditor.Op.USE, CELL);
		helper.assertTrue(!bench.press(DesignerAction.PACK), "A draft is not packed");
		helper.assertTrue(bench.blocks() == 1 && bench.owned() == 0, "and stands as it did");
		helper.startSequence()
			.thenIdle(1)
			.thenExecute(() -> {
				DesignerBuild read = new DesignerBuild(helper.getLevel());
				read.read(bench.designer.build()
					.save());
				helper.assertTrue(read.draft() && read.blocks()
					.size() == 1, "A saved draft is read as one");
				DesignerContents.spill(helper.getLevel(), bench.designer);
				helper.assertTrue(bench.dropped(helper) == 0, "None of it falls out: " + bench.dropped(helper));
			})
			.thenSucceed();
	}

	@GameTest(template = "empty_large", timeoutTicks = 200)
	public static void buyingADraftTakesItsPartsAndOnlyThenIsItReal(GameTestHelper helper) {
		Bench bench = new Bench(helper);
		bench.draft(true);
		bench.pick(CEBlocks.CYLINDER.asItem());
		bench.edit(DesignerEditor.Op.USE, CELL);
		helper.assertTrue(!bench.draft(false), "Without the part it is not bought");
		helper.assertTrue(bench.designer.build()
			.draft() && bench.blocks() == 1, "and stays a draft");
		helper.startSequence()
			.thenIdle(1)
			.thenExecute(() -> {
				bench.player.getInventory()
					.add(CEBlocks.CYLINDER.asStack(2));
				helper.assertTrue(bench.draft(false), "With it, it is");
				helper.assertTrue(!bench.designer.build()
					.draft() && bench.blocks() == 1 && bench.owned() == 1, "One was taken: " + bench.owned());
				helper.assertTrue(!bench.press(DesignerAction.UNDO), "No step goes back into the draft");
				helper.assertTrue(bench.edit(DesignerEditor.Op.TAKE_BLOCK, CELL), "It is a real part now");
				helper.assertTrue(bench.owned() == 2, "and comes back: " + bench.owned());
			})
			.thenSucceed();
	}

	@GameTest(template = "empty_large", timeoutTicks = 200)
	public static void aDraftBeginsOnAnEmptyDesignerAndHoldsPartsOnly(GameTestHelper helper) {
		Bench bench = new Bench(helper);
		bench.menu.setCarried(AllBlocks.ANDESITE_CASING.asStack(2));
		bench.edit(DesignerEditor.Op.USE, CELL);
		helper.assertTrue(!bench.draft(true), "Not over a build that was paid for");
		bench.edit(DesignerEditor.Op.TAKE_BLOCK, CELL);
		helper.startSequence()
			.thenIdle(1)
			.thenExecute(() -> {
				helper.assertTrue(bench.draft(true), "Once it is empty");
				bench.pick(Items.DIAMOND_BLOCK);
				bench.edit(DesignerEditor.Op.USE, CELL);
				helper.assertTrue(bench.blocks() == 0, "What is no part is not to be had");
				helper.assertTrue(DraftPalette.items()
					.contains(CEBlocks.CYLINDER.asItem()) && DraftPalette.offers(AllBlocks.SHAFT.asItem()),
					"The mod's parts and Create's shaft are");
				helper.assertTrue(!DraftPalette.offers(CEPackBlocks.PACKED_ENGINE.asItem()) && !DraftPalette.offers(Items.DIAMOND_BLOCK),
					"A packed engine and a diamond block are not");
			})
			.thenSucceed();
	}
}
