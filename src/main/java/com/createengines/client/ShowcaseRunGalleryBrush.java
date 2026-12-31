package com.createengines.client;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * Builds one of the gallery's places: everything is laid out from the corner its engine is laid out from (x east, z south, 0 the first
 * free block over the levelled ground). Blocks go in with the shape their neighbours give them, so fences, walls, panes and stair
 * corners join up. Part of {@link ShowcaseRunGallery}.
 */
final class ShowcaseRunGalleryBrush {

	final ServerLevel level;
	final BlockPos at;
	final RandomSource random;

	ShowcaseRunGalleryBrush(ServerLevel level, BlockPos at, int seed) {
		this.level = level;
		this.at = at;
		this.random = RandomSource.create(seed);
	}

	BlockPos pos(int x, int y, int z) {
		return at.offset(x, y, z);
	}

	BlockState state(int x, int y, int z) {
		return level.getBlockState(pos(x, y, z));
	}

	boolean free(int x, int y, int z) {
		return state(x, y, z).canBeReplaced();
	}

	void set(int x, int y, int z, BlockState state) {
		level.setBlock(pos(x, y, z), Block.updateFromNeighbourShapes(state, level, pos(x, y, z)), Block.UPDATE_ALL);
	}

	/** As it is, whatever stands beside it. */
	void raw(int x, int y, int z, BlockState state) {
		level.setBlock(pos(x, y, z), state, Block.UPDATE_ALL);
	}

	/** One of the blocks, at random: name one twice and it comes twice as often. */
	void set(int x, int y, int z, Block... blocks) {
		set(x, y, z, pick(blocks));
	}

	BlockState pick(Block... blocks) {
		return blocks[blocks.length == 1 ? 0 : random.nextInt(blocks.length)].defaultBlockState();
	}

	/** Only where nothing stands yet. */
	void add(int x, int y, int z, BlockState state) {
		if (free(x, y, z))
			set(x, y, z, state);
	}

	void add(int x, int y, int z, Block... blocks) {
		add(x, y, z, pick(blocks));
	}

	void fill(int x0, int y0, int z0, int x1, int y1, int z1, Block... blocks) {
		for (BlockPos pos : BlockPos.betweenClosed(x0, y0, z0, x1, y1, z1))
			set(pos.getX(), pos.getY(), pos.getZ(), blocks);
	}

	void fill(int x0, int y0, int z0, int x1, int y1, int z1, BlockState state) {
		for (BlockPos pos : BlockPos.betweenClosed(x0, y0, z0, x1, y1, z1))
			set(pos.getX(), pos.getY(), pos.getZ(), state);
	}

	void clear(int x0, int y0, int z0, int x1, int y1, int z1) {
		for (BlockPos pos : BlockPos.betweenClosed(x0, y0, z0, x1, y1, z1))
			raw(pos.getX(), pos.getY(), pos.getZ(), Blocks.AIR.defaultBlockState());
	}

	static BlockState stair(Block block, Direction towards, boolean upsideDown) {
		return ShowcaseRunFilmYard.stairs(block, towards, upsideDown);
	}

	void stairs(int x, int y, int z, Block block, Direction towards) {
		set(x, y, z, stair(block, towards, false));
	}

	void bracket(int x, int y, int z, Block block, Direction towards) {
		set(x, y, z, stair(block, towards, true));
	}

	void slab(int x, int y, int z, Block block, boolean top) {
		set(x, y, z, block.defaultBlockState()
			.setValue(BlockStateProperties.SLAB_TYPE, top ? SlabType.TOP : SlabType.BOTTOM));
	}

	static BlockState log(Block block, Axis axis) {
		return ShowcaseRunWorks.axisState(block, axis);
	}

	void post(int x, int y0, int y1, int z, Block log) {
		fill(x, y0, z, x, y1, z, log(log, Axis.Y));
	}

	void beam(int x0, int y, int z0, int x1, int z1, Block log) {
		fill(x0, y, z0, x1, y, z1, log(log, x0 == x1 ? Axis.Z : Axis.X));
	}

	/** A lantern on a chain, its foot at {@code y}, from whatever is over it. */
	void hang(int x, int y, int z, Block lantern) {
		set(x, y, z, lantern.defaultBlockState()
			.setValue(LanternBlock.HANGING, true));
		for (int up = y + 1; up < y + 12 && free(x, up, z); up++)
			set(x, up, z, Blocks.CHAIN);
	}

	/** Unseen light, so that a machine under a roof reads on the picture. */
	void light(int x, int y, int z, int strength) {
		if (state(x, y, z).isAir())
			raw(x, y, z, Blocks.LIGHT.defaultBlockState()
				.setValue(BlockStateProperties.LEVEL, strength));
	}

	/** A trapdoor stood on edge against the block on the side it does not face. */
	void shutter(int x, int y, int z, Block door, Direction out) {
		set(x, y, z, door.defaultBlockState()
			.setValue(TrapDoorBlock.FACING, out)
			.setValue(TrapDoorBlock.OPEN, true));
	}

