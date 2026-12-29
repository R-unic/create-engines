package com.createengines.client;

import com.createengines.content.CasingPaint;
import com.createengines.content.EngineCasingBlock;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.decoration.copycat.CopycatBlockEntity;
import com.simibubi.create.content.decoration.copycat.CopycatPanelBlock;
import com.simibubi.create.content.decoration.copycat.CopycatStepBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;

/**
 * Sheet metal for the film's vehicles: Create's Copycat Panels and Steps in the look of a painted Engine Casing, which a dye
 * paints in a copycat too. A panel is three sixteenths of a block thick, so bodywork goes round an engine that is as wide as the
 * vehicle's frame and leaves it hardly wider. Part of {@link ShowcaseRunFilm}.
 */
final class ShowcaseRunFilmPanels {

	private ShowcaseRunFilmPanels() {
	}

	static BlockState painted(Block casing, CasingPaint paint) {
		return casing.defaultBlockState()
			.setValue(EngineCasingBlock.PAINT, paint);
	}

	/** A sheet against whatever is behind it, seen from the {@code out} side; {@code UP} is one that lies on the block below. */
	static void panel(ServerLevel level, BlockPos pos, Direction out, BlockState look) {
		copy(level, pos, AllBlocks.COPYCAT_PANEL.getDefaultState()
			.setValue(CopycatPanelBlock.FACING, out), look);
	}

	/** A quarter of a block along one edge: the {@code side} it is against, low or high. */
	static void step(ServerLevel level, BlockPos pos, Direction side, Half half, BlockState look) {
		copy(level, pos, AllBlocks.COPYCAT_STEP.getDefaultState()
			.setValue(CopycatStepBlock.FACING, side)
			.setValue(CopycatStepBlock.HALF, half), look);
	}

	/** Takes a sheet off by hand. The casing it copied goes with it, and does not drop. */
	static void remove(ServerLevel level, BlockPos pos) {
		if (level.getBlockEntity(pos) instanceof CopycatBlockEntity sheet)
			sheet.setConsumedItem(ItemStack.EMPTY);
		level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
	}

	private static void copy(ServerLevel level, BlockPos pos, BlockState copycat, BlockState look) {
		level.setBlock(pos, copycat, Block.UPDATE_ALL);
		if (level.getBlockEntity(pos) instanceof CopycatBlockEntity sheet) {
			// The first time it takes the paint of a neighbour in the same casing; the second is the dye
			sheet.setMaterial(look);
			sheet.setMaterial(look);
			sheet.setConsumedItem(new ItemStack(look.getBlock()));
		}
	}
}
