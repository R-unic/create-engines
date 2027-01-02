package com.createengines.content.pack.designer;

import java.util.List;
import java.util.Map;

import org.jetbrains.annotations.Nullable;

import com.createengines.content.blueprint.BlueprintBuilder;
import com.createengines.content.blueprint.BlueprintRecorder;
import com.createengines.content.blueprint.PartPayment;
import com.createengines.content.pack.OneChunkLevel;
import com.createengines.content.pack.PackCasing;
import com.createengines.content.pack.PackRules;
import com.createengines.content.pack.PackSize;
import com.createengines.content.pack.PackUnpacker;
import com.createengines.content.pack.PackedDesign;
import com.createengines.content.pack.PackedEngine;
import com.createengines.content.pack.PackedEngineBlockEntity;
import com.createengines.content.pack.assembly.PackPlan;
import com.createengines.engine.blueprint.Blueprint;
import com.createengines.registry.CELang;
import com.createengines.registry.CEPackItems;

import net.createmod.catnip.levelWrappers.SchematicLevel;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * The plan's side of the designer (docs/ROADMAP-3.0.md, stage 3): printing what stands on it as an Engine Plan, building a plan's
 * pack by hand, and taking a half-built engine apart. A plan holds the design as new: the parts, how each is turned and set, and
 * nothing that was poured in, worn or painted, so what it makes is what its parts make.
 */
public final class DesignerAssembly {

	private DesignerAssembly() {
	}

	/** Prints what stands on the designer as a plan at its size, for one paper. The design stays where it is. */
	public static boolean print(Player player, BenchtopDesignerBlockEntity designer) {
		DesignerBuild build = designer.build();
		List<BlockPos> blocks = build.blocks();
		if (blocks.isEmpty())
			return DesignerCommands.refuse(player, "designer.empty");
		PackRules.Result verdict = PackRules.check(build.level(), blocks);
		if (!verdict.accepted())
			return DesignerCommands.refuseDesign(player, verdict);

		SchematicLevel fresh = new OneChunkLevel(PackedEngine.CORNER, designer.getLevel());
		PartPayment bill = asNew(player, designer, fresh);
		if (bill == null)
			return false;

		PackSize size = designer.packSize();
		PackedDesign design;
		PackCasing casing;
		try {
			design = PackedDesign.capture(fresh, blocks);
			casing = PackedEngine.casing(designer.getLevel(), design, size);
		} catch (IllegalArgumentException e) {
			return DesignerCommands.refuse(player, "designer.too_big");
		}
		if (casing.volume() > PackSize.MAX_CELLS)
			return DesignerCommands.refuse(player, "designer.too_big");

		PartPayment paper = new PartPayment();
		paper.add(new ItemStack(Items.PAPER));
		if (!DesignerCommands.pays(player, designer, paper))
			return false;
		DesignerCommands.give(player, PackPlan.plan(PackPlan.write(PackedEngineBlockEntity.packedTag(design, size, casing), bill)));
		return say(player, "designer.printed");
	}

	/**
	 * Pays for a draft's parts and stands them on the designer as new: as printed on a plan, without what was poured in. The
	 * build is then an ordinary one.
	 */
	static boolean buy(Player player, BenchtopDesignerBlockEntity designer) {
		DesignerBuild build = designer.build();
		BlockPos corner = build.corner();
		if (corner == null)
			return false;
		SchematicLevel fresh = new OneChunkLevel(PackedEngine.CORNER, designer.getLevel());
		PartPayment bill = asNew(player, designer, fresh);
		if (bill == null)
			return false;
		PackedDesign bought = PackedDesign.kept(fresh, build.blocks());
		if (!DesignerCommands.pays(player, designer, bill))
			return false;
		build.load(bought, corner);
		build.draft(false);
		return say(player, "designer.draft.bought");
	}

	/**
	 * Lays what stands on the designer out in {@code fresh} as its parts make it, turned and set the same, and adds up what they
	 * are. Null, with the player told why, when a part of it cannot be bought that way.
	 */
	private static @Nullable PartPayment asNew(Player player, BenchtopDesignerBlockEntity designer, SchematicLevel fresh) {
		DesignerBuild build = designer.build();
		List<BlockPos> blocks = build.blocks();
		for (BlockPos at : blocks) {
			BlockState state = build.level()
				.getBlockState(at);
			if (state.hasProperty(BlockStateProperties.WATERLOGGED))
				state = state.setValue(BlockStateProperties.WATERLOGGED, false);
			fresh.setBlock(at, state, 3);
		}
		PartPayment bill = new PartPayment();
		for (BlockPos at : blocks) {
			BlockState state = build.level()
				.getBlockState(at);
			String id = BuiltInRegistries.BLOCK.getKey(state.getBlock())
				.toString();
			Map<String, Integer> dials = BlueprintRecorder.dials(build.level(), at, id);
			BlueprintBuilder.setDials(fresh, at, new Blueprint.Part(0, 0, 0, id, Map.of(), dials));
			// A part left off the bill would be one handed over for nothing
			if (!bill.add(state, dials) || DesignerLinks.chained(build.level(), at)) {
				DesignerCommands.refuse(player, "blueprint.build.unbuildable", state.getBlock()
					.getName());
				return null;
			}
		}
		return bill;
	}

	/** Builds a plan's pack by hand: its parts and a casing from the designer's stash and the player. The plan is kept. */
	public static boolean build(Player player, BenchtopDesignerBlockEntity designer, ItemStack held) {
		CompoundTag plan = PackPlan.read(held);
		if (plan == null)
			return DesignerCommands.refuse(player, "plan.blank");
		PartPayment bill = PackPlan.bill(plan);
		bill.add(new ItemStack(CEPackItems.casing(PackPlan.size(plan))));
		if (!DesignerCommands.pays(player, designer, bill))
			return false;
		DesignerCommands.give(player, PackPlan.finished(plan));
		return say(player, "designer.assembled");
	}

	/** Takes a half-built engine apart: its casing and every part fitted go back to the player. */
	public static boolean dismantle(Player player, ItemStack held) {
		CompoundTag plan = PackPlan.read(held);
		if (plan == null)
			return DesignerCommands.refuse(player, "plan.blank");
		PackSize size = PackPlan.size(plan);
		List<PackPlan.Need> fitted = PackPlan.fittedParts(plan);
		held.shrink(1);
		DesignerCommands.give(player, PackUnpacker.casing(size));
		for (PackPlan.Need need : fitted) {
			ItemStack sample = new ItemStack(need.item());
			for (int left = need.count(); left > 0; left -= sample.getMaxStackSize())
				DesignerCommands.give(player, sample.copyWithCount(Math.min(left, sample.getMaxStackSize())));
		}
		return say(player, "designer.dismantled");
	}

	private static boolean say(Player player, String key) {
		player.displayClientMessage(CELang.translate(key)
			.component()
			.copy()
			.withStyle(ChatFormatting.GREEN), true);
		return true;
	}
}
