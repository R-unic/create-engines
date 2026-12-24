package com.createengines.content.pack.bench;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import org.jetbrains.annotations.Nullable;

import com.createengines.content.blueprint.BlueprintBuilder;
import com.createengines.content.blueprint.BlueprintItem;
import com.createengines.content.blueprint.BlueprintRecorder;
import com.createengines.content.blueprint.EngineBlueprintPolicy;
import com.createengines.content.blueprint.PartPayment;
import com.createengines.content.blueprint.RecordedBlueprint;
import com.createengines.content.pack.EngineBench;
import com.createengines.content.pack.PackCasing;
import com.createengines.content.pack.PackRules;
import com.createengines.content.pack.PackSize;
import com.createengines.content.pack.PackedDesign;
import com.createengines.content.pack.PackedEngine;
import com.createengines.content.pack.PackedEngineBlockEntity;
import com.createengines.engine.blueprint.Blueprint;
import com.createengines.engine.blueprint.BlueprintCodec;
import com.createengines.engine.blueprint.BlueprintException;
import com.createengines.engine.blueprint.BlueprintRules;
import com.createengines.registry.CEComponents;
import com.createengines.registry.CELang;
import com.createengines.registry.CEPackBlocks;

import net.createmod.catnip.levelWrappers.SchematicLevel;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The bench's buttons, on the server: pack what stands on it, load a blueprint or a packed engine onto it, record it into a
 * blueprint, and clear it. Nothing is made or lost by any of them: a blueprint's parts are paid for as a build's are, a packed
 * engine loaded onto the bench is used up, and one packed from the bench costs nothing more than what stands there.
 */
public final class BenchCommands {

	/** Most things named when something is refused. */
	private static final int MAX_LINES = 5;

	private BenchCommands() {
	}

	/** Packs what stands on the bench at its size and empties it. */
	public static boolean pack(Player player, EngineBenchBlockEntity bench) {
		BenchBuild build = bench.build();
		List<BlockPos> blocks = build.blocks();
		if (blocks.isEmpty())
			return refuse(player, "bench.empty");
		PackRules.Result verdict = PackRules.check(build.level(), blocks);
		if (!verdict.accepted())
			return refuse(player, "bench.refused." + verdict.reason()
				.name()
				.toLowerCase(java.util.Locale.ROOT), CELang.translate("bench.this_design")
					.component());
		PackSize size = bench.packSize();
		PackedDesign design;
		PackCasing casing;
		try {
			design = PackedDesign.capture(build.level(), blocks);
			casing = PackedEngine.casing(bench.getLevel(), design, size);
		} catch (IllegalArgumentException e) {
			return refuse(player, "bench.too_big");
		}
		if (casing.volume() > PackSize.MAX_CELLS)
			return refuse(player, "bench.too_big");
		give(player, EngineBench.packedItem(design, size, casing));
		build.clear();
		bench.changed();
		return true;
	}

	/** Puts what the held stack holds onto an empty bench: a packed engine's design, or a recorded blueprint's. */
	public static boolean load(Player player, EngineBenchBlockEntity bench, BenchEditor.Hand hand) {
		if (!bench.build()
			.isEmpty())
			return refuse(player, "bench.not_empty");
		ItemStack held = hand.get();
		if (held.is(CEPackBlocks.PACKED_ENGINE.asItem()))
			return loadPacked(player, bench, hand);
		RecordedBlueprint recorded = held.getItem() instanceof BlueprintItem ? BlueprintItem.recorded(held) : null;
		if (recorded == null)
			return refuse(player, "bench.load_what");
		return loadBlueprint(player, bench, recorded);
	}

	private static boolean loadPacked(Player player, EngineBenchBlockEntity bench, BenchEditor.Hand hand) {
		ItemStack held = hand.get();
		CompoundTag packed = held.get(CEComponents.PACKED_DESIGN.get());
		PackedDesign design = PackedEngineBlockEntity.designOf(packed, bench.getLevel()
			.registryAccess());
		if (design == null)
			return refuse(player, "bench.load_what");
		BlockPos corner = centred(design.size());
		if (corner == null)
			return refuse(player, "bench.too_big");
		bench.build()
			.load(design, corner);
		if (!player.isCreative()) {
			ItemStack left = held.copy();
			left.shrink(1);
			hand.set(left);
		}
		bench.changed();
		return true;
	}

	/** Where a design of this size stands in the middle of the floor, or null if it does not fit the bench. */
	private static @Nullable BlockPos centred(BlockPos size) {
		if (size.getX() > BenchGrid.WIDTH || size.getY() > BenchGrid.HEIGHT || size.getZ() > BenchGrid.DEPTH)
			return null;
		return new BlockPos((BenchGrid.WIDTH - size.getX()) / 2, 0, (BenchGrid.DEPTH - size.getZ()) / 2);
	}

