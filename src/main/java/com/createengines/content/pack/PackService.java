package com.createengines.content.pack;

import java.util.ArrayList;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.createengines.content.CreativeService;
import com.createengines.content.PartSwap;
import com.createengines.content.WearService;
import com.createengines.content.battery.BatteryBlock;
import com.createengines.content.battery.BatteryBlockEntity;
import com.createengines.content.cylinder.CylinderBlock;
import com.createengines.content.cylinder.CylinderBlockEntity;
import com.createengines.content.head.CylinderHeadBlock;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.createengines.content.rotor.RotorHousingBlockEntity;
import com.createengines.content.turbo.TurbochargerBlock;
import com.createengines.content.turbo.TurbochargerBlockEntity;
import com.createengines.engine.sim.CylinderSpec;
import com.createengines.registry.CEComponents;
import com.createengines.registry.CEItems;
import com.createengines.registry.CELang;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Servicing a Packed Engine where it stands: a Service Kit or a new part used on it goes to the part of the miniature it is
 * aimed at, or, if that one has no use for it, to the worst one that has. It costs what it does on a full engine, one kit use
 * or one part for each, and the engine carries on with the motion it had. Only servicing: nothing is added to the design or
 * taken from it that was not already there to wear.
 */
public final class PackService {

	/** What a held stack can do for an engine. */
	private enum Job {
		KIT, CREATIVE, PISTON, ROD, RING, GASKET, PLUG, SEALS, HEAD, TURBO, BATTERY;

		/** Whether the part held is a block, which a player may as well mean to put down beside the pack. */
		boolean block() {
			return this == HEAD || this == TURBO || this == BATTERY;
		}

		/** Whether a need of this kind is something this job does. */
		boolean does(PackNeed need) {
			PackNeed.Kind kind = need.kind();
			return switch (this) {
				case KIT -> need.kit();
				case CREATIVE -> kind != PackNeed.Kind.NO_PISTON && kind != PackNeed.Kind.NO_ROD;
				case PISTON -> kind == PackNeed.Kind.PISTON || kind == PackNeed.Kind.NO_PISTON;
				case ROD -> kind == PackNeed.Kind.ROD || kind == PackNeed.Kind.NO_ROD;
				case RING -> false;
				case GASKET -> kind == PackNeed.Kind.GASKET || kind == PackNeed.Kind.GASKET_BLOWN;
				case PLUG -> kind == PackNeed.Kind.PLUG || kind == PackNeed.Kind.PLASMA;
				case SEALS -> kind == PackNeed.Kind.SEALS || kind == PackNeed.Kind.SEALS_FAILED;
				case HEAD -> kind == PackNeed.Kind.HEAD_BROKEN || kind == PackNeed.Kind.HEAD_WARPED;
				case TURBO -> kind == PackNeed.Kind.TURBO || kind == PackNeed.Kind.TURBO_FAILED
					|| kind == PackNeed.Kind.TURBO_LEAKING;
				case BATTERY -> kind == PackNeed.Kind.BATTERY;
			};
		}
	}

	private PackService() {
	}

	private static @Nullable Job jobOf(ItemStack stack) {
		if (stack.isEmpty())
			return null;
		if (CreativeService.isKit(stack))
			return Job.CREATIVE;
		if (CEItems.SERVICE_KIT.isIn(stack))
			return Job.KIT;
		if (CylinderBlock.isPiston(stack))
			return Job.PISTON;
		if (WearService.rodOf(stack) != null)
			return Job.ROD;
		if (CEItems.PISTON_RING.isIn(stack))
			return Job.RING;
		if (WearService.gasketOf(stack) != null)
			return Job.GASKET;
		if (CEItems.SPARK_PLUG.isIn(stack) || CEItems.PLASMA_INJECTION_SYSTEM.isIn(stack))
			return Job.PLUG;
		if (CEItems.APEX_SEALS.isIn(stack))
			return Job.SEALS;
		if (stack.getItem() instanceof BlockItem item) {
			Block block = item.getBlock();
			if (block instanceof CylinderHeadBlock)
				return Job.HEAD;
			if (block instanceof TurbochargerBlock)
				return Job.TURBO;
			if (block instanceof BatteryBlock)
				return Job.BATTERY;
		}
		return null;
	}

