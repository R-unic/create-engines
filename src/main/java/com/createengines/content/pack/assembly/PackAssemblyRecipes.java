package com.createengines.content.pack.assembly;

import java.util.Optional;

import com.createengines.CreateEngines;
import com.createengines.content.WearService;
import com.simibubi.create.content.kinetics.deployer.DeployerApplicationRecipe;
import com.simibubi.create.content.kinetics.deployer.DeployerRecipeSearchEvent;
import com.simibubi.create.content.kinetics.deployer.ItemApplicationRecipe;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.items.wrapper.RecipeWrapper;

/**
 * Building a pack on a belt or a depot (benchtop designer, docs/ROADMAP-3.0.md, stage 3): a Deployer holding an Engine Plan to a
 * casing of its size starts an engine in assembly and keeps the plan, and then each Deployer holding the part it asks for fits it.
 * <p>
 * What a step asks for is written on the item in front of the Deployer, so no recipe file can say it: each step is offered as a
 * recipe made on the spot, as {@code WearRepairRecipes} does. Parts must be new, as at the designer: a worn or wrecked one would
 * otherwise be renewed. Nothing is registered, so none of it is in JEI or EMI.
 */
public final class PackAssemblyRecipes {

	private static final int PRIORITY = 100;

	private PackAssemblyRecipes() {
	}

	public static void onDeployer(DeployerRecipeSearchEvent event) {
		RecipeWrapper inventory = event.getInventory();
		ItemStack processed = inventory.getItem(0);
		ItemStack tool = inventory.getItem(1);
		ItemStack made = step(processed, tool);
		if (made.isEmpty())
			return;
		event.addRecipe(() -> Optional.of(recipe(processed, tool, made)), PRIORITY);
	}

	/** What a Deployer holding {@code tool} makes of one {@code processed}, or an empty stack if this is no step of an assembly. */
	public static ItemStack step(ItemStack processed, ItemStack tool) {
		if (processed.isEmpty() || tool.isEmpty())
			return ItemStack.EMPTY;
		if (processed.getItem() instanceof PackCasingItem casing) {
			CompoundTag plan = tool.getItem() instanceof EnginePlanItem ? PackPlan.read(tool) : null;
			return plan != null && PackPlan.size(plan) == casing.size() ? PackPlan.assembly(plan) : ItemStack.EMPTY;
		}
		if (!(processed.getItem() instanceof EngineAssemblyItem))
			return ItemStack.EMPTY;
		CompoundTag plan = PackPlan.read(processed);
		Item next = plan == null ? null : PackPlan.next(plan);
		return next != null && tool.getItem() == next && WearService.isNew(tool) ? PackPlan.fit(plan) : ItemStack.EMPTY;
	}

	/** The step as a Deployer's recipe: the plan is kept, a part is used up. */
	public static RecipeHolder<DeployerApplicationRecipe> recipe(ItemStack processed, ItemStack tool, ItemStack made) {
		var id = CreateEngines.asResource("pack_assembly");
		var builder = new ItemApplicationRecipe.Builder<DeployerApplicationRecipe>(DeployerApplicationRecipe::new, id);
		if (tool.getItem() instanceof EnginePlanItem)
			builder.toolNotConsumed();
		DeployerApplicationRecipe recipe = builder
			.require(Ingredient.of(processed.getItem()))
			.require(Ingredient.of(tool.getItem()))
			.output(made)
			.build();
		return new RecipeHolder<>(id, recipe);
	}
}
