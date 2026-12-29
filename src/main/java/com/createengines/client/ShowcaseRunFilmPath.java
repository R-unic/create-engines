package com.createengines.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.function.Predicate;

import com.simibubi.create.content.kinetics.belt.BeltBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The way a person in the film takes on foot: round what stands about, up a step but over no fence, off the belts, and never on the
 * railway or in the truck's lane, where they would be run over. Part of {@link ShowcaseRunFilm}.
 */
final class ShowcaseRunFilmPath {

	/** The most places looked at before a way is given up: enough to go right round the works. */
	private static final int REACH = 9000;
	/** A jump, and a drop nobody minds. */
	private static final double UP = 1.05;
	private static final double DOWN = 2.1;
	/** What the legs take without a jump. */
	private static final double STEP = 0.6;

	/** Half the width of a body as it is drawn. */
	private static final double SHOULDER = 0.47;
	/** How many places more are looked at for one with room, when one without has been found. */
	private static final int MORE = 60;

	private record Cell(int x, int z, int height) {
	}

	private record Open(Cell cell, double y, double spent, double guess) {
	}

	private final ServerLevel level;
	private final BlockPos corner;

	private ShowcaseRunFilmPath(ServerLevel level, BlockPos corner) {
		this.level = level;
		this.corner = corner;
	}

	/** The corners of the shortest way to a place that will do, or null when there is none. {@code towards} is about where that is. */
	static List<Vec3> find(ServerLevel level, BlockPos corner, Vec3 from, Vec3 towards, Predicate<Vec3> there) {
		return new ShowcaseRunFilmPath(level, corner).find(from, towards, there);
	}

	/** Whether a vehicle comes by there. */
	static boolean lane(BlockPos corner, double x, double z) {
		double along = x - corner.getX();
		double across = z - corner.getZ();
		boolean rails = across > ShowcaseRunFilmRails.RAIL - 1.6 && across < ShowcaseRunFilmRails.RAIL + 2.6;
		boolean road = along > 16 && across > -8.4 && across < -1.2;
		return rails || road;
	}

	/** Whether one can take a step that way and stand as high as before, with room for the shoulders, off the vehicles' ways. */
	static boolean level(ServerLevel level, BlockPos corner, Vec3 from, Vec3 step) {
		ShowcaseRunFilmPath path = new ShowcaseRunFilmPath(level, corner);
		double y = path.stand(from.x + step.x, from.y, from.z + step.z);
		return Math.abs(y - from.y) < 0.1 && path.roomy(new Vec3(from.x + step.x, y, from.z + step.z));
	}

	/** The same, however narrow it is, and a step down as well. */
	static boolean squeeze(ServerLevel level, BlockPos corner, Vec3 from, Vec3 step) {
		double up = new ShowcaseRunFilmPath(level, corner).stand(from.x + step.x, from.y, from.z + step.z) - from.y;
		return up < STEP && up > -UP;
	}

	/** The nearest place to that one with room for the shoulders, or that one when there is none. */
	static Vec3 room(ServerLevel level, BlockPos corner, Vec3 at) {
		ShowcaseRunFilmPath path = new ShowcaseRunFilmPath(level, corner);
		for (double far = 0; far < 1.5; far += 0.1)
			for (int turn = 0; turn < 16; turn++) {
				double x = at.x + far * Math.cos(turn * Math.PI / 8);
				double z = at.z + far * Math.sin(turn * Math.PI / 8);
				Vec3 there = new Vec3(x, path.stand(x, at.y, z), z);
				if (Math.abs(there.y - at.y) < STEP && path.roomy(there))
					return there;
			}
		return at;
	}

	/** Whether one can go so far that way over level ground without touching anything. */
	static boolean open(ServerLevel level, BlockPos corner, Vec3 from, Vec3 way, double far) {
		return new ShowcaseRunFilmPath(level, corner).clear(from, from.add(way.scale(far)));
	}

	/** Whether one can go straight there over level ground without touching anything. */
	static boolean straight(ServerLevel level, BlockPos corner, Vec3 from, Vec3 to) {
		return new ShowcaseRunFilmPath(level, corner).clear(from, to);
	}

	/** Whether nobody's arm is in a wall there: a body is drawn wider than the game holds it to be, but not down at the shins. */
	private boolean roomy(Vec3 feet) {
		return level.noCollision(new AABB(feet.x - SHOULDER, feet.y + 0.6, feet.z - SHOULDER, feet.x + SHOULDER, feet.y + 1.8, feet.z + SHOULDER));
	}

	private static Cell cell(double x, double y, double z) {
		return new Cell((int) Math.floor(x), (int) Math.floor(z), (int) Math.round(y * 4));
	}

