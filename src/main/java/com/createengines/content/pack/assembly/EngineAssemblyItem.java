package com.createengines.content.pack.assembly;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * An engine a Deployer line is putting together (benchtop designer, docs/ROADMAP-3.0.md, stage 3): a casing with some of a plan's
 * parts in it. Each Deployer holding the part it asks for next fits one, and the last one leaves a Packed Engine. Used on the
 * designer it comes apart again, casing and parts.
 */
public class EngineAssemblyItem extends Item {

	/** Brass, as the casing it is. */
	private static final int BAR = 0xD9A441;

	public EngineAssemblyItem(Properties properties) {
		super(properties);
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
		CompoundTag plan = PackPlan.read(stack);
		Item next = plan == null ? null : PackPlan.next(plan);
		if (next == null) {
			tooltip.add(EnginePlanItem.line("plan.blank", ChatFormatting.GRAY));
			return;
		}
		tooltip.add(EnginePlanItem.line("assembly.next", ChatFormatting.GOLD, next.getDescription()));
		tooltip.add(EnginePlanItem.line("assembly.fitted", ChatFormatting.GRAY, PackPlan.fitted(plan), PackPlan.total(plan)));
	}

	@Override
	public boolean isBarVisible(ItemStack stack) {
		return PackPlan.read(stack) != null;
	}

	@Override
	public int getBarWidth(ItemStack stack) {
		CompoundTag plan = PackPlan.read(stack);
		return plan == null ? 0 : Math.round(13f * PackPlan.fitted(plan) / Math.max(1, PackPlan.total(plan)));
	}

	@Override
	public int getBarColor(ItemStack stack) {
		return BAR;
	}
}
