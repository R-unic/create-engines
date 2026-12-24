package com.createengines.content.pack.assembly;

import java.util.List;

import com.createengines.content.pack.BenchtopDesigner;
import com.createengines.registry.CELang;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * An Engine Plan (benchtop designer, docs/ROADMAP-3.0.md, stage 3): a design as the designer printed it. A Deployer holding it to a
 * pack casing starts an engine in assembly and keeps the plan; using it on the designer builds the pack from the parts in the
 * player's pockets; Load on the designer lays the design out again. Its tooltip says the size and what it costs.
 */
public class EnginePlanItem extends Item {

	/** Most kinds of part named in the tooltip. */
	private static final int LINES = 8;

	public EnginePlanItem(Properties properties) {
		super(properties);
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
		CompoundTag plan = PackPlan.read(stack);
		if (plan == null) {
			tooltip.add(line("plan.blank", ChatFormatting.GRAY));
			return;
		}
		tooltip.add(line("plan.holds", ChatFormatting.GOLD, BenchtopDesigner.sizeName(PackPlan.size(plan)), PackPlan.total(plan)));
		List<PackPlan.Need> parts = PackPlan.parts(plan);
		for (int i = 0; i < Math.min(LINES, parts.size()); i++)
			tooltip.add(Component.literal("  " + parts.get(i)
				.count() + " x ")
				.append(parts.get(i)
					.item()
					.getDescription())
				.withStyle(ChatFormatting.GRAY));
		if (parts.size() > LINES)
			tooltip.add(line("plan.more", ChatFormatting.DARK_GRAY, parts.size() - LINES));
	}

	static Component line(String key, ChatFormatting colour, Object... args) {
		return CELang.translate(key, args)
			.component()
			.copy()
			.withStyle(colour);
	}
}