	private List<Vec3> find(Vec3 from, Vec3 towards, Predicate<Vec3> there) {
		PriorityQueue<Open> open = new PriorityQueue<>((a, b) -> Double.compare(a.spent + a.guess, b.spent + b.guess));
		Map<Cell, Cell> came = new HashMap<>();
		Map<Cell, Double> best = new HashMap<>();
		Map<Cell, Double> heights = new HashMap<>();
		Set<Cell> done = new HashSet<>();
		Cell start = cell(from.x, from.y, from.z);
		best.put(start, 0.0);
		heights.put(start, from.y);
		open.add(new Open(start, from.y, 0, away(start, towards)));
		Cell narrow = null;
		int last = REACH;
		while (!open.isEmpty() && done.size() < last) {
			Open at = open.poll();
			if (!done.add(at.cell))
				continue;
			Vec3 here = new Vec3(at.cell.x + 0.5, at.y, at.cell.z + 0.5);
			if (there.test(here)) {
				if (roomy(here))
					return straighten(from, at.cell, came, heights);
				if (narrow == null) {
					narrow = at.cell;
					last = Math.min(REACH, done.size() + MORE);
				}
			}
			for (int dx = -1; dx <= 1; dx++)
				for (int dz = -1; dz <= 1; dz++) {
					if (dx == 0 && dz == 0)
						continue;
					double y = stand(here.x + dx, at.y, here.z + dz);
					// Not across the corner of a wall, nor up or down over one
					if (Double.isNaN(y) || dx != 0 && dz != 0 && (Math.abs(y - at.y) > STEP || Double.isNaN(stand(here.x + dx, at.y, here.z))
						|| Double.isNaN(stand(here.x, at.y, here.z + dz))))
						continue;
					Cell next = cell(here.x + dx, y, here.z + dz);
					double spent = at.spent + Math.hypot(dx, dz) + (Math.abs(y - at.y) > STEP ? 1.5 : 0);
					if (done.contains(next) || spent >= best.getOrDefault(next, Double.MAX_VALUE))
						continue;
					best.put(next, spent);
					heights.put(next, y);
					came.put(next, at.cell);
					open.add(new Open(next, y, spent, away(next, towards)));
				}
		}
		return narrow == null ? null : straighten(from, narrow, came, heights);
	}

	private static double away(Cell cell, Vec3 towards) {
		return Math.max(0, Math.hypot(cell.x + 0.5 - towards.x, cell.z + 0.5 - towards.z) - 2);
	}

	/** How high somebody who comes from about {@code y} stands there, or NaN where they cannot. */
	private double stand(double x, double y, double z) {
		if (lane(corner, x, z))
			return Double.NaN;
		double floor = Double.NaN;
		for (int block = (int) Math.floor(y + UP); block >= y - DOWN - 1; block--) {
			BlockPos pos = BlockPos.containing(x, block, z);
			var state = level.getBlockState(pos);
			if (!state.getFluidState()
				.isEmpty())
				return Double.NaN;
			VoxelShape shape = state.getCollisionShape(level, pos);
			if (shape.isEmpty())
				continue;
			double top = pos.getY() + shape.max(Direction.Axis.Y);
			if (top > y + UP || state.getBlock() instanceof BeltBlock)
				return Double.NaN;
			floor = top;
			break;
		}
		return floor < y - DOWN || Double.isNaN(floor) || !level.noCollision(body(x, floor, z)) ? Double.NaN : floor;
	}

	private static AABB body(double x, double y, double z) {
		return new AABB(x - 0.31, y + 0.02, z - 0.31, x + 0.31, y + 1.8, z + 0.31);
	}

	private List<Vec3> straighten(Vec3 from, Cell last, Map<Cell, Cell> came, Map<Cell, Double> heights) {
		LinkedList<Vec3> all = new LinkedList<>();
		for (Cell cell = last; cell != null; cell = came.get(cell))
			all.addFirst(new Vec3(cell.x + 0.5, heights.get(cell), cell.z + 0.5));
		List<Vec3> cells = new ArrayList<>(all);
		List<Vec3> corners = new ArrayList<>();
		Vec3 at = from;
		int i = 0;
		// Out from beside a wall first, if the wall is in the way; and where they are is the place, but only its middle has been looked at
		if (cells.size() == 1 || !clear(from, cells.get(1))) {
			at = cells.get(0);
			corners.add(at);
		}
		while (i < cells.size() - 1) {
			int far = i + 1;
			while (far + 1 < cells.size() && clear(at, cells.get(far + 1)))
				far++;
			at = cells.get(far);
			corners.add(at);
			i = far;
		}
		return corners;
	}

	/** Whether one can go straight there without a jump. */
	private boolean clear(Vec3 a, Vec3 b) {
		double length = b.subtract(a)
			.horizontalDistance();
		double y = a.y;
		for (double done = 0.25; done < length; done += 0.25) {
			double stand = stand(a.x + (b.x - a.x) * done / length, y, a.z + (b.z - a.z) * done / length);
			Vec3 there = new Vec3(a.x + (b.x - a.x) * done / length, stand, a.z + (b.z - a.z) * done / length);
			if (Double.isNaN(stand) || Math.abs(stand - y) > 0.1 || !roomy(there))
				return false;
			y = stand;
		}
		return Math.abs(b.y - y) < 0.1;
	}
}
