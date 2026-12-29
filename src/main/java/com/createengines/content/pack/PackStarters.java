package com.createengines.content.pack;

import java.util.ArrayList;
import java.util.List;

import com.createengines.content.starter.StarterBlock;
import com.createengines.content.starter.StarterBlockEntity;
import com.createengines.engine.EngineMount;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/**
 * The starters standing against a pack's casing: a Starter or Heavy Starter at any side of any cell, its pinion towards that
 * cell. They crank the engine inside as they would a crankshaft, and are the only way to start a pack: a pack that has stopped
 * stays stopped until one of them, powered, turns it over.
 */
final class PackStarters implements EngineMount {

	/** Ticks from one search round the casing to the next: a starter just put down engages within half a second. */
	private static final int LOOK_EVERY = 10;

	private final PackedEngineBlockEntity pack;
	private List<StarterBlockEntity> found = new ArrayList<>();
	private List<StarterBlockEntity> before = new ArrayList<>();
	private int wait;

	PackStarters(PackedEngineBlockEntity pack) {
		this.pack = pack;
	}

	@Override
	public List<StarterBlockEntity> starters() {
		return found;
	}

	@Override
	public KineticBlockEntity shaft() {
		return pack;
	}

	/** Each server tick, before the engine's: drops what has gone or been turned away, and now and then searches again. */
	void look() {
		for (int i = found.size() - 1; i >= 0; i--) {
			StarterBlockEntity starter = found.get(i);
			if (starter.isRemoved())
				found.remove(i);
			else if (!engages(starter)) {
				found.remove(i);
				starter.detachFromEngine();
			}
		}
		if (--wait > 0)
			return;
		wait = LOOK_EVERY;
		search();
	}

	/** Lets every starter go, as the engine stops: none is left drawing on its input for an engine that is not there. */
	void release() {
		for (StarterBlockEntity starter : found)
			if (!starter.isRemoved())
				starter.detachFromEngine();
		found.clear();
		wait = 0;
	}

	private boolean engages(StarterBlockEntity starter) {
		PackCasing casing = pack.casing();
		if (casing == null)
			return false;
		BlockPos into = starter.getBlockPos()
			.relative(starter.getBlockState()
				.getValue(StarterBlock.FACING));
		return inside(casing.corner(pack.getBlockPos()), casing.cells(), into);
	}

	private static boolean inside(BlockPos corner, BlockPos cells, BlockPos pos) {
		return pos.getX() >= corner.getX() && pos.getY() >= corner.getY() && pos.getZ() >= corner.getZ()
			&& pos.getX() < corner.getX() + cells.getX() && pos.getY() < corner.getY() + cells.getY()
			&& pos.getZ() < corner.getZ() + cells.getZ();
	}

	/** Looks at the layer of cells outside each face of the casing for starters pointing in. */
	private void search() {
		Level level = pack.getLevel();
		if (pack.casing() == null || level == null || pack.casing()
			.volume() > PackSize.MAX_CELLS)
			return;
		List<StarterBlockEntity> old = found;
		found = before;
		found.clear();
		before = old;
		PackSides.each(pack, (at, face) -> {
			if (level.isLoaded(at) && level.getBlockEntity(at) instanceof StarterBlockEntity starter && starter.getBlockState()
				.getValue(StarterBlock.FACING) == face.getOpposite())
				found.add(starter);
		});
		for (StarterBlockEntity starter : old)
			if (!starter.isRemoved() && !found.contains(starter))
				starter.detachFromEngine();
	}
}
