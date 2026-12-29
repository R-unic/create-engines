package com.createengines.client;

import java.util.ArrayList;
import java.util.List;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.decoration.copycat.CopycatPanelBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * What a person in the film can click on from where their eyes are, by the rule a player is held to: the crosshair has to be on that very
 * side of the block, with nothing before it, and within an arm's length. So nobody puts a fence on one whose top is over their head, or a
 * barrel on a truck's bed they cannot see. Part of {@link ShowcaseRunFilm}.
 */
final class ShowcaseRunFilmReach {

	/** How far a player reaches is 4.5; this is a little less, for they do not stand still. */
	static final double ARM = 4.4;
	/** Where on a side the crosshair is tried, from its middle to its edge. */
	private static final double[] ACROSS = {0, -0.55, 0.55, -0.85, 0.85};
	/** The ground first, as it is for most things that are put down. */
	private static final Direction[] SIDES = {Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST, Direction.UP};

	/** Where blocks lie that are seen somewhere else: those of the truck. */
	interface Place {

		/** From where a thing is seen to where its block lies. */
		Vec3 in(Vec3 seen);

		/** The other way. */
		Vec3 out(Vec3 lies);
	}

	/** Blocks that are where they are seen. */
	static final Place WORLD = new Place() {
		@Override
		public Vec3 in(Vec3 seen) {
			return seen;
		}

		@Override
		public Vec3 out(Vec3 lies) {
			return lies;
		}
	};

	private ShowcaseRunFilmReach() {
	}

	/** The click that puts a block there: against what is on that {@code side} of it, or on any when that is null. Null when there is none. */
	static BlockHitResult against(ServerLevel level, Vec3 eyes, BlockPos pos, Direction side, boolean panel) {
		if (far(eyes, pos))
			return null;
		// What grows there is clicked on itself, and gives way
		BlockState there = level.getBlockState(pos);
		if (side == null && !there.isAir()) {
			BlockHitResult hit = on(level, eyes, pos);
			if (hit != null)
				return hit;
		}
		for (Direction way : SIDES) {
			BlockPos beside = pos.relative(way);
			if (side != null && side != way || level.getBlockState(beside)
				.canBeReplaced())
				continue;
			BlockHitResult hit = panel && carriesOn(level, beside) ? next(level, eyes, beside, way.getOpposite()) : side(level, eyes, beside, way.getOpposite());
			if (hit != null)
				return hit;
		}
		return null;
	}

	/** Whether a Copycat Panel clicked there with another carries on from it, as Create has it, instead of standing on it. */
	static boolean carriesOn(ServerLevel level, BlockPos pos) {
		return AllBlocks.COPYCAT_PANEL.has(level.getBlockState(pos));
	}

	/** The click on whatever is seen of a block, or null. It need not be a plain box: a packed engine is several. */
	static BlockHitResult on(ServerLevel level, Vec3 eyes, BlockPos pos) {
		VoxelShape shape = level.getBlockState(pos)
			.getShape(level, pos);
		if (far(eyes, pos) || shape.isEmpty())
			return null;
		AABB box = shape.bounds()
			.move(pos);
		for (Direction face : SIDES) {
			if (behind(eyes, box, face))
				continue;
			for (Vec3 point : points(box, face)) {
				BlockHitResult hit = look(level, eyes, point, 1);
				if (hit != null && hit.getBlockPos()
					.equals(pos) && hit.getLocation()
						.distanceTo(eyes) <= ARM)
					return hit;
			}
		}
		return null;
	}

	private static boolean far(Vec3 eyes, BlockPos pos) {
		return eyes.distanceToSqr(Vec3.atCenterOf(pos)) > (ARM + 1.5) * (ARM + 1.5);
	}

	private static BlockHitResult side(ServerLevel level, Vec3 eyes, BlockPos pos, Direction face) {
		VoxelShape shape = level.getBlockState(pos)
			.getShape(level, pos);
		if (shape.isEmpty())
			return null;
		AABB box = shape.bounds()
			.move(pos);
		if (behind(eyes, box, face))
			return null;
		for (Vec3 point : points(box, face)) {
			BlockHitResult hit = click(level, eyes, pos, face, point);
			if (hit != null)
				return hit;
		}
		return null;
	}

	/** The click on a panel's broad side near the edge it is to be carried on over. */
	private static BlockHitResult next(ServerLevel level, Vec3 eyes, BlockPos pos, Direction over) {
		BlockState state = level.getBlockState(pos);
		Direction face = state.getValue(CopycatPanelBlock.FACING);
		AABB box = state.getShape(level, pos)
			.bounds()
			.move(pos);
		if (over.getAxis() == face.getAxis() || behind(eyes, box, face))
			return null;
		Vec3 edge = middle(box, face).add(Vec3.atLowerCornerOf(over.getNormal())
			.scale(0.38));
		Direction along = Direction.fromAxisAndDirection(other(face.getAxis(), over.getAxis()), Direction.AxisDirection.POSITIVE);
		for (double aside : new double[] {0, 0.25, -0.25}) {
			BlockHitResult hit = click(level, eyes, pos, face, edge.add(Vec3.atLowerCornerOf(along.getNormal())
				.scale(aside)));
			if (hit != null)
				return hit;
		}
		return null;
	}

	private static Axis other(Axis one, Axis two) {
		for (Axis axis : Axis.values())
			if (axis != one && axis != two)
				return axis;
		throw new IllegalArgumentException("there is no third axis to " + one + " and " + two);
	}

	private static Vec3 middle(AABB box, Direction face) {
		return box.getCenter()
			.add(face.getStepX() * box.getXsize() / 2, face.getStepY() * box.getYsize() / 2, face.getStepZ() * box.getZsize() / 2);
	}

	/** Whether that side is turned away from the eyes. */
	private static boolean behind(Vec3 eyes, AABB box, Direction face) {
		return eyes.subtract(middle(box, face))
			.dot(Vec3.atLowerCornerOf(face.getNormal())) < 0.02;
	}

	private static List<Vec3> points(AABB box, Direction face) {
		Vec3 middle = middle(box, face);
		List<Vec3> points = new ArrayList<>();
		for (double a : ACROSS)
			for (double b : ACROSS) {
				double x = face.getAxis() == Axis.X ? 0 : a * box.getXsize() / 2;
				double y = face.getAxis() == Axis.Y ? 0 : (face.getAxis() == Axis.X ? a : b) * box.getYsize() / 2;
				double z = face.getAxis() == Axis.Z ? 0 : b * box.getZsize() / 2;
				points.add(middle.add(x, y, z));
			}
		return points;
	}

	/** What the crosshair is on when it is held to that point, if it is that side of that block. */
	private static BlockHitResult click(ServerLevel level, Vec3 eyes, BlockPos pos, Direction face, Vec3 point) {
		if (point.distanceTo(eyes) > ARM)
			return null;
		BlockHitResult hit = look(level, eyes, point, 0.05);
		return hit != null && hit.getBlockPos()
			.equals(pos) && hit.getDirection() == face ? hit : null;
	}

	/** The first thing on the way from the eyes to a point, and so far past it. */
	private static BlockHitResult look(ServerLevel level, Vec3 eyes, Vec3 point, double past) {
		Vec3 to = point.add(point.subtract(eyes)
			.normalize()
			.scale(past));
		return BlockGetter.traverseBlocks(eyes, to, level, (blocks, at) -> {
			BlockState state = blocks.getBlockState(at);
			return blocks.clipWithInteractionOverride(eyes, to, at, state.getShape(blocks, at), state);
		}, blocks -> null);
	}
}
