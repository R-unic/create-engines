package com.createengines.content.blueprint;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.createengines.content.WearService;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What a set of blocks costs in parts and whether a player carries them: the bill the blueprint builder and the benchtop designer
 * both pay. Parts are counted per kind, checked against the player's inventory (a worn or wrecked part does not pay, since that
 * would be a free repair) and taken only once everything is there. Creative players pay nothing: the caller skips the check.
 */
public final class PartPayment {

	private static final class Need {
		final ItemStack sample;
		int count;

		Need(ItemStack sample) {
			this.sample = sample;
		}
	}

	private final Map<String, Need> needs = new LinkedHashMap<>();

	/**
	 * Adds one block to the bill: its housing and every part fitted in it.
	 *
	 * @return false if the block has no item to pay for it, so it cannot be laid out by hand
	 */
	public boolean add(BlockState state, Map<String, Integer> dials) {
		List<ItemStack> cost = EngineFittings.cost(state, dials);
		if (cost == null)
			return false;
		cost.forEach(this::add);
		return true;
	}

	/** Adds a stack's worth of one item to the bill: a pack's casing, the paper of a plan. */
	public void add(ItemStack stack) {
		needs.computeIfAbsent(key(stack), k -> new Need(stack.copyWithCount(1)))
			.count += stack.getCount();
	}

	/** The bill as one stack for each kind of part, in the order first added; a count may be above what a slot holds. */
	public List<ItemStack> itemised() {
		List<ItemStack> stacks = new ArrayList<>(needs.size());
		for (Need need : needs.values())
			stacks.add(need.sample.copyWithCount(need.count));
		return stacks;
	}

	/** What the player is short of, ready to show ("3 x Cylinder"), at most {@code max} lines. Empty if they carry it all. */
	public List<Component> missing(Player player, int max) {
		return missing(pockets(player), max);
	}

	/** {@link #missing} of the stacks in {@code held}, wherever they are kept. */
	public List<Component> missing(List<ItemStack> held, int max) {
		List<Component> lines = new ArrayList<>();
		for (Need need : needs.values()) {
			int carried = carried(held, need.sample);
			if (carried < need.count && lines.size() < max)
				lines.add(Component.literal((need.count - carried) + " x ")
					.append(need.sample.getHoverName()));
		}
		return lines;
	}

	/** Takes every part from the player: call only when {@link #missing} is empty. */
	public void take(Player player) {
		take(pockets(player));
	}

	/** Takes every part from the stacks in {@code held}, the first of them first; the stacks themselves shrink. */
	public void take(List<ItemStack> held) {
		for (Need need : needs.values())
			take(held, need.sample, need.count);
	}

	private static List<ItemStack> pockets(Player player) {
		List<ItemStack> held = new ArrayList<>();
		for (int slot = 0; slot < player.getInventory()
			.getContainerSize(); slot++)
			held.add(player.getInventory()
				.getItem(slot));
		return held;
	}

	private static String key(ItemStack stack) {
		return stack.getItem()
			.toString();
	}

	/** The blueprint builds new parts, so a worn or wrecked one does not pay for one: that would be a free repair. */
	private static boolean pays(ItemStack held, ItemStack sample) {
		return ItemStack.isSameItem(held, sample) && WearService.isNew(held);
	}

	private static int carried(List<ItemStack> held, ItemStack sample) {
		int total = 0;
		for (ItemStack stack : held)
			if (pays(stack, sample))
				total += stack.getCount();
		return total;
	}

	private static void take(List<ItemStack> held, ItemStack sample, int count) {
		int left = count;
		for (ItemStack stack : held) {
			if (left <= 0)
				return;
			if (!pays(stack, sample))
				continue;
			int used = Math.min(left, stack.getCount());
			stack.shrink(used);
			left -= used;
		}
	}
}