	/** Whether {@code stack} is something a pack can be serviced with. */
	public static boolean isServiceItem(ItemStack stack) {
		return jobOf(stack) != null;
	}

	/** Whether {@code stack} would do something for {@code need}: what a client outlines with it in hand. */
	public static boolean wouldDo(ItemStack stack, PackNeed need) {
		Job job = jobOf(stack);
		return job != null && job.does(need);
	}

	/**
	 * {@code stack} used on the pack at {@code hit}. Null when the pack makes nothing of it, so the use goes on as it would
	 * against any block; sneaking does that too.
	 */
	static @Nullable ItemInteractionResult use(ItemStack stack, Level level, PackedEngineBlockEntity pack, Player player,
		InteractionHand hand, BlockHitResult hit) {
		Job job = player.isShiftKeyDown() ? null : jobOf(stack);
		if (job == null || pack.view() == null || pack.casing() == null)
			return null;
		if (!(level instanceof ServerLevel world))
			// A block is only held back from being put down when the pack has said it has a use for one
			return job.block() && pack.needs()
				.stream()
				.noneMatch(job::does) ? null : ItemInteractionResult.sidedSuccess(true);
		PackedDesign design = pack.currentDesign();
		if (design == null)
			return null;

		// The engine's own level while it runs; one that will not start is worked on in a level made for the purpose
		PackedEngine engine = pack.engine();
		DesignLevel idle = engine == null ? new DesignLevel(PackedEngine.CORNER, level) : null;
		if (idle != null)
			design.fill(idle, PackedEngine.CORNER, level);
		Level bench = idle != null ? idle : engine.level();
		List<BlockPos> blocks = blocks(design);
		try {
			BlockPos aimed = PackAim.cell(pack.casing()
				.origin(pack.getBlockPos(), pack.size()), pack.size()
					.divisor(), hit.getLocation(), hit.getDirection());
			List<PackNeed> needs = PackNeed.of(bench, blocks, PackedEngine.CORNER);
			BlockPos target = target(job, stack, bench, needs, aimed);
			if (target == null) {
				if (job.block())
					return null;
				say(player, refusal(job, needs));
				return ItemInteractionResult.sidedSuccess(false);
			}
			BlockPos at = PackedEngine.CORNER.offset(target);
			apply(job, stack, bench, at, player, hand, world, pack.getBlockPos());
			// A running engine is heard through its own level; one standing outside it has to be sounded here
			if (idle != null || job.block() || job == Job.PISTON || job == Job.ROD || job == Job.PLUG || job == Job.RING)
				level.playSound(null, pack.getBlockPos(), SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.3f, 1.8f);
			int left = PackNeed.of(bench, blocks, PackedEngine.CORNER)
				.size();
			pack.serviced(PackedDesign.capture(bench, blocks));
			say(player, left == 0 ? "pack.service.done" : "pack.service.left", left);
		} finally {
			if (idle != null)
				idle.forget();
		}
		return ItemInteractionResult.sidedSuccess(false);
	}

	static List<BlockPos> blocks(PackedDesign design) {
		List<BlockPos> blocks = new ArrayList<>(design.entries()
			.size());
		for (PackedDesign.Entry entry : design.entries())
			blocks.add(PackedEngine.CORNER.offset(entry.offset()));
		return blocks;
	}

	/** The block the held part goes to: the one aimed at if it has a use for it, else the worst that has, else none. */
	private static @Nullable BlockPos target(Job job, ItemStack stack, Level bench, List<PackNeed> needs, BlockPos aimed) {
		// A ring is no repair to seek a home for: it goes where it is aimed, as on a full engine
		if (job == Job.RING)
			return takesRing(bench, PackedEngine.CORNER.offset(aimed)) ? aimed : null;
		BlockPos first = null;
		for (PackNeed need : needs) {
			if (!job.does(need) || !fits(job, stack, bench, PackedEngine.CORNER.offset(need.cell()), need))
				continue;
			if (need.cell()
				.equals(aimed))
				return aimed;
			if (first == null)
				first = need.cell();
		}
		return first;
	}

