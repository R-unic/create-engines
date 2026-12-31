package com.createengines.content.pack.assembly;

import java.util.ArrayList;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.createengines.content.blueprint.PartPayment;
import com.createengines.content.pack.PackSize;
import com.createengines.registry.CEComponents;
import com.createengines.registry.CEPackBlocks;
import com.createengines.registry.CEPackItems;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * What an Engine Plan and a half-built engine carry: the data of the Packed Engine they will make (the design as new, its size and
 * casing), the parts it costs in the order a Deployer line fits them, and for an assembly how many of them are in. The designer
 * writes it and nothing else does, so a plan is as good as the engine it was printed from.
 */
public final class PackPlan {

	private static final String DESIGN = "Design";
	private static final String SIZE = "PackSize";
	private static final String PARTS = "Parts";
	private static final String ID = "id";
	private static final String COUNT = "n";
	private static final String FITTED = "Fitted";

	/** Most kinds of part, and most parts in all, a tag is read with: no design has more. */
	private static final int MAX_KINDS = 256;
	private static final int MAX_COUNT = 32 * 32 * 32;

	/** One kind of part a plan costs, and how many of it. */
	public record Need(Item item, int count) {
	}

	private PackPlan() {
	}

	/** A plan's data: {@code packed} is what the finished pack's item will carry, {@code bill} what it costs. */
	public static CompoundTag write(CompoundTag packed, PartPayment bill) {
		CompoundTag tag = packed.copy();
		ListTag parts = new ListTag();
		for (ItemStack stack : bill.itemised()) {
			CompoundTag one = new CompoundTag();
			one.putString(ID, BuiltInRegistries.ITEM.getKey(stack.getItem())
				.toString());
			one.putInt(COUNT, stack.getCount());
			parts.add(one);
		}
		tag.put(PARTS, parts);
		return tag;
	}

	/** What a plan or an assembly carries, or null for any other stack and for one with no design or parts that read. */
	public static @Nullable CompoundTag read(ItemStack stack) {
		CompoundTag tag = stack.get(CEComponents.ENGINE_PLAN.get());
		return tag != null && tag.contains(DESIGN, Tag.TAG_COMPOUND) && !parts(tag).isEmpty() ? tag : null;
	}

	/** The size the pack is built at. */
	public static PackSize size(CompoundTag tag) {
		int saved = tag.getInt(SIZE);
		return saved >= 0 && saved < PackSize.values().length ? PackSize.values()[saved] : PackSize.THIRD;
	}

	/** Every kind of part, in the order they are fitted; empty if any of them is not an item of this game. */
	public static List<Need> parts(CompoundTag tag) {
		ListTag list = tag.getList(PARTS, Tag.TAG_COMPOUND);
		if (list.size() > MAX_KINDS)
			return List.of();
		List<Need> needs = new ArrayList<>(list.size());
		long total = 0;
		for (int i = 0; i < list.size(); i++) {
			CompoundTag one = list.getCompound(i);
			ResourceLocation id = ResourceLocation.tryParse(one.getString(ID));
			Item item = id == null ? Items.AIR : BuiltInRegistries.ITEM.get(id);
			int count = one.getInt(COUNT);
			total += count;
			if (item == Items.AIR || count < 1 || total > MAX_COUNT)
				return List.of();
			needs.add(new Need(item, count));
		}
		return needs;
	}

	/** How many parts there are in all. */
	public static int total(CompoundTag tag) {
		int total = 0;
		for (Need need : parts(tag))
			total += need.count();
		return total;
	}

	/** How many parts an assembly has in it: none for a plan. */
	public static int fitted(CompoundTag tag) {
		return Math.max(0, Math.min(tag.getInt(FITTED), total(tag)));
	}

	/** The part a Deployer must hold next, or null with every part in. */
	public static @Nullable Item next(CompoundTag tag) {
		int left = fitted(tag);
		for (Need need : parts(tag)) {
			if (left < need.count())
				return need.item();
			left -= need.count();
		}
		return null;
	}

	/** The parts already in an assembly. */
	public static List<Need> fittedParts(CompoundTag tag) {
		List<Need> in = new ArrayList<>();
		int left = fitted(tag);
		for (Need need : parts(tag)) {
			if (left <= 0)
				break;
			in.add(new Need(need.item(), Math.min(left, need.count())));
			left -= need.count();
		}
		return in;
	}

	/** The parts as a bill to pay. */
	public static PartPayment bill(CompoundTag tag) {
		PartPayment bill = new PartPayment();
		for (Need need : parts(tag))
			bill.add(new ItemStack(need.item(), need.count()));
		return bill;
	}

	/** An Engine Plan holding {@code tag}. */
	public static ItemStack plan(CompoundTag tag) {
		ItemStack stack = new ItemStack(CEPackItems.ENGINE_PLAN.get());
		CompoundTag kept = tag.copy();
		kept.remove(FITTED);
		stack.set(CEComponents.ENGINE_PLAN.get(), kept);
		return stack;
	}

	/** A casing with none of the plan's parts in it yet. */
	public static ItemStack assembly(CompoundTag tag) {
		return assembly(tag, 0);
	}

	/** An assembly with one more part in it, or the finished Packed Engine if that was the last. */
	public static ItemStack fit(CompoundTag tag) {
		int fitted = fitted(tag) + 1;
		return fitted >= total(tag) ? finished(tag) : assembly(tag, fitted);
	}

	/** The Packed Engine a plan makes: the data without the bill. */
	public static ItemStack finished(CompoundTag tag) {
		CompoundTag packed = tag.copy();
		packed.remove(PARTS);
		packed.remove(FITTED);
		ItemStack stack = new ItemStack(CEPackBlocks.PACKED_ENGINE.asItem());
		stack.set(CEComponents.PACKED_DESIGN.get(), packed);
		return stack;
	}

	private static ItemStack assembly(CompoundTag tag, int fitted) {
		ItemStack stack = new ItemStack(CEPackItems.ENGINE_ASSEMBLY.get());
		CompoundTag kept = tag.copy();
		kept.putInt(FITTED, fitted);
		stack.set(CEComponents.ENGINE_PLAN.get(), kept);
		return stack;
	}
}
