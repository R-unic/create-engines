package com.createengines.engine;

import java.util.List;

import com.createengines.compat.sable.SableCompat;
import com.createengines.config.CEConfig;
import com.createengines.engine.sim.Thermal;
import com.createengines.engine.sim.Tuning;
import com.createengines.engine.topology.EngineLayout;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A warm engine clears the snow lying round it: now and then one layer comes off one column near a cylinder. Only snow layers,
 * never snow blocks, powder snow or ice, which somebody may have built with.
 */
public final class SnowMelt {

	/** Ticks between one engine's looks. */
	public static final int EVERY = 10;
	/** The block temperature from which it melts: warm enough for its coolant to be doing something. */
	public static final double FROM = Thermal.THERMOSTAT;
	/** How far to each side of a cylinder the snow goes. */
	private static final int REACH = 2;
	/** A column is looked down from this far over a cylinder, over its head, */
	private static final int ABOVE = 2;
	/** to this far under it, which is the ground round an engine stood on a block of foundation. */
	private static final int BELOW = 2;
	/** The most columns one look tries, however long the engine. */
	private static final int MOST = 8;

	private SnowMelt() {
	}

	/** Whether an engine at {@code temperature} melts snow, as the server is set. */
	public static boolean melts(double temperature) {
		return temperature >= FROM && Tuning.engineTemperature && CEConfig.MELT_SNOW.get();
	}

	/** One look of an engine in the world: a column near a cylinder for each cylinder it has, up to {@link #MOST}. */
	static void around(Level level, List<EngineLayout.Cylinder> cylinders, double temperature) {
		if (cylinders.isEmpty() || !melts(temperature))
			return;
		for (int i = Math.min(MOST, cylinders.size()); i > 0; i--)
			column(level, cylinders.get(level.random.nextInt(cylinders.size()))
				.pos());
	}

	/** One look of an engine that is all at one place, as a Packed Engine is. */
	public static void around(Level level, BlockPos pos, double temperature, int looks) {
		if (!melts(temperature))
			return;
		for (int i = 0; i < looks; i++)
			column(level, pos);
	}

	private static void column(Level level, BlockPos from) {
		// An engine on a ship melts the ground it is over, not the ship's own far-off plot
		BlockPos centre = SableCompat.worldBlockPos(level, from);
		RandomSource random = level.random;
		int x = centre.getX() + random.nextInt(2 * REACH + 1) - REACH;
		int z = centre.getZ() + random.nextInt(2 * REACH + 1) - REACH;
		BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
		for (int dy = ABOVE; dy >= -BELOW; dy--) {
			at.set(x, centre.getY() + dy, z);
			// Reading a block of an unloaded chunk would load it
			if (!level.isLoaded(at))
				return;
			BlockState state = level.getBlockState(at);
			if (!state.is(Blocks.SNOW))
				continue;
			int layers = state.getValue(SnowLayerBlock.LAYERS);
			if (layers > 1)
				level.setBlockAndUpdate(at, state.setValue(SnowLayerBlock.LAYERS, layers - 1));
			else
				level.removeBlock(at, false);
			return;
		}
	}
}