	/** Whether the part held is better than what stands at {@code at}, and belongs there. */
	private static boolean fits(Job job, ItemStack stack, Level bench, BlockPos at, PackNeed need) {
		if (job == Job.KIT || job == Job.CREATIVE)
			return true;
		// A part that is itself failed, or no less worn than the one in, repairs nothing
		if (Boolean.TRUE.equals(stack.get(CEComponents.FAILED.get())) || Boolean.TRUE.equals(stack.get(CEComponents.SEAL_LEAK.get())))
			return false;
		double carried = WearService.wearOf(stack);
		if (carried >= 1 || !need.kind()
			.failure() && carried >= need.wear())
			return false;
		BlockState state = bench.getBlockState(at);
		if (job.block())
			return ((BlockItem) stack.getItem()).getBlock() == state.getBlock();
		// A coil does not fit on a Plasma Injection System
		return job != Job.PLUG || !CEItems.PLASMA_INJECTION_SYSTEM.isIn(stack)
			|| !state.getOptionalValue(CylinderHeadBlock.HAS_COIL)
				.orElse(false);
	}

	private static boolean takesRing(Level bench, BlockPos at) {
		return bench.getBlockEntity(at) instanceof CylinderBlockEntity body && !body.showsThrown() && body.getBlockState()
			.getValue(CylinderBlock.HAS_PISTON)
			&& body.getBlockState()
				.getValue(CylinderBlock.RINGS) < CylinderSpec.MAX_RINGS;
	}

	private static void apply(Job job, ItemStack stack, Level bench, BlockPos at, Player player, InteractionHand hand,
		ServerLevel world, BlockPos site) {
		switch (job) {
			case KIT -> serviceWithKit(stack, bench, at, player, hand);
			case CREATIVE -> CreativeService.onBlock(bench, at, player, hand);
			case PISTON -> PartSwap.piston(bench, at, stack, player);
			case ROD -> PartSwap.rod(bench, at, stack, player);
			case RING -> {
				BlockState state = bench.getBlockState(at);
				bench.setBlockAndUpdate(at, state.setValue(CylinderBlock.RINGS, state.getValue(CylinderBlock.RINGS) + 1));
				if (!player.isCreative())
					stack.shrink(1);
			}
			case GASKET -> WearService.onHead(stack, bench, at, player, hand);
			case PLUG -> PartSwap.plug(bench, at, stack, player);
			case SEALS -> WearService.onRotor(stack, bench, at, player, hand);
			case HEAD, TURBO, BATTERY -> PartSwap.block(bench, at, stack, player, world, site);
		}
	}

	private static void serviceWithKit(ItemStack kit, Level bench, BlockPos at, Player player, InteractionHand hand) {
		BlockEntity entity = bench.getBlockEntity(at);
		if (entity instanceof CylinderBlockEntity)
			WearService.onCylinder(kit, bench, at, player, hand);
		else if (entity instanceof CylinderHeadBlockEntity)
			WearService.onHead(kit, bench, at, player, hand);
		else if (entity instanceof RotorHousingBlockEntity)
			WearService.onRotor(kit, bench, at, player, hand);
		else if (entity instanceof TurbochargerBlockEntity)
			WearService.onTurbo(kit, bench, at, player, hand);
		else if (entity instanceof BatteryBlockEntity)
			WearService.onBattery(kit, bench, at, player, hand);
	}

	/** Why a part held did nothing: what has to be done first, or that nothing wants it. */
	private static String refusal(Job job, List<PackNeed> needs) {
		if ((job == Job.PISTON || job == Job.ROD) && needs.stream()
			.anyMatch(need -> need.kind() == PackNeed.Kind.ROD_THROWN))
			return "message.wear.clear_the_wreck";
		if (job == Job.PISTON && needs.stream()
			.anyMatch(need -> need.kind() == PackNeed.Kind.PISTON_SEIZED))
			return "pack.service.seized";
		return "pack.service.nothing";
	}

	private static void say(Player player, String key, Object... args) {
		player.displayClientMessage(CELang.translate(key, args)
			.component(), true);
	}
}
