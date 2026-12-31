package com.createengines.content.pack;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.simibubi.create.content.equipment.goggles.GogglesItem;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * What a placed pack keeps for looking after it: on the server the list of what wants servicing, which clients are told of when
 * it changes, and the figures of whatever part a player in goggles is looking at; on the client that list, and which part of the
 * miniature the player is on.
 */
final class PackUpkeep {

	private static final String NEEDS = "Needs";
	/** Ticks between two looks at what wants servicing, and between two at who is looking. */
	private static final int NEEDS_EVERY = 20, WATCH_EVERY = 10;
	/** As far as goggles are read from, blocks. */
	private static final double READ_FROM = 8;

	private final PackedEngineBlockEntity pack;
	private List<PackNeed> needs = List.of();
	/** Set when the design has been built or changed, so the list is taken again at once. */
	private boolean due = true;
	/** Client only: the design's block the player is looking at. */
	private @Nullable BlockPos lookedAt;

	PackUpkeep(PackedEngineBlockEntity pack) {
		this.pack = pack;
	}

	List<PackNeed> needs() {
		return needs;
	}

	@Nullable BlockPos lookedAt() {
		return lookedAt;
	}

	void lookAt(@Nullable BlockPos cell) {
		lookedAt = cell;
	}

	/** The design is not what it was. */
	void stale() {
		due = true;
	}

	/** One server tick of a running pack; whether there is something new to tell its clients. */
	boolean tick(PackedEngine engine, ServerLevel level) {
		boolean changed = false;
		if (due || level.getGameTime() % NEEDS_EVERY == 0)
			changed = take(engine.level(), pack.design());
		if (level.getGameTime() % WATCH_EVERY == 0)
			changed |= watch(engine, level);
		return changed;
	}

	/** The same for a pack whose engine will not start, from its design as it stands. */
	boolean idle(Level world) {
		PackedDesign design = pack.design();
		if (design == null || !due)
			return false;
		DesignLevel level = new DesignLevel(PackedEngine.CORNER, world);
		try {
			design.fill(level, PackedEngine.CORNER, world);
			return take(level, design);
		} finally {
			level.forget();
		}
	}

	private boolean take(Level level, @Nullable PackedDesign design) {
		due = false;
		if (design == null)
			return false;
		List<PackNeed> now = PackNeed.of(level, PackService.blocks(design), PackedEngine.CORNER);
		if (PackNeed.write(now)
			.equals(PackNeed.write(needs)))
			return false;
		needs = now;
		return true;
	}

	/** Has the figures of each part a player in goggles is looking at sent with the next update. */
	private boolean watch(PackedEngine engine, ServerLevel level) {
		PackCasing casing = pack.casing();
		if (casing == null)
			return false;
		boolean told = false;
		for (ServerPlayer player : level.players()) {
			if (player.distanceToSqr(Vec3.atCenterOf(pack.getBlockPos())) > (READ_FROM + 4) * (READ_FROM + 4)
				|| !GogglesItem.isWearingGoggles(player))
				continue;
			if (!(player.pick(READ_FROM, 1, false) instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK
				|| !hit.getBlockPos()
					.equals(pack.getBlockPos()) && !pack.isPart(hit.getBlockPos()))
				continue;
			BlockPos at = PackedEngine.CORNER.offset(PackAim.cell(casing.origin(pack.getBlockPos(), pack.size()), pack.size()
				.divisor(), hit.getLocation(), hit.getDirection()));
			if (engine.level()
				.getBlockEntity(at) == null)
				continue;
			engine.tanks()
				.tell(at);
			told = true;
		}
		return told;
	}

	void write(CompoundTag tag) {
		tag.put(NEEDS, PackNeed.write(needs));
	}

	void read(CompoundTag tag) {
		needs = PackNeed.read(tag, NEEDS);
	}
}
