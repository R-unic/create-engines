package com.createengines.content.pack.designer;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.function.BooleanSupplier;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Undo and redo for a designer. A step keeps the build as it was and what the edit moved between the build and the player, found by
 * counting all the player and the stash hold before and after it. Going back asks for exactly what the edit gave, wear and
 * contents included, and hands over exactly what it took, so nothing is made or lost however often it is done. An edit whose
 * count cannot be trusted, since something may have fallen to the floor, cannot be undone, nor anything before it.
 * Kept only while the designer is loaded.
 */
final class DesignerHistory {

	/** Most steps kept. */
	static final int DEPTH = 32;
	/** Most missing things named when a step cannot be taken back. */
	private static final int MAX_LINES = 5;

	/**
	 * @param build what the build goes back to
	 * @param wants what the player gives up for it
	 * @param gives and what they are handed
	 * @param free  made by a creative player, who paid nothing: only one may take it
	 */
	private record Step(CompoundTag build, List<ItemStack> wants, List<ItemStack> gives, boolean free) {
	}

	private final Deque<Step> undo = new ArrayDeque<>();
	private final Deque<Step> redo = new ArrayDeque<>();

	int undos() {
		return undo.size();
	}

	int redos() {
		return redo.size();
	}

	void forget() {
		undo.clear();
		redo.clear();
	}

	/** Makes an edit and keeps the way back. Returns what the edit returned. */
	boolean keep(Player player, BenchtopDesignerBlockEntity designer, DesignerEditor.Hand hand, BooleanSupplier edit) {
		CompoundTag before = designer.saved();
		// A draft moves nothing between the build and the player, whoever edits it
		boolean free = player.isCreative();
		boolean uncounted = free || DesignerBuild.drafted(before);
		List<ItemStack> held = uncounted ? List.of() : count(player, designer, hand);
		boolean changed = edit.getAsBoolean();
		if (designer.saved() == before || designer.saved()
			.equals(before))
			return changed;
		redo.clear();
		if (!uncounted && player.getInventory()
			.getFreeSlot() < 0) {
			// Something may have gone to the floor, where it was not counted: going back would make a second one
			forget();
			return changed;
		}
		List<ItemStack> now = uncounted ? List.of() : count(player, designer, hand);
		push(undo, new Step(before, beyond(now, held), beyond(held, now), free && !DesignerBuild.drafted(before)));
		return changed;
	}

	boolean undo(Player player, BenchtopDesignerBlockEntity designer, DesignerEditor.Hand hand) {
		return step(undo, redo, player, designer, hand);
	}

	boolean redo(Player player, BenchtopDesignerBlockEntity designer, DesignerEditor.Hand hand) {
		return step(redo, undo, player, designer, hand);
	}

	private boolean step(Deque<Step> from, Deque<Step> to, Player player, BenchtopDesignerBlockEntity designer, DesignerEditor.Hand hand) {
		Step step = from.peek();
		if (step == null)
			return false;
		if (step.free() && !player.isCreative())
			return DesignerCommands.refuse(player, "designer.undo.free");
		boolean drafted = DesignerBuild.drafted(step.build());
		boolean pays = !step.free() && !player.isCreative() && !drafted;
		if (pays) {
			List<ItemStack> missing = beyond(step.wants(), count(player, designer, hand));
			if (!missing.isEmpty()) {
				DesignerCommands.refuse(player, "designer.undo.missing");
				List<Component> lines = new ArrayList<>();
				for (ItemStack each : missing.subList(0, Math.min(MAX_LINES, missing.size())))
					lines.add(Component.literal(each.getCount() + " x ")
						.append(each.getHoverName()));
				DesignerCommands.list(player, lines);
				return false;
			}
		}
		CompoundTag now = designer.saved();
		try {
			designer.build()
				.read(step.build()
					.copy());
		} catch (IllegalArgumentException e) {
			// It was read once already, so this does not happen; if it does, the build that stands is kept
			designer.build()
				.read(now.copy());
			forget();
			return false;
		}
		from.pop();
		if (pays) {
			step.wants()
				.forEach(each -> take(player, designer, hand, each));
			step.gives()
				.forEach(each -> give(player, designer, hand, each.copy()));
		}
		push(to, new Step(now, step.gives(), step.wants(), step.free() || player.isCreative() && !drafted));
		designer.changed();
		return true;
	}

	private static void push(Deque<Step> onto, Step step) {
		onto.push(step);
		while (onto.size() > DEPTH)
			onto.removeLast();
	}

	/** Everything the player and the stash hold, one entry to each kind, wear and contents told apart. */
	private static List<ItemStack> count(Player player, BenchtopDesignerBlockEntity designer, DesignerEditor.Hand hand) {
		List<ItemStack> kinds = new ArrayList<>();
		add(kinds, hand.get());
		for (ItemStack each : DesignerCommands.purse(player, designer))
			add(kinds, each);
		return kinds;
	}

	private static void add(List<ItemStack> kinds, ItemStack stack) {
		if (stack.isEmpty())
			return;
		for (ItemStack kind : kinds)
			if (ItemStack.isSameItemSameComponents(kind, stack)) {
				kind.grow(stack.getCount());
				return;
			}
		kinds.add(stack.copy());
	}

	/** What {@code these} hold that {@code those} do not. */
	private static List<ItemStack> beyond(List<ItemStack> these, List<ItemStack> those) {
		List<ItemStack> more = new ArrayList<>();
		for (ItemStack kind : these) {
			int left = kind.getCount();
			for (ItemStack other : those)
				if (ItemStack.isSameItemSameComponents(kind, other))
					left -= other.getCount();
			if (left > 0)
				more.add(kind.copyWithCount(left));
		}
		return more;
	}

	/** Takes {@code wanted} from the cursor, the stash and the pockets, which are known to hold it. */
	private static void take(Player player, BenchtopDesignerBlockEntity designer, DesignerEditor.Hand hand, ItemStack wanted) {
		int left = wanted.getCount();
		ItemStack held = hand.get();
		if (ItemStack.isSameItemSameComponents(held, wanted)) {
			ItemStack kept = held.copy();
			int taken = Math.min(left, kept.getCount());
			kept.shrink(taken);
			hand.set(kept);
			left -= taken;
		}
		for (int slot = 0; slot < designer.stash()
			.getSlots() && left > 0; slot++)
			if (ItemStack.isSameItemSameComponents(designer.stash()
				.getStackInSlot(slot), wanted))
				left -= designer.stash()
					.extractItem(slot, left, false)
					.getCount();
		for (int slot = 0; slot < player.getInventory()
			.getContainerSize() && left > 0; slot++)
			if (ItemStack.isSameItemSameComponents(player.getInventory()
				.getItem(slot), wanted))
				left -= player.getInventory()
					.removeItem(slot, left)
					.getCount();
	}

	/** Hands {@code stack} over: back into the hand it came from if it still fits there, else where the designer puts what comes off it. */
	private static void give(Player player, BenchtopDesignerBlockEntity designer, DesignerEditor.Hand hand, ItemStack stack) {
		ItemStack held = hand.get();
		int room = held.isEmpty() ? stack.getMaxStackSize()
			: ItemStack.isSameItemSameComponents(held, stack) ? held.getMaxStackSize() - held.getCount() : 0;
		if (room > 0) {
			int into = Math.min(room, stack.getCount());
			hand.set(stack.copyWithCount(held.getCount() + into));
			stack.shrink(into);
		}
		while (!stack.isEmpty())
			DesignerAction.give(player, designer, stack.split(stack.getMaxStackSize()));
	}
}