	/** A trapdoor lying flat, at the foot or the head of its block. */
	void board(int x, int y, int z, Block door, Direction facing, boolean top) {
		set(x, y, z, door.defaultBlockState()
			.setValue(TrapDoorBlock.FACING, facing)
			.setValue(TrapDoorBlock.HALF, top ? Half.TOP : Half.BOTTOM));
	}

	BlockState barrel(Direction facing) {
		return Blocks.BARREL.defaultBlockState()
			.setValue(BlockStateProperties.FACING, facing);
	}

	static BlockState facing(Block block, Direction facing) {
		BlockState state = block.defaultBlockState();
		return state.hasProperty(BlockStateProperties.HORIZONTAL_FACING) ? state.setValue(BlockStateProperties.HORIZONTAL_FACING, facing)
			: state.setValue(BlockStateProperties.FACING, facing);
	}

	/** Leaves that stay without a trunk. */
	static BlockState leaves(Block block) {
		return block.defaultBlockState()
			.setValue(BlockStateProperties.PERSISTENT, true);
	}

	/** Vines or the like down a wall that lies towards {@code wall}, as far as there is wall behind them. */
	void creeper(int x, int top, int z, Direction wall, int long_) {
		for (int y = top; y > top - long_; y--) {
			BlockPos behind = pos(x, y, z).relative(wall);
			if (free(x, y, z) && level.getBlockState(behind)
				.isFaceSturdy(level, behind, wall.getOpposite()))
				raw(x, y, z, Blocks.VINE.defaultBlockState()
					.setValue(VineBlock.getPropertyForFace(wall), true));
		}
	}

	void plant(int x, int y, int z, Block plant) {
		if (!free(x, y, z) || !plant.defaultBlockState()
			.canSurvive(level, pos(x, y, z)))
			return;
		if (plant instanceof DoublePlantBlock) {
			if (free(x, y + 1, z))
				DoublePlantBlock.placeAt(level, plant.defaultBlockState(), pos(x, y, z), Block.UPDATE_ALL);
		} else
			raw(x, y, z, plant.defaultBlockState());
	}

	/** A sign on a wall or on a post, with up to four lines on it. */
	void sign(int x, int y, int z, BlockState sign, boolean glowing, net.minecraft.world.item.DyeColor ink, String... lines) {
		set(x, y, z, sign);
		if (level.getBlockEntity(pos(x, y, z)) instanceof SignBlockEntity board)
			board.updateText(text -> {
				for (int i = 0; i < lines.length; i++)
					text = text.setMessage(i, Component.literal(lines[i]));
				return text.setColor(ink)
					.setHasGlowingText(glowing);
			}, true);
	}

	/** The first free block over the ground as it is now, trees and plants left out. */
	int top(int x, int z) {
		for (int y = 40; y > -30; y--) {
			BlockState under = state(x, y - 1, z);
			if (under.isSolid() && !under.is(BlockTags.LOGS) && !under.is(BlockTags.LEAVES))
				return y;
		}
		return -30;
	}

	/** A rounded lump of rock or leaves, sunk a little into the ground. */
	void lump(double x, double y, double z, double wide, double high, double deep, BlockState... of) {
		for (BlockPos pos : BlockPos.betweenClosed((int) Math.floor(x - wide), (int) Math.floor(y - high), (int) Math.floor(z - deep),
			(int) Math.ceil(x + wide), (int) Math.ceil(y + high), (int) Math.ceil(z + deep))) {
			double out = sq((pos.getX() - x) / wide) + sq((pos.getY() - y) / high) + sq((pos.getZ() - z) / deep);
			if (out + 0.18 * random.nextDouble() < 1 && free(pos.getX(), pos.getY(), pos.getZ()))
				raw(pos.getX(), pos.getY(), pos.getZ(), of[random.nextInt(of.length)]);
		}
	}

	static double sq(double v) {
		return v * v;
	}

	/** A trunk that may lean, with a few overlapping rounds of leaves at its head. */
	void tree(int x, int y, int z, int tall, Block log, Block leaf, double crown) {
		double lean = random.nextDouble() * 2 - 1;
		double side = random.nextDouble() * 2 - 1;
		int topX = x;
		int topZ = z;
		for (int up = 0; up < tall; up++) {
			topX = x + (int) Math.round(lean * sq((double) up / tall) * 1.6);
			topZ = z + (int) Math.round(side * sq((double) up / tall) * 1.6);
			raw(topX, y + up, topZ, log(log, Axis.Y));
		}
		BlockState leaves = leaves(leaf);
		lump(topX, y + tall, topZ, crown, crown * 0.62, crown, leaves);
		for (int i = 0; i < 4; i++) {
			double turn = Math.PI * 2 * (i + random.nextDouble() * 0.6) / 4;
			double off = crown * 0.75;
			lump(topX + Math.cos(turn) * off, y + tall - 0.8 + random.nextDouble() * 1.4, topZ + Math.sin(turn) * off, crown * 0.72, crown * 0.45,
				crown * 0.72, leaves);
		}
	}
}
