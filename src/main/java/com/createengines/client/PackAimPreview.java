package com.createengines.client;

import org.jetbrains.annotations.Nullable;

import com.createengines.content.pack.PackAim;
import com.createengines.content.pack.PackNeed;
import com.createengines.content.pack.PackService;
import com.createengines.content.pack.PackView;
import com.createengines.content.pack.PackedEngineBlockEntity;
import com.createengines.content.pack.PackedPartBlockEntity;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.equipment.goggles.GogglesItem;

import net.createmod.catnip.outliner.Outliner;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Says which part of a packed engine's miniature the player is on, which its goggles then read, and outlines it. With a part
 * or kit in hand it outlines, too, every part of that pack it would set right; with a wrench, the part's dial is
 * {@link PackDialControl}'s to turn. Client only.
 */
public final class PackAimPreview {

	private static final int AIMED = 0xFFFFFF;
	private static final int WANTS = 0xFFB040;
	/** Most parts outlined at once. */
	private static final int MOST = 32;
	private static final String BOX = "create_engines.pack_aim";

	private static @Nullable PackedEngineBlockEntity last;

	private PackAimPreview() {
	}

	public static void onClientTick(ClientTickEvent.Post event) {
		Minecraft minecraft = Minecraft.getInstance();
		PackedEngineBlockEntity pack = aimedAt(minecraft);
		if (last != null && last != pack)
			last.lookAt(null);
		last = pack;
		if (pack == null) {
			PackDialControl.aim(null, null);
			return;
		}
		ItemStack held = minecraft.player.getItemInHand(InteractionHand.MAIN_HAND);
		boolean service = PackService.isServiceItem(held);
		boolean wrench = AllItems.WRENCH.isIn(held);
		boolean goggles = GogglesItem.isWearingGoggles(minecraft.player);
		PackView view = pack.view();
		if (view == null || pack.casing() == null || !service && !wrench && !goggles) {
			pack.lookAt(null);
			PackDialControl.aim(null, null);
			return;
		}
		BlockHitResult hit = (BlockHitResult) minecraft.hitResult;
		Vec3 origin = pack.casing()
			.origin(pack.getBlockPos(), pack.size());
		int divisor = pack.size()
			.divisor();
		BlockPos cell = PackAim.cell(origin, divisor, hit.getLocation(), hit.getDirection());
		if (view.level()
			.getBlockState(cell)
			.isAir())
			cell = null;
		pack.lookAt(cell);
		boolean dialled = PackDialControl.aim(wrench ? pack : null, cell);
		if (cell != null && (service || goggles || dialled))
			Outliner.getInstance()
				.showAABB(BOX, PackAim.box(origin, divisor, cell))
				.colored(AIMED)
				.lineWidth(1 / 64f);
		if (!service)
			return;
		int shown = 0;
		for (PackNeed need : pack.needs()) {
			if (shown >= MOST || !PackService.wouldDo(held, need))
				continue;
			Outliner.getInstance()
				.showAABB(BOX + shown++, PackAim.box(origin, divisor, need.cell())
					.inflate(1 / 256d))
				.colored(WANTS)
				.lineWidth(1 / 64f);
		}
	}

	/** The pack under the crosshair, any cell of its casing counting; null otherwise. */
	private static @Nullable PackedEngineBlockEntity aimedAt(Minecraft minecraft) {
		if (minecraft.player == null || minecraft.level == null || minecraft.screen != null || minecraft.options.hideGui)
			return null;
		if (!(minecraft.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK)
			return null;
		BlockEntity entity = minecraft.level.getBlockEntity(hit.getBlockPos());
		if (entity instanceof PackedPartBlockEntity part && part.pack() != null)
			entity = minecraft.level.getBlockEntity(part.pack());
		return entity instanceof PackedEngineBlockEntity pack ? pack : null;
	}
}
