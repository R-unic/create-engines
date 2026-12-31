package com.createengines.client;

import static com.createengines.client.ShowcaseRun.CY;
import static com.createengines.client.ShowcaseRun.CZ;
import static com.createengines.client.ShowcaseRunFilmWorks.belt;
import static com.createengines.client.ShowcaseRunFilmWorks.chain;
import static com.createengines.client.ShowcaseRunFilmYard.stairs;
import static com.createengines.client.ShowcaseRunWorks.axisState;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.logistics.depot.DepotBlockEntity;
import com.simibubi.create.content.kinetics.speedController.SpeedControllerBlockEntity;
import com.simibubi.create.content.logistics.funnel.FunnelBlock;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import com.simibubi.create.content.redstone.diodes.BrassDiodeBlock;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * The ore wing of the film's works, at a right angle to the press hall. A barrel at its north end lets raw iron down on to a depot,
 * a lump at a time, and a mechanical arm takes each one and drops it between the crushing wheels; the conveyor carries what comes out
 * south through a fan's fire and a kiln to the presses. Part of {@link ShowcaseRunFilm}.
 *
 * <p>Places here are counted in blocks north of the line shaft and blocks west of the conveyor.
 */
final class ShowcaseRunFilmWing {

	/** The conveyor's line, which is also the ridge's. */
	static final int LINE = -16;

	private static final int BELT_Y = 1;
	private static final int BELT_NORTH = 17;
	/** Slow enough for a batch to be smelted between the crusher and the kiln's end. */
	private static final int BELT_RPM = 16;
	static final int CRUSHER = 13;
	private static final int BURNER = CRUSHER + 1;
	private static final int FAN = CRUSHER + 2;
	private static final int KILN_NORTH = 10;
	private static final int KILN_SOUTH = 8;
	private static final int STOCK_Y = CY + 3;

	/** How often in ticks a lump of ore is let down for the arm: the presses take them one by one, about fifty ticks each. */
	private static final int ORE_TICKS = 55;
	/** Where the ore is let down from, in blocks north of the line shaft and west of the conveyor: the barrel over its depot. */
	private static final int STOCK_NORTH = BELT_NORTH + 1;
	private static final int STOCK_WEST = -3;

	private ShowcaseRunFilmWing() {
	}

	static BlockPos pos(BlockPos at, int north, int y, int west) {
		return at.offset(LINE - west, y, CZ - north);
	}

	private static void put(ServerLevel level, BlockPos at, int north, int y, int west, BlockState state) {
		level.setBlock(pos(at, north, y, west), state, Block.UPDATE_ALL);
	}

	private static BlockState shaft() {
		return axisState(AllBlocks.SHAFT.get(), Axis.Z);
	}

	static void build(ServerLevel level, BlockPos at) {
		kiln(level, at);
		// The line shaft's branch runs over the conveyor, through the kiln, to the crusher
		for (int north = 1; north < CRUSHER - 2; north++)
			put(level, at, north, CY, 0, shaft());
		conveyor(level, at);
		crusher(level, at);
		bunker(level, at);
		feeder(level, at);
	}

	/**
	 * The conveyor, and at its north end a fan that blows a Blaze Burner's fire along it, no faster than the line: the fire burns up
	 * what it cannot smelt, so it must die out before the presses. A Rotation Speed Controller at the foot of a chain drive holds the
	 * belt itself to a walk.
	 */
	private static void conveyor(ServerLevel level, BlockPos at) {
		belt(level, pos(at, BELT_NORTH, BELT_Y, 0), pos(at, 1, BELT_Y, 0), Axis.X);
		for (int north : new int[] {BELT_NORTH - 1, KILN_NORTH + 1, KILN_SOUTH - 1, 2})
			put(level, at, north, 0, 0, AllBlocks.METAL_GIRDER.getDefaultState());

		put(level, at, FAN, BELT_Y + 1, 0, AllBlocks.ENCASED_FAN.getDefaultState()
			.setValue(BlockStateProperties.FACING, Direction.SOUTH));
		put(level, at, BURNER, BELT_Y + 1, 0, AllBlocks.BLAZE_BURNER.getDefaultState()
			.setValue(BlazeBurnerBlock.HEAT_LEVEL, BlazeBurnerBlock.HeatLevel.SMOULDERING));
		// One of the crusher's shafts turns the fan through two chain drives, down and then across
		chain(level, pos(at, FAN, CY - 1, -1), pos(at, FAN, CY, -1), Axis.Z);
		chain(level, pos(at, FAN + 1, CY - 1, -1), pos(at, FAN + 1, CY - 1, 0), Axis.Z);

		// The other goes on north to a chain drive down to the controller
		int down = BELT_NORTH + 2;
		for (int north = FAN; north < down; north++)
			put(level, at, north, CY, 1, shaft());
		chain(level, pos(at, down, 0, 1), pos(at, down, CY, 1), Axis.Z);
		put(level, at, down - 1, 0, 1, shaft());
		put(level, at, BELT_NORTH, 0, 1, AllBlocks.ROTATION_SPEED_CONTROLLER.getDefaultState()
			.setValue(BlockStateProperties.HORIZONTAL_AXIS, Axis.Z));
		if (level.getBlockEntity(pos(at, BELT_NORTH, 0, 1)) instanceof SpeedControllerBlockEntity controller)
			controller.targetSpeed.setValue(BELT_RPM);
		put(level, at, BELT_NORTH, BELT_Y, 1, axisState(AllBlocks.LARGE_COGWHEEL.get(), Axis.X));
	}

