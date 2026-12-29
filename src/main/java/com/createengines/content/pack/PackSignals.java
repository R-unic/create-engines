package com.createengines.content.pack;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToIntFunction;

import com.createengines.content.airflow.ThrottleBlockEntity;

import net.createmod.catnip.levelWrappers.SchematicLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Redstone on a face of a packed engine reaches the design's blocks on that face of its box, as it would if the engine stood
 * full size and the signal were put against them: a Throttle takes it, and so does anything else that reads redstone there.
 * The design has nothing round it, so the signal is stood just outside the box as a vanilla target block, which gives an
 * exact strength on every side. It is never one of the design's own blocks, so it is not saved, drawn or unpacked.
 * <p>
 * A Throttle on no face of the box has nowhere to be given a signal from, so it takes the strongest any face receives.
 */
final class PackSignals {

	/** For each face, the cells just outside the box that touch a block entity of the design on that face. */
	private final Map<Direction, List<BlockPos>> outside = new EnumMap<>(Direction.class);
	private final int[] given = new int[Direction.values().length];
	/** The Throttles on no face of the box. */
	private final List<BlockPos> buried = new ArrayList<>();
	private final SchematicLevel design;

	private PackSignals(SchematicLevel design) {
		this.design = design;
	}

	static PackSignals of(SchematicLevel design, List<BlockPos> blocks) {
		PackSignals signals = new PackSignals(design);
		if (blocks.isEmpty())
			return signals;
		BlockPos low = blocks.get(0);
		BlockPos high = blocks.get(0);
		for (BlockPos pos : blocks) {
			low = new BlockPos(Math.min(low.getX(), pos.getX()), Math.min(low.getY(), pos.getY()), Math.min(low.getZ(), pos.getZ()));
			high = new BlockPos(Math.max(high.getX(), pos.getX()), Math.max(high.getY(), pos.getY()), Math.max(high.getZ(), pos.getZ()));
		}
		for (BlockPos pos : blocks) {
			if (design.getBlockEntity(pos) == null)
				continue;
			boolean reached = false;
			for (Direction face : Direction.values()) {
				int edge = face.getAxisDirection() == Direction.AxisDirection.POSITIVE ? face.getAxis()
					.choose(high.getX(), high.getY(), high.getZ()) : face.getAxis()
						.choose(low.getX(), low.getY(), low.getZ());
				if (face.getAxis()
					.choose(pos.getX(), pos.getY(), pos.getZ()) == edge) {
					signals.outside.computeIfAbsent(face, any -> new ArrayList<>())
						.add(pos.relative(face));
					reached = true;
				}
			}
			if (!reached && design.getBlockEntity(pos) instanceof ThrottleBlockEntity)
				signals.buried.add(pos);
		}
		return signals;
	}

	/** The signals the faces were last given, four bits to a face. */
	long given() {
		long all = 0;
		for (int signal : given)
			all = all << 4 | Math.min(15, signal);
		return all;
	}

	/**
	 * Hands the design what the pack's faces receive now.
	 *
	 * @param world the strongest signal a face of the pack receives, asked only for faces the design has something on,
	 *              or for every face while it holds a buried Throttle
	 */
	void feed(ToIntFunction<Direction> world) {
		if (!buried.isEmpty()) {
			int best = 0;
			for (Direction face : Direction.values())
				best = Math.max(best, world.applyAsInt(face));
			for (BlockPos pos : buried)
				if (design.getBlockEntity(pos) instanceof ThrottleBlockEntity throttle)
					throttle.hand(best);
		}
		for (Map.Entry<Direction, List<BlockPos>> face : outside.entrySet()) {
			int signal = world.applyAsInt(face.getKey());
			int index = face.getKey()
				.ordinal();
			if (signal == given[index])
				continue;
			given[index] = signal;
			for (BlockPos pos : face.getValue())
				design.setBlock(pos, signal == 0 ? Blocks.AIR.defaultBlockState()
					: Blocks.TARGET.defaultBlockState()
						.setValue(BlockStateProperties.POWER, Math.min(15, signal)),
					Block.UPDATE_CLIENTS);
		}
	}
}
