package com.createengines.content.pack;

import java.util.ArrayList;
import java.util.List;

import com.createengines.content.pack.controller.ControlTarget;
import com.createengines.content.pack.controller.PackControllerBlock;
import com.createengines.content.pack.controller.PackControllerBlockEntity;

import net.minecraft.world.level.Level;

/**
 * The Pack Controllers standing against a pack's casing: the only way redstone reaches the design inside. Each hands its signal
 * to every part of the kind it is set to; two set alike give the stronger.
 */
final class PackControls {

	/** Ticks from one search round the casing to the next. */
	private static final int LOOK_EVERY = 10;

	private final PackedEngineBlockEntity pack;
	private List<PackControllerBlockEntity> found = new ArrayList<>();
	private List<PackControllerBlockEntity> before = new ArrayList<>();
	private final int[] signals = new int[ControlTarget.values().length];
	private int wait;

	PackControls(PackedEngineBlockEntity pack) {
		this.pack = pack;
	}

	/** Each server tick, before the engine's: hands the engine what the controllers receive. */
	void feed(PackedEngine engine) {
		for (int i = found.size() - 1; i >= 0; i--)
			if (found.get(i)
				.isRemoved())
				found.remove(i);
		if (--wait <= 0) {
			wait = LOOK_EVERY;
			search();
		}
		java.util.Arrays.fill(signals, 0);
		for (PackControllerBlockEntity controller : found) {
			int target = controller.target()
				.ordinal();
			signals[target] = Math.max(signals[target], controller.signal());
		}
		engine.wire(signals);
		for (PackControllerBlockEntity controller : found) {
			ControlTarget target = controller.target();
			controller.report(signals[target.ordinal()], engine.controlled(target));
		}
	}

	/** Lets every controller go, as the engine stops. */
	void release() {
		for (PackControllerBlockEntity controller : found)
			if (!controller.isRemoved())
				controller.disengage();
		found.clear();
		wait = 0;
	}

	private void search() {
		Level level = pack.getLevel();
		if (level == null)
			return;
		List<PackControllerBlockEntity> old = found;
		found = before;
		found.clear();
		before = old;
		PackSides.each(pack, (at, face) -> {
			if (level.isLoaded(at) && level.getBlockEntity(at) instanceof PackControllerBlockEntity controller && controller.getBlockState()
				.getValue(PackControllerBlock.FACING) == face.getOpposite())
				found.add(controller);
		});
		for (PackControllerBlockEntity controller : old)
			if (!controller.isRemoved() && !found.contains(controller))
				controller.disengage();
	}
}
