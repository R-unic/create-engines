package com.createengines.client.designer;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.jetbrains.annotations.Nullable;

import com.createengines.content.pack.designer.DesignerEditor;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

/**
 * Blocks laid in one stroke of the mouse: every cell it crosses in the plane the first went down in is filled with the same block,
 * turned the same way. The server is asked for a few a tick, which is as fast as it answers.
 */
final class DesignerRow {

	private static final int PER_TICK = 2;

	final BlockPos from;
	final Direction face;
	private final DesignerEditor.Aim aim;
	private final Set<BlockPos> crossed = new HashSet<>();
	private final Deque<BlockPos> waiting = new ArrayDeque<>();
	private BlockPos last;

	/** @param from the cell the first block goes in, by {@code aim} */
	DesignerRow(BlockPos from, DesignerEditor.Aim aim) {
		this.from = from;
		this.face = aim.face();
		this.aim = aim;
		last = from;
		reach(from, true);
	}

	/** Carries the row on to a cell, filling the ones between. */
	void to(@Nullable BlockPos cell, java.util.function.Predicate<BlockPos> free) {
		if (cell == null)
			return;
		int steps = Math.max(Math.abs(cell.getX() - last.getX()), Math.max(Math.abs(cell.getY() - last.getY()), Math.abs(cell.getZ() - last.getZ())));
		for (int step = 1; step <= steps; step++) {
			double share = (double) step / steps;
			BlockPos next = new BlockPos((int) Math.round(last.getX() + (cell.getX() - last.getX()) * share),
				(int) Math.round(last.getY() + (cell.getY() - last.getY()) * share),
				(int) Math.round(last.getZ() + (cell.getZ() - last.getZ()) * share));
			reach(next, free.test(next));
		}
		last = cell;
	}

	private void reach(BlockPos cell, boolean free) {
		if (crossed.add(cell) && free)
			waiting.add(cell);
	}

	List<BlockPos> waiting() {
		return new ArrayList<>(waiting);
	}

	boolean done() {
		return waiting.isEmpty();
	}

	/** The next asks to send: each a block put straight into its cell. */
	List<DesignerEditor.Aim> next() {
		List<DesignerEditor.Aim> asks = new ArrayList<>();
		while (asks.size() < PER_TICK && !waiting.isEmpty())
			asks.add(new DesignerEditor.Aim(waiting.poll(), face, Vec3.ZERO.add(0.5, 0.5, 0.5), aim.yaw(), aim.pitch()));
		return asks;
	}
}
