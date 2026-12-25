package com.createengines.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import com.createengines.CreateEngines;
import com.createengines.compat.bits.BitsChains;
import com.createengines.content.pack.designer.BenchtopDesignerBlockEntity;
import com.createengines.content.pack.designer.DesignerBuild;
import com.createengines.content.pack.designer.DesignerEditor;
import com.createengines.content.pack.designer.DesignerGrid;
import com.createengines.registry.CEPackBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.belt.BeltBlock;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * What takes more than one click on the Benchtop Designer (docs/ROADMAP-3.0.md): a belt between two shafts, and a chain of Create:
 * Bits 'n' Bobs round its cogwheels. Each costs what it does in the world and comes back whole, and the designer is heard at work.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class DesignerLinkGameTests {

	private static final BlockPos DESIGNER = new BlockPos(14, 2, 2);
	private static final BlockPos NEAR = new BlockPos(2, 2, 2);
	private static final BlockPos FAR = new BlockPos(2, 2, 5);
	/** Ten blocks off, so that a loop costs more than one chain: the mod asks one for every five blocks of it. */
	private static final BlockPos FAR_COG = new BlockPos(2, 2, 12);
	private static final String HEARD = "designer-heard";
	private static Consumer<PlayLevelSoundEvent.AtPosition> listener;

	@AfterBatch(batch = HEARD)
	public static void stopListening(ServerLevel level) {
		if (listener != null)
			NeoForge.EVENT_BUS.unregister(listener);
		listener = null;
	}

	/** A designer with a player at it whose hand and pockets are counted together. */
	private static final class Bench implements DesignerEditor.Hand {
		final GameTestHelper helper;
		final Player player;
		final BenchtopDesignerBlockEntity designer;
		ItemStack hand = ItemStack.EMPTY;

		Bench(GameTestHelper helper, GameType mode) {
			this.helper = helper;
			helper.setBlock(DESIGNER, CEPackBlocks.BENCHTOP_DESIGNER.getDefaultState());
			designer = (BenchtopDesignerBlockEntity) helper.getBlockEntity(DESIGNER);
			player = helper.makeMockPlayer(mode);
			player.setPos(Vec3.atCenterOf(helper.absolutePos(DESIGNER.north(2))));
		}

		@Override
		public ItemStack get() {
			return hand;
		}

		@Override
		public void set(ItemStack stack) {
			hand = stack;
		}

		@Override
		public List<ItemStack> pockets() {
			List<ItemStack> held = new ArrayList<>();
			for (int slot = 0; slot < player.getInventory()
				.getContainerSize(); slot++)
				held.add(player.getInventory()
					.getItem(slot));
			return held;
		}

		boolean edit(DesignerEditor.Op op, BlockPos cell) {
			boolean changed = DesignerEditor.apply(player, helper.getLevel(), designer.getBlockPos(), build(), op,
				new DesignerEditor.Aim(cell, Direction.EAST, new Vec3(1, 0.5, 0.5), 0, 45), this, drop -> player.getInventory()
					.add(drop));
			if (changed)
				designer.changed();
			return changed;
		}

		DesignerBuild build() {
			return designer.build();
		}

		void put(BlockPos cell, BlockState state) {
			build().level()
				.setBlock(DesignerGrid.at(cell), state, 3);
			designer.changed();
		}

		BlockState at(BlockPos cell) {
			return build().level()
				.getBlockState(DesignerGrid.at(cell));
		}

		int count(Item item) {
			int total = hand.is(item) ? hand.getCount() : 0;
			for (ItemStack stack : pockets())
				if (stack.is(item))
					total += stack.getCount();
			return total;
		}

		/** The segments of belt on the designer that know the belt they are part of. */
		int belts() {
			int found = 0;
			for (BlockPos at : build().blocks())
				if (build().level()
					.getBlockEntity(at) instanceof BeltBlockEntity belt && belt.getController() != null && belt.beltLength == 4)
					found++;
			return found;
		}
	}

	private static BlockState shaft() {
		return AllBlocks.SHAFT.getDefaultState()
			.setValue(BlockStateProperties.AXIS, Direction.Axis.X);
	}

	@GameTest(template = "empty_large", batch = "designer-link")
	public static void aBeltRunsBetweenTwoShaftsAndComesOffWhole(GameTestHelper helper) {
		Bench bench = new Bench(helper, GameType.SURVIVAL);
		bench.put(NEAR, shaft());
		bench.put(FAR, shaft());
		bench.hand = AllItems.BELT_CONNECTOR.asStack(2);
		helper.assertTrue(bench.edit(DesignerEditor.Op.USE, NEAR), "The first shaft is marked");
		helper.assertTrue(bench.designer.getUpdateTag(helper.getLevel()
			.registryAccess())
			.getLongArray("Linked").length == 1, "and the screen is told of it");
		helper.assertTrue(bench.edit(DesignerEditor.Op.USE, FAR), "The second takes the belt");
		helper.assertTrue(bench.belts() == 4, "Four segments of one belt: " + bench.belts());
		helper.assertTrue(bench.hand.getCount() == 1 && AllItems.BELT_CONNECTOR.isIn(bench.hand), "It cost one connector: " + bench.hand);

		// Kept as it is through a save, as a belt and not four loose segments
		CompoundTag saved = bench.build()
			.save();
		bench.build()
			.read(saved);
		helper.assertTrue(bench.belts() == 4, "The belt is one after a save: " + bench.belts());

		helper.assertTrue(bench.edit(DesignerEditor.Op.TAKE_BLOCK, NEAR.south()), "Its middle comes off");
		helper.assertTrue(bench.count(AllItems.BELT_CONNECTOR.get()) == 2, "and gives the connector back: " + bench.count(AllItems.BELT_CONNECTOR
			.get()));
		helper.assertTrue(bench.at(NEAR)
			.equals(shaft()) && bench.at(FAR)
				.equals(shaft()), "Both shafts stand where they did: " + bench.at(NEAR) + ", " + bench.at(FAR));
		helper.assertTrue(bench.build()
			.blocks()
			.size() == 2, "and nothing of the belt is left: " + bench.build()
				.blocks()
				.size());
		helper.succeed();
	}

	@GameTest(template = "empty_large", batch = "designer-link")
	public static void aBeltTakenOffByItsEndGivesThatShaftToo(GameTestHelper helper) {
		Bench bench = new Bench(helper, GameType.SURVIVAL);
		bench.put(NEAR, shaft());
		bench.put(FAR, shaft());
		bench.hand = AllItems.BELT_CONNECTOR.asStack();
		bench.edit(DesignerEditor.Op.USE, NEAR);
		bench.edit(DesignerEditor.Op.USE, FAR);
		bench.edit(DesignerEditor.Op.TAKE_BLOCK, FAR);
		helper.assertTrue(bench.count(AllItems.BELT_CONNECTOR.get()) == 1 && bench.count(AllBlocks.SHAFT.asItem()) == 1,
			"A connector and the shaft under it come back: " + bench.pockets());
		helper.assertTrue(bench.build()
			.blocks()
			.equals(List.of(DesignerGrid.at(NEAR))), "The other shaft stays: " + bench.build()
				.blocks());
		helper.succeed();
	}

	@GameTest(template = "empty_large", batch = "designer-link")
	public static void aBeltConnectorSetsNothingDownByItself(GameTestHelper helper) {
		Bench bench = new Bench(helper, GameType.SURVIVAL);
		bench.put(NEAR, shaft());
		bench.put(FAR.above(), shaft());
		bench.hand = AllItems.BELT_CONNECTOR.asStack(3);
		helper.assertTrue(!bench.edit(DesignerEditor.Op.USE, new BlockPos(8, 0, 8)), "No lone segment on the floor");
		bench.edit(DesignerEditor.Op.USE, NEAR);
		helper.assertTrue(!bench.edit(DesignerEditor.Op.USE, FAR.above()), "No belt where Create would run none");
		bench.edit(DesignerEditor.Op.USE, NEAR);
		helper.assertTrue(bench.designer.getUpdateTag(helper.getLevel()
			.registryAccess())
			.getLongArray("Linked").length == 0, "The first shaft clicked again is let go");
		for (BlockPos at : bench.build()
			.blocks())
			helper.assertTrue(!(bench.build()
				.level()
				.getBlockState(at)
				.getBlock() instanceof BeltBlock), "No belt anywhere");
		helper.assertTrue(bench.hand.getCount() == 3, "and nothing is paid");
		helper.succeed();
	}

	@GameTest(template = "empty_large", batch = HEARD)
	public static void theDesignerIsHeardWhereItStands(GameTestHelper helper) {
		Bench bench = new Bench(helper, GameType.SURVIVAL);
		List<Vec3> heard = new ArrayList<>();
		listener = event -> {
			if (event.getPosition()
				.distanceTo(Vec3.atCenterOf(bench.designer.getBlockPos())) < 2)
				heard.add(event.getPosition());
		};
		NeoForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, PlayLevelSoundEvent.AtPosition.class, listener);
		bench.hand = AllBlocks.SHAFT.asStack();
		bench.edit(DesignerEditor.Op.USE, new BlockPos(3, 0, 3));
		int placed = heard.size();
		helper.assertTrue(placed > 0, "A block set down is heard at the designer");
		bench.edit(DesignerEditor.Op.TAKE_BLOCK, bench.build()
			.corner());
		helper.assertTrue(heard.size() > placed, "and so is one taken off");
		int taken = heard.size();
		bench.put(NEAR, shaft());
		bench.build()
			.read(bench.build()
				.save());
		helper.assertTrue(heard.size() == taken, "A build read back makes no noise: " + (heard.size() - taken));
		helper.succeed();
	}

	@GameTest(template = "empty_large", batch = "designer-link")
	public static void compatCheckTheDesignerRunsBitsNBobsChains(GameTestHelper helper) {
		if (CompatChecks.absent(helper, BitsChains.MOD_ID))
			return;
		Bench bench = new Bench(helper, GameType.SURVIVAL);
		BlockState cog = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(BitsChains.MOD_ID + ":small_flanged_cogwheel"))
			.defaultBlockState()
			.setValue(BlockStateProperties.AXIS, Direction.Axis.X);
		bench.put(NEAR, cog);
		bench.put(FAR_COG, cog);
		// One in the hand and the rest in the pockets: a loop takes more than one
		bench.hand = new ItemStack(Items.CHAIN);
		bench.edit(DesignerEditor.Op.USE, NEAR);
		bench.edit(DesignerEditor.Op.USE, FAR_COG);
		String found = null;
		if (bench.edit(DesignerEditor.Op.USE, NEAR))
			found = "a loop went on that was not paid for";
		bench.player.getInventory()
			.add(new ItemStack(Items.CHAIN, 63));
		if (found == null && !bench.edit(DesignerEditor.Op.USE, NEAR))
			found = "a chain does not close round two cogwheels";
		int left = bench.count(Items.CHAIN);
		if (found == null && (left != 60 || !chained(bench, NEAR) || !chained(bench, FAR_COG)))
			found = "a chain of 20 blocks should be on for 4: " + left + " of 64 left";
		bench.build()
			.read(bench.build()
				.save());
		if (found == null && !chained(bench, FAR_COG))
			found = "the chain is lost in a save";
		bench.hand = ItemStack.EMPTY;
		bench.edit(DesignerEditor.Op.TURN, FAR_COG);
		if (found == null && (chained(bench, NEAR) || chained(bench, FAR_COG)))
			found = "a turned cogwheel keeps its chain";
		if (found == null && bench.count(Items.CHAIN) != 64)
			found = "turning one took the chain off and gave back " + (bench.count(Items.CHAIN) - left) + " of " + (64 - left);

		bench.hand = new ItemStack(Items.CHAIN);
		bench.edit(DesignerEditor.Op.USE, NEAR);
		bench.edit(DesignerEditor.Op.USE, FAR_COG);
		bench.edit(DesignerEditor.Op.USE, NEAR);
		bench.edit(DesignerEditor.Op.TAKE_BLOCK, FAR_COG);
		if (found == null && (chained(bench, NEAR) || bench.count(Items.CHAIN) != 65))
			found = "a cogwheel taken out from under its chain left " + bench.count(Items.CHAIN) + " of 65 chains";
		CompatChecks.settle(helper, "bits_n_bobs.designer-chain", found);
	}

	private static boolean chained(Bench bench, BlockPos cell) {
		return BitsChains.hasChain(bench.build()
			.level(), DesignerGrid.at(cell));
	}
}
