package com.createengines.client;

import com.createengines.content.pack.assembly.PackPlan;
import com.createengines.registry.CEPackItems;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.IItemDecorator;
import net.neoforged.neoforge.client.event.RegisterItemDecorationsEvent;

/** The part an engine in assembly takes next, small in the corner of its slot, so a line can be fed without reading tooltips. */
public final class AssemblyBadge implements IItemDecorator {

	private static final float SIZE = 0.5f;

	private AssemblyBadge() {
	}

	public static void register(RegisterItemDecorationsEvent event) {
		event.register(CEPackItems.ENGINE_ASSEMBLY.get(), new AssemblyBadge());
	}

	@Override
	public boolean render(GuiGraphics graphics, Font font, ItemStack stack, int x, int y) {
		CompoundTag plan = PackPlan.read(stack);
		Item next = plan == null ? null : PackPlan.next(plan);
		if (next == null)
			return false;
		PoseStack ms = graphics.pose();
		ms.pushPose();
		// Over the item it is a badge of
		ms.translate(x, y, 100);
		ms.scale(SIZE, SIZE, 1);
		graphics.renderItem(new ItemStack(next), 0, 0);
		ms.popPose();
		return false;
	}
}
