package com.createengines.gametest;

import java.util.List;

import com.createengines.CreateEngines;
import com.createengines.content.WearService;
import com.createengines.content.cylinder.CylinderBlockEntity;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEComponents;
import com.createengines.registry.CEItems;
import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.content.kinetics.crusher.AbstractCrushingRecipe;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.wrapper.RecipeWrapper;

/** Recycling in the world: what the Crushing Wheels make of a worn part, with the wear mode on and off, and what a wreck leaves. */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class RecyclingGameTests {

	private static final String BATCH = "recycling";
	private static final BlockPos AT = new BlockPos(2, 2, 2);

	@AfterBatch(batch = BATCH)
	public static void restore(ServerLevel level) {
		GameTestConfig.wearMode(false);
	}

	/** The path of the crushing recipe the wheels would take for this stack. */
	private static String crushes(GameTestHelper helper, ItemStack stack) {
		RecipeWrapper inventory = new RecipeWrapper(new ItemStackHandler(NonNullList.of(ItemStack.EMPTY, stack)));
		RecipeType<AbstractCrushingRecipe> crushing = AllRecipeTypes.CRUSHING.getType();
		return helper.getLevel()
			.getRecipeManager()
			.getRecipeFor(crushing, inventory, helper.getLevel())
			.map(holder -> holder.id()
				.getPath())
			.orElse("none");
	}

	private static void assertCrushes(GameTestHelper helper, ItemStack stack, String recipe) {
		String found = crushes(helper, stack);
		helper.assertTrue(found.equals("crushing/recycle/" + recipe), stack + " at " + WearService.wearOf(stack) + " crushes by " + found);
	}

	private static ItemStack worn(ItemStack stack, double wear) {
		return WearService.withWear(stack, wear);
	}

	@GameTest(template = "empty", batch = BATCH)
	public static void aMoreWornPartTakesALaterBandAndNoneWithTheModeOff(GameTestHelper helper) {
		GameTestConfig.wearMode(true);
		double[] wear = { 0, 0.1, 0.11, 0.35, 0.36, 0.75, 0.76, 1 };
		String[] band = { "new", "new", "light", "light", "heavy", "heavy", "spent", "spent" };
		for (int i = 0; i < wear.length; i++)
			assertCrushes(helper, worn(CEItems.PISTON.asStack(), wear[i]), "piston_" + band[i]);
		ItemStack failed = CEBlocks.ROTOR_HOUSING.asStack();
		failed.set(CEComponents.FAILED.get(), true);
		assertCrushes(helper, failed, "rotor_housing_spent");
		GameTestConfig.wearMode(false);
		assertCrushes(helper, worn(CEItems.PISTON.asStack(), 1), "piston_new");
		assertCrushes(helper, failed, "rotor_housing_new");
		helper.succeed();
	}

	@GameTest(template = "empty", batch = BATCH)
	public static void everyWearingPartAndWreckCrushes(GameTestHelper helper) {
		GameTestConfig.wearMode(true);
		List<ItemStack> parts = List.of(CEItems.PISTON.asStack(), CEItems.FORGED_PISTON.asStack(), CEItems.HIGH_COMPRESSION_PISTON.asStack(),
			CEItems.LOW_COMPRESSION_PISTON.asStack(), CEItems.CONNECTING_ROD.asStack(), CEItems.LIGHT_CONNECTING_ROD.asStack(),
			CEItems.HEAVY_CONNECTING_ROD.asStack(), CEItems.SPARK_PLUG.asStack(), CEItems.PLASMA_INJECTION_SYSTEM.asStack(),
			CEItems.STOCK_GASKET.asStack(), CEItems.CARDBOARD_GASKET.asStack(), CEItems.RUBBER_GASKET.asStack(),
			CEItems.COPPER_GASKET.asStack(), CEItems.APEX_SEALS.asStack(), CEBlocks.TURBOCHARGER.asStack(),
			CEBlocks.VARIABLE_TURBOCHARGER.asStack(), CEBlocks.ROTOR_HOUSING.asStack(), CEBlocks.BATTERY.asStack(),
			CEBlocks.LARGE_BATTERY.asStack(), CEBlocks.DRY_CELL.asStack());
		for (ItemStack part : parts)
			helper.assertTrue(crushes(helper, part).endsWith("_new"), part + " crushes by " + crushes(helper, part));
		assertCrushes(helper, CEItems.ENGINE_WRECKAGE.asStack(), "engine_wreckage");
		assertCrushes(helper, CEItems.SCRAPPED_HEAD.asStack(), "scrapped_head");
		helper.succeed();
	}

	@GameTest(template = "empty", batch = BATCH)
	public static void clearingAThrownRodGivesItsWreckageOnce(GameTestHelper helper) {
		GameTestConfig.wearMode(true);
		helper.setBlock(AT, CEBlocks.CYLINDER.getDefaultState());
		CylinderBlockEntity cylinder = helper.getBlockEntity(AT);
		cylinder.throwRod();
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, CEItems.SERVICE_KIT.asStack());
		BlockPos at = helper.absolutePos(AT);
		for (int i = 0; i < 2; i++)
			WearService.onCylinder(player.getMainHandItem(), helper.getLevel(), at, player, InteractionHand.MAIN_HAND);
		int wreckage = player.getInventory()
			.countItem(CEItems.ENGINE_WRECKAGE.get());
		helper.assertTrue(!cylinder.thrown() && wreckage == 1, "cleared, with " + wreckage + " wreckage");
		helper.succeed();
	}

	@GameTest(template = "empty", batch = BATCH)
	public static void aBrokenOrWarpedHeadIsPickedUpScrappedOnlyWhileTheModeShowsIt(GameTestHelper helper) {
		GameTestConfig.wearMode(true);
		helper.setBlock(AT, CEBlocks.CYLINDER_HEAD.getDefaultState());
		CylinderHeadBlockEntity head = helper.getBlockEntity(AT);
		head.breakHead();
		assertDrops(helper, head, new ItemStack(CEItems.SCRAPPED_HEAD.get()));
		GameTestConfig.wearMode(false);
		assertDrops(helper, head, CEBlocks.CYLINDER_HEAD.asStack());
		helper.succeed();
	}

	private static void assertDrops(GameTestHelper helper, CylinderHeadBlockEntity head, ItemStack wanted) {
		var drops = Block.getDrops(helper.getBlockState(AT), helper.getLevel(), helper.absolutePos(AT), head);
		helper.assertTrue(drops.size() == 1 && drops.get(0)
			.is(wanted.getItem()), "drops " + drops + ", not " + wanted);
	}
}
