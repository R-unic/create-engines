package com.createengines.content.pack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.jetbrains.annotations.Nullable;

import com.createengines.content.airflow.ThrottleBlockEntity;
import com.createengines.content.camshaft.CompressionBrakeBlock;
import com.createengines.content.governor.GovernorBlockEntity;
import com.createengines.content.pack.controller.ControlTarget;
import com.createengines.content.supercharger.SuperchargerBlockEntity;
import com.createengines.content.turbo.TurbochargerBlockEntity;
import com.createengines.content.vaporiser.NitrousVaporiserBlockEntity;
import com.createengines.engine.topology.EngineLayout;

import net.minecraft.core.BlockPos;

/** Which blocks of a design each {@link ControlTarget} is, and the signals they are handed. */
final class PackWiring {

	private final DesignLevel design;
	private final List<BlockPos> blocks;
	private final Map<ControlTarget, List<BlockPos>> parts = new EnumMap<>(ControlTarget.class);
	/** The layout {@link #parts} was taken from: a part that fails has the engine built again with another. */
	private @Nullable EngineLayout layout;
	private final int[] given = new int[ControlTarget.values().length];

	PackWiring(DesignLevel design, List<BlockPos> blocks) {
		this.design = design;
		this.blocks = blocks;
	}

	/** Hands each target's parts its signal, indexed by ordinal. */
	void wire(int[] signals, EngineLayout now) {
		boolean rebuilt = now != layout;
		if (rebuilt)
			read(now);
		else if (Arrays.equals(signals, given))
			return;
		System.arraycopy(signals, 0, given, 0, given.length);
		design.unwire();
		for (ControlTarget target : ControlTarget.values())
			if (signals[target.ordinal()] > 0)
				design.wire(parts.get(target), signals[target.ordinal()]);
	}

	/** How many parts of this kind the engine has. */
	int count(ControlTarget target) {
		List<BlockPos> found = parts.get(target);
		return found == null ? 0 : found.size();
	}

	private void read(EngineLayout now) {
		layout = now;
		for (ControlTarget target : ControlTarget.values())
			parts.put(target, new ArrayList<>());
		for (BlockPos pos : blocks) {
			Object part = design.getBlockEntity(pos);
			if (part instanceof ThrottleBlockEntity)
				add(ControlTarget.THROTTLE, pos);
			else if (part instanceof GovernorBlockEntity)
				add(ControlTarget.GOVERNOR, pos);
			else if (part instanceof TurbochargerBlockEntity)
				add(ControlTarget.TURBO, pos);
			else if (part instanceof SuperchargerBlockEntity)
				add(ControlTarget.SUPERCHARGER, pos);
			else if (part instanceof NitrousVaporiserBlockEntity)
				add(ControlTarget.NITROUS, pos);
			if (design.getBlockState(pos)
				.getBlock() instanceof CompressionBrakeBlock)
				add(ControlTarget.COMPRESSION_BRAKE, pos);
		}
		now.camLines()
			.forEach(line -> line.segments()
				.forEach(pos -> {
					if (!(design.getBlockState(pos)
						.getBlock() instanceof CompressionBrakeBlock))
						add(ControlTarget.FUEL_CUT, pos);
				}));
		now.ports()
			.forEach(port -> port.exhaustBrakes()
				.forEach(pos -> add(ControlTarget.EXHAUST_BRAKE, pos)));
	}

	private void add(ControlTarget target, BlockPos pos) {
		List<BlockPos> found = parts.get(target);
		if (!found.contains(pos))
			found.add(pos);
	}
}
