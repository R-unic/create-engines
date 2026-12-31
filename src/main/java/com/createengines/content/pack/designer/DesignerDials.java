package com.createengines.content.pack.designer;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.createengines.content.blueprint.EngineDials;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The value boxes of a block in a design level (a throw's angle, a lobe's, a head's metering), on the designer or in a
 * Packed Engine, which in the world are set by holding the use key on them. The list is the one a blueprint records
 * ({@link EngineDials}).
 */
public final class DesignerDials {

	/** Most steps one ask moves a dial: a whole turn of the finest of them. */
	static final int MOST_STEPS = 72;

	/** One dial of one block, as it stands now. */
	public record Set(EngineDials.Dial dial, ScrollValueBehaviour box) {
	}

	private DesignerDials() {
	}

	/** The dials that can be set on the block at {@code at} now, in the order {@link EngineDials} lists them. */
	public static List<Set> on(Level design, BlockPos at) {
		BlockEntity entity = design.getBlockEntity(at);
		if (entity == null)
			return List.of();
		List<Set> found = new ArrayList<>();
		for (EngineDials.Dial dial : EngineDials.of(BuiltInRegistries.BLOCK.getKey(entity.getBlockState()
			.getBlock())
			.toString())) {
			Optional.ofNullable(dial.on(entity))
				.filter(ScrollValueBehaviour::isActive)
				.filter(box -> shown(design, at, entity.getBlockState(), box))
				.ifPresent(box -> found.add(new Set(dial, box)));
		}
		return found;
	}

	/** Whether the block has the dial's box on any of its sides now: a throw hides its split angle's until it has a split pin. */
	private static boolean shown(Level design, BlockPos at, BlockState state, ScrollValueBehaviour box) {
		ValueBoxTransform slot = box.getSlotPositioning();
		if (!(slot instanceof ValueBoxTransform.Sided sided))
			return slot.shouldRender(design, at, state);
		for (Direction side : Direction.values())
			if (sided.fromSide(side)
				.shouldRender(design, at, state))
				return true;
		return false;
	}

	/** Moves one dial by {@code steps}: an angle goes round, anything else stops at its ends. Whether it moved. */
	public static boolean move(Level design, BlockPos at, int which, int steps) {
		List<Set> dials = on(design, at);
		if (which < 0 || which >= dials.size() || Math.abs((long) steps) > MOST_STEPS)
			return false;
		Set set = dials.get(which);
		int low = set.dial()
			.min(), high = set.dial()
				.max(), now = set.box()
					.getValue();
		int next = now + steps;
		if (set.dial()
			.name()
			.endsWith("_angle"))
			next = low + Math.floorMod(next - low, high - low + 1);
		else
			next = Math.max(low, Math.min(high, next));
		if (next == now)
			return false;
		set.box()
			.setValue(next);
		return true;
	}
}