	/**
	 * Two crushing wheels on stone bearings. They turn against each other: a pair of cogwheels turns one backwards, a chain drive the
	 * other forwards.
	 */
	private static void crusher(ServerLevel level, BlockPos at) {
		int cogs = CRUSHER - 2;
		BlockState cog = axisState(AllBlocks.COGWHEEL.get(), Axis.Z);
		put(level, at, cogs, CY, 0, cog);
		put(level, at, cogs, CY, 1, cog);
		put(level, at, cogs + 1, CY, 1, shaft());
		chain(level, pos(at, cogs + 1, CY, -1), pos(at, cogs + 1, CY, 0), Axis.Z);
		for (int side : new int[] {-1, 1}) {
			put(level, at, CRUSHER, CY, side, axisState(AllBlocks.CRUSHING_WHEEL.get(), Axis.Z));
			put(level, at, BURNER, CY, side, axisState(AllBlocks.ANDESITE_ENCASED_SHAFT.get(), Axis.Z));
			for (int y = 0; y < CY; y++)
				put(level, at, BURNER, y, side, Blocks.POLISHED_ANDESITE.defaultBlockState());
			put(level, at, BURNER, 0, 2 * side, stairs(Blocks.POLISHED_ANDESITE_STAIRS, side < 0 ? Direction.WEST : Direction.EAST, false));
		}
	}

	/** The timber bunker of ore that hangs in the tower over the wheels. */
	private static void bunker(ServerLevel level, BlockPos at) {
		for (int side : new int[] {-1, 1}) {
			// It hangs from the frame over it, so nothing stands in front of the wheels
			for (int y = STOCK_Y + 1; y < ShowcaseRunFilmRoofs.WING_BEAM; y++)
				put(level, at, CRUSHER, y, 2 * side, Blocks.CHAIN.defaultBlockState());
			Direction in = side < 0 ? Direction.WEST : Direction.EAST;
			for (int north = CRUSHER - 1; north <= CRUSHER + 1; north++) {
				put(level, at, north, STOCK_Y, side, stairs(Blocks.SPRUCE_STAIRS, in, true));
				put(level, at, north, STOCK_Y, 2 * side, Blocks.SPRUCE_SLAB.defaultBlockState());
			}
			for (int north : new int[] {CRUSHER, CRUSHER + side})
				put(level, at, north, STOCK_Y + 1, side, Blocks.RAW_IRON_BLOCK.defaultBlockState());
			put(level, at, CRUSHER + side, STOCK_Y, 0, stairs(Blocks.SPRUCE_STAIRS, side < 0 ? Direction.NORTH : Direction.SOUTH, true));
		}
		put(level, at, CRUSHER, STOCK_Y, 0, Blocks.RAW_IRON_BLOCK.defaultBlockState());
	}