	private static boolean loadBlueprint(Player player, EngineBenchBlockEntity bench, RecordedBlueprint recorded) {
		Blueprint blueprint;
		try {
			blueprint = BlueprintCodec.decode(recorded.text());
			BlueprintRules.check(blueprint, EngineBlueprintPolicy.INSTANCE);
		} catch (BlueprintException e) {
			return refuse(player, "blueprint.refused");
		}
		int lowX = 0, lowY = 0, lowZ = 0, highX = 0, highY = 0, highZ = 0;
		for (Blueprint.Part part : blueprint.parts()) {
			lowX = Math.min(lowX, part.x());
			lowY = Math.min(lowY, part.y());
			lowZ = Math.min(lowZ, part.z());
			highX = Math.max(highX, part.x());
			highY = Math.max(highY, part.y());
			highZ = Math.max(highZ, part.z());
		}
		BlockPos corner = centred(new BlockPos(highX - lowX + 1, highY - lowY + 1, highZ - lowZ + 1));
		if (corner == null)
			return refuse(player, "bench.too_big");

		PartPayment bill = new PartPayment();
		boolean free = player.isCreative();
		for (Blueprint.Part part : blueprint.parts()) {
			BlockState state = BlueprintBuilder.stateOf(part);
			if (state == null)
				return refuse(player, "blueprint.refused");
			if (!bill.add(state, part.dials()) && !free)
				return refuse(player, "blueprint.build.unbuildable", state.getBlock()
					.getName());
		}
		if (!free) {
			// The bench's stash pays first, then the player's own pockets
			List<ItemStack> parts = new ArrayList<>();
			for (int slot = 0; slot < bench.stash()
				.getSlots(); slot++)
				parts.add(bench.stash()
					.getStackInSlot(slot));
			for (int slot = 0; slot < player.getInventory()
				.getContainerSize(); slot++)
				parts.add(player.getInventory()
					.getItem(slot));
			List<Component> shortOf = bill.missing(parts, MAX_LINES);
			if (!shortOf.isEmpty()) {
				refuse(player, "blueprint.build.missing", recorded.name());
				for (Component line : shortOf)
					player.displayClientMessage(Component.literal("  ")
						.append(line)
						.withStyle(ChatFormatting.GRAY), false);
				return false;
			}
			bill.take(parts);
			bench.setChanged();
		}

		SchematicLevel design = bench.build()
			.level();
		BlockPos origin = BenchGrid.at(corner.offset(-lowX, -lowY, -lowZ));
		for (Blueprint.Part part : blueprint.parts())
			design.setBlock(origin.offset(part.x(), part.y(), part.z()), BlueprintBuilder.stateOf(part), 3);
		for (Blueprint.Part part : blueprint.parts())
			BlueprintBuilder.setDials(design, origin.offset(part.x(), part.y(), part.z()), part);
		bench.changed();
		return true;
	}

	/** Records the engine on the bench into the held blueprint, as using one on a built engine does. */
	public static boolean record(Player player, EngineBenchBlockEntity bench, BenchEditor.Hand hand) {
		ItemStack held = hand.get();
		if (!(held.getItem() instanceof BlueprintItem))
			return refuse(player, "bench.record_what");
		BenchBuild build = bench.build();
		BlockPos engine = null;
		if (!build.isEmpty()) {
			PackRules.Result verdict = PackRules.check(build.level(), build.blocks());
			if (verdict.layout() != null)
				engine = verdict.layout()
					.primary();
		}
		if (engine == null)
			return refuse(player, "bench.refused.no_engine", CELang.translate("bench.this_design")
				.component());
		BlueprintRecorder.Result result = BlueprintRecorder.record(build.level(), engine, BlueprintItem.nameOf(held),
			player.getGameProfile()
				.getName());
		if (!result.ok())
			return refuse(player, "blueprint.refused");
		try {
			ItemStack stamped = held.copy();
			stamped.set(CEComponents.BLUEPRINT.get(), new RecordedBlueprint(BlueprintCodec.encode(result.blueprint()), result
				.blueprint()
				.name(), result.blueprint()
					.parts()
					.size()));
			hand.set(stamped);
		} catch (BlueprintException e) {
			return refuse(player, "blueprint.too_big");
		}
		player.displayClientMessage(CELang.translate("blueprint.recorded", result.blueprint()
			.parts()
			.size())
			.component()
			.copy()
			.withStyle(ChatFormatting.GREEN), true);
		return true;
	}

	/** Takes everything off the bench, parts into the stash. */
	public static boolean clear(Player player, ServerLevel world, EngineBenchBlockEntity bench, Consumer<ItemStack> back) {
		BenchBuild build = bench.build();
		if (build.isEmpty())
			return false;
		for (BlockPos at : bench.highestFirst()) {
			if (build.level()
				.getBlockState(at)
				.isAir())
				continue;
			List<ItemStack> drops = BenchHands.breakOff(world, build.level(), at, bench.getBlockPos(), player);
			if (!player.isCreative())
				drops.forEach(back);
		}
		build.clear();
		bench.changed();
		return true;
	}

	private static boolean refuse(Player player, String key, Object... args) {
		player.displayClientMessage(CELang.translate(key, args)
			.component()
			.copy()
			.withStyle(ChatFormatting.RED), true);
		return false;
	}

	private static void give(Player player, ItemStack stack) {
		if (!player.getInventory()
			.add(stack))
			player.drop(stack, false);
	}
}
