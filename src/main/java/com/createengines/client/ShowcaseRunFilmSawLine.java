package com.createengines.client;

import static com.createengines.client.ShowcaseRun.set;
import static com.createengines.client.ShowcaseRunWorks.axisState;

import java.util.Map;
import java.util.TreeMap;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.saw.SawBlock;
import com.simibubi.create.content.logistics.funnel.BeltFunnelBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * A saw between two short belts, eastwards: a barrel of stock at the west end, a barrel for what is cut at the east. Three
 * cogwheels in a row behind turn the belts one way and the saw the other, which is how a saw passes on what a belt hands it. Part of
 * {@link ShowcaseRunFilm}.
 *
 * @param saw   the saw's place
 * @param belt  how long each belt is
 */
record ShowcaseRunFilmSawLine(BlockPos saw, int belt) {

	/** Lays the line; the cogwheel behind the first belt's end or the last one's beginning is where it is driven. */
	void build(ServerLevel level, BlockPos at, Item stock) {
		int y = saw.getY();
		int z = saw.getZ();
		for (int x = saw.getX() - 1; x <= saw.getX() + 1; x++)
			set(level, at, x, y, z - 1, axisState(AllBlocks.COGWHEEL.get(), Axis.Z));
		level.setBlock(at.offset(saw), AllBlocks.MECHANICAL_SAW.getDefaultState()
			.setValue(BlockStateProperties.FACING, Direction.UP)
			.setValue(SawBlock.AXIS_ALONG_FIRST_COORDINATE, false), net.minecraft.world.level.block.Block.UPDATE_ALL);
		ShowcaseRunFilmWorks.belt(level, at.offset(west() + 1, y, z), at.offset(saw.west()), Axis.Z);
		ShowcaseRunFilmWorks.belt(level, at.offset(saw.east()), at.offset(east() - 1, y, z), Axis.Z);
		for (int x : new int[] {west() + 1, saw.getX(), east() - 1})
			for (int down = 0; down < y; down++)
				set(level, at, x, down, z, AllBlocks.METAL_GIRDER.getDefaultState());
		for (int x : new int[] {west(), east()}) {
			for (int down = 0; down <= y; down++)
				set(level, at, x, down, z, axisState(Blocks.STRIPPED_SPRUCE_LOG, Axis.Y));
			set(level, at, x, y + 1, z, Blocks.BARREL.defaultBlockState()
				.setValue(BlockStateProperties.FACING, Direction.UP));
		}
		// Filled once, and nothing after
		if (level.getBlockEntity(at.offset(west(), y + 1, z)) instanceof Container barrel)
			for (int slot = 0; slot < barrel.getContainerSize(); slot++)
				barrel.setItem(slot, new ItemStack(stock, 64));
		set(level, at, west() + 1, y + 1, z, AllBlocks.ANDESITE_BELT_FUNNEL.getDefaultState()
			.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST)
			.setValue(BeltFunnelBlock.SHAPE, BeltFunnelBlock.Shape.PUSHING));
		set(level, at, east() - 1, y + 1, z, AllBlocks.ANDESITE_BELT_FUNNEL.getDefaultState()
			.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
	}

	private int west() {
		return saw.getX() - belt - 1;
	}

	private int east() {
		return saw.getX() + belt + 1;
	}

	/** What the saw does and what has come off the line, for the log. */
	String report(ServerLevel level, BlockPos at) {
		Map<String, Integer> cut = new TreeMap<>();
		if (level.getBlockEntity(at.offset(east(), saw.getY() + 1, saw.getZ())) instanceof Container barrel)
			for (int slot = 0; slot < barrel.getContainerSize(); slot++)
				if (!barrel.getItem(slot)
					.isEmpty())
					cut.merge(barrel.getItem(slot)
						.getItem()
						.toString(), barrel.getItem(slot)
							.getCount(), Integer::sum);
		return "saw " + ShowcaseRunFilmWorks.speed(level, at.offset(saw)) + ", cut " + cut;
	}
}