	/**
	 * The ore's barrel over a brass funnel, which a pulse timer opens for an instant at a time and a lever holds shut; the depot the
	 * lump lands on; and the mechanical arm, turned off the fan's drive, that takes it from there to the crushing wheels.
	 */
	private static void feeder(ServerLevel level, BlockPos at) {
		int north = BELT_NORTH;
		put(level, at, FAN + 1, CY, -1, shaft());
		put(level, at, north, CY, -1, axisState(AllBlocks.GEARBOX.get(), Axis.X));
		put(level, at, north, CY - 1, -1, axisState(AllBlocks.COGWHEEL.get(), Axis.Y));
		put(level, at, north, 0, -2, AllBlocks.ANDESITE_CASING.getDefaultState());
		put(level, at, north, 1, -2, AllBlocks.BRASS_CASING.getDefaultState());
		put(level, at, STOCK_NORTH, 0, STOCK_WEST, AllBlocks.ANDESITE_CASING.getDefaultState());
		put(level, at, STOCK_NORTH, 1, STOCK_WEST, AllBlocks.DEPOT.getDefaultState());
		// The lever's and the timer's stands: casings, since the yard's felling takes a leafless log for a dead tree
		for (int y = 0; y < 2; y++)
			for (int beside : new int[] {-1, 1})
				put(level, at, STOCK_NORTH + beside, y, STOCK_WEST, AllBlocks.ANDESITE_CASING.getDefaultState());
		// Partly full: the builder has somewhere to put more
		barrel(level, pos(at, STOCK_NORTH, 3, STOCK_WEST), Direction.UP, Items.RAW_IRON, 6);
		level.setBlock(lever(at), Blocks.LEVER.defaultBlockState()
			.setValue(LeverBlock.FACE, AttachFace.FLOOR)
			.setValue(LeverBlock.FACING, Direction.EAST)
			.setValue(LeverBlock.POWERED, true), Block.UPDATE_ALL);
		BlockPos timer = pos(at, STOCK_NORTH - 1, 2, STOCK_WEST);
		level.setBlock(timer, AllBlocks.PULSE_TIMER.getDefaultState()
			.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH)
			.setValue(BrassDiodeBlock.INVERTED, true), Block.UPDATE_ALL);
		if (BlockEntityBehaviour.get(level, timer, ScrollValueBehaviour.TYPE) instanceof ScrollValueBehaviour every)
			every.setValue(ORE_TICKS);
		BlockPos funnel = pos(at, STOCK_NORTH, 2, STOCK_WEST);
		level.setBlock(funnel, AllBlocks.BRASS_FUNNEL.getDefaultState()
			.setValue(BlockStateProperties.FACING, Direction.DOWN)
			.setValue(FunnelBlock.EXTRACTING, true)
			.setValue(BlockStateProperties.POWERED, true), Block.UPDATE_ALL);
		FilteringBehaviour filter = BlockEntityBehaviour.get(level, funnel, FilteringBehaviour.TYPE);
		if (filter != null) {
			filter.setFilter(new ItemStack(Items.RAW_IRON));
			filter.count = 1;
			filter.upTo = false;
		}
		level.setBlock(arm(at), AllBlocks.MECHANICAL_ARM.getDefaultState(), Block.UPDATE_ALL);
	}

	private static BlockPos arm(BlockPos at) {
		return pos(at, BELT_NORTH, 2, -2);
	}

	private static BlockPos lever(BlockPos at) {
		return pos(at, STOCK_NORTH + 1, 2, STOCK_WEST);
	}

	/**
	 * Starts the ore: the arm is shown its two places, the fire is given a block of coal by hand, which lasts a quarter of an hour,
	 * and the lever is thrown off. The wheels must be turning by then, or the arm finds nothing between them to feed.
	 */
	static void openGate(ServerLevel level, BlockPos at) {
		BlockPos arm = arm(at);
		ListTag points = new ListTag();
		points.add(point("depot", "TAKE", pos(at, STOCK_NORTH, 1, STOCK_WEST).subtract(arm)));
		points.add(point("crushing_wheels", "DEPOSIT", pos(at, CRUSHER, CY, 0).subtract(arm)));
		BlockEntity placed = level.getBlockEntity(arm);
		CompoundTag tag = placed.saveWithoutMetadata(level.registryAccess());
		tag.put("InteractionPoints", points);
		placed.loadWithComponents(tag, level.registryAccess());
		placed.setChanged();
		// Loading a turning block's saved data takes it off its shafts, as far as it knows: without this it stands still
		if (placed instanceof KineticBlockEntity turned)
			turned.attachKinetics();
		BlockPos burner = pos(at, BURNER, BELT_Y + 1, 0);
		BlazeBurnerBlock.tryInsert(level.getBlockState(burner), level, burner, new ItemStack(Items.COAL_BLOCK), false, false, false);
		ShowcaseRunFilmWater.lever(level, lever(at), false);
	}

	/** The fire's heat, what is left of the ore, and what the arm has not yet taken. */
	static String report(ServerLevel level, BlockPos at) {
		return "fire " + level.getBlockState(pos(at, BURNER, BELT_Y + 1, 0))
			.getValue(BlazeBurnerBlock.HEAT_LEVEL) + ", ore " + left(level, pos(at, STOCK_NORTH, 3, STOCK_WEST)) + ", on the depot "
			+ (level.getBlockEntity(pos(at, STOCK_NORTH, 1, STOCK_WEST)) instanceof DepotBlockEntity depot ? depot.getHeldItem()
				.getCount() : -1);
	}

	private static int left(ServerLevel level, BlockPos pos) {
		int left = 0;
		if (level.getBlockEntity(pos) instanceof Container barrel)
			for (int slot = 0; slot < barrel.getContainerSize(); slot++)
				left += barrel.getItem(slot)
					.getCount();
		return left;
	}

	/** One place an arm was told of, as it is saved when a player points it out with the arm in hand. */
	private static CompoundTag point(String type, String mode, BlockPos from) {
		CompoundTag point = new CompoundTag();
		point.putString("Type", "create:" + type);
		point.putString("Mode", mode);
		point.put("Pos", NbtUtils.writeBlockPos(from));
		return point;
	}

	/** A barrel with so many stacks in it, which is all it is given. */
	private static void barrel(ServerLevel level, BlockPos pos, Direction facing, Item item, int stacks) {
		level.setBlock(pos, Blocks.BARREL.defaultBlockState()
			.setValue(BlockStateProperties.FACING, facing), Block.UPDATE_ALL);
		if (level.getBlockEntity(pos) instanceof Container barrel)
			for (int slot = 0; slot < stacks; slot++)
				barrel.setItem(slot, new ItemStack(item, 64));
	}

	/** The kiln the hot iron passes through: a brick tunnel over the conveyor and the shaft, with a glowing door, and a chimney beside it. */
	private static void kiln(ServerLevel level, BlockPos at) {
		int middle = (KILN_NORTH + KILN_SOUTH) / 2;
		for (int north = KILN_SOUTH; north <= KILN_NORTH; north++) {
			for (int side : new int[] {-1, 1}) {
				for (int y = 0; y <= 3; y++)
					put(level, at, north, y, side, (y == 0 ? Blocks.STONE_BRICKS : Blocks.BRICKS).defaultBlockState());
				put(level, at, north, 4, side, stairs(Blocks.BRICK_STAIRS, side < 0 ? Direction.WEST : Direction.EAST, false));
			}
			put(level, at, north, 4, 0, Blocks.BRICKS.defaultBlockState());
			put(level, at, north, 5, 0, Blocks.BRICK_SLAB.defaultBlockState());
		}
		put(level, at, middle, 1, -1, Blocks.BLAST_FURNACE.defaultBlockState()
			.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST)
			.setValue(BlockStateProperties.LIT, true));
		int stack = 3;
		for (int along = -1; along <= 1; along++)
			for (int across = -1; across <= 1; across++) {
				boolean corner = along != 0 && across != 0;
				for (int y = 0; y <= (corner ? 3 : 5); y++)
					put(level, at, middle + along, y, stack + across, (y == 0 ? Blocks.STONE_BRICKS : Blocks.BRICKS).defaultBlockState());
				if (corner)
					put(level, at, middle + along, 4, stack + across, Blocks.BRICK_SLAB.defaultBlockState());
			}
		int top = 22;
		for (int y = 6; y <= top; y++)
			put(level, at, middle, y, stack, (y == top - 2 ? Blocks.TERRACOTTA : Blocks.BRICKS).defaultBlockState());
		for (Direction side : Direction.Plane.HORIZONTAL) {
			BlockPos shoulder = pos(at, middle, 6, stack).relative(side);
			level.setBlock(shoulder, stairs(Blocks.BRICK_STAIRS, side.getOpposite(), false), Block.UPDATE_ALL);
			level.setBlock(shoulder.above(top - 6), stairs(Blocks.BRICK_STAIRS, side.getOpposite(), true), Block.UPDATE_ALL);
		}
		put(level, at, middle, top + 1, stack, Blocks.CAMPFIRE.defaultBlockState()
			.setValue(CampfireBlock.LIT, true)
			.setValue(CampfireBlock.SIGNAL_FIRE, true));
		ShowcaseRunFilmFittings.cowl(level, pos(at, middle, top + 1, stack));
	}
}
