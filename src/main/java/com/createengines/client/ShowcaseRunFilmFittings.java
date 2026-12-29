package com.createengines.client;

import static com.createengines.client.ShowcaseRun.CZ;
import static com.createengines.client.ShowcaseRunFilmTrain.slab;
import static com.createengines.client.ShowcaseRunFilmYard.stairs;
import static com.createengines.client.ShowcaseRunFilmYard.top;
import static com.createengines.client.ShowcaseRunWorks.axisState;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.decoration.placard.PlacardBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BellAttachType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * What makes the film's buildings look lived in: a small roof over the mill's west and north windows with lanterns under it, shutters
 * and flower boxes, ivy, a hoist over the wheel, lightning rods, copper cowls on the chimneys, a works bell, and in the shop the
 * tools on its wall, a job sheet and a sign. Part of {@link ShowcaseRunFilm}.
 */
final class ShowcaseRunFilmFittings {

	/** Outside the hall's west wall, the wing's, and the wing's north end. */
	private static final int HALL_WEST = -24;
	private static final int WING_WEST = -22;
	private static final int WING_NORTH = -16;
	/** The height of the small roof, over the windows' upper rail. */
	private static final int PENT = 7;

	private ShowcaseRunFilmFittings() {
	}

	static void build(ServerLevel level, BlockPos at) {
		if (!ShowcaseRunFilm.hall)
			return;
		west(level, at);
		north(level, at);
		hoist(level, at);
		for (int[] rod : new int[][] {{HALL_WEST, 15, CZ}, {-16, 18, -12}, {-16, 18, -4}, {1, 9, -14}, {16, 9, -14}})
			place(level, at.offset(rod[0], rod[1], rod[2]), Blocks.LIGHTNING_ROD.defaultBlockState());
		// The works bell, on the hall's post towards the yard
		place(level, at.offset(-4, 3, -1), Blocks.BELL.defaultBlockState()
			.setValue(BellBlock.FACING, Direction.SOUTH)
			.setValue(BellBlock.ATTACHMENT, BellAttachType.SINGLE_WALL));
		shop(level, at);
		gate(level, at);
	}

	private static void place(ServerLevel level, BlockPos pos, BlockState state) {
		if (level.getBlockState(pos)
			.canBeReplaced())
			level.setBlock(pos, state, Block.UPDATE_ALL);
	}

	/** Copper plates on edge round a chimney's fire, so that its smoke is seen and its logs are not. */
	static void cowl(ServerLevel level, BlockPos fire) {
		for (Direction side : Direction.Plane.HORIZONTAL)
			level.setBlock(fire.relative(side), Blocks.WAXED_EXPOSED_COPPER_TRAPDOOR.defaultBlockState()
				.setValue(TrapDoorBlock.FACING, side)
				.setValue(TrapDoorBlock.OPEN, true), Block.UPDATE_ALL);
	}

	private static BlockState copper(RandomSource random, SlabType type) {
		return slab(random.nextInt(4) == 0 ? Blocks.WAXED_WEATHERED_CUT_COPPER_SLAB : Blocks.WAXED_OXIDIZED_CUT_COPPER_SLAB, type);
	}

	/** Two rows of copper along a wall: {@code foot} is the wall's outer side, {@code out} away from it. */
	private static void pent(ServerLevel level, BlockPos foot, Direction out, RandomSource random) {
		place(level, foot.above(PENT), copper(random, SlabType.TOP));
		place(level, foot.relative(out)
			.above(PENT), copper(random, SlabType.BOTTOM));
	}

	/** A bracket under the small roof, and a lantern at its end. */
	private static void bracket(ServerLevel level, BlockPos foot, Direction out, boolean lit) {
		place(level, foot.above(PENT - 1), stairs(Blocks.SPRUCE_STAIRS, out.getOpposite(), true));
		if (lit)
			place(level, foot.relative(out)
				.above(PENT - 1), Blocks.LANTERN.defaultBlockState()
					.setValue(LanternBlock.HANGING, true));
	}

	/** Shutters folded back on a post between two windows. */
	private static void shutter(ServerLevel level, BlockPos foot, Direction out) {
		for (int y = 3; y <= 5; y++)
			place(level, foot.above(y), Blocks.DARK_OAK_TRAPDOOR.defaultBlockState()
				.setValue(TrapDoorBlock.FACING, out)
				.setValue(TrapDoorBlock.OPEN, true));
	}

	/** A shelf under a window with a pot on it. */
	private static void sill(ServerLevel level, BlockPos foot, Block pot) {
		place(level, foot.above(2), slab(Blocks.SPRUCE_SLAB, SlabType.TOP));
		place(level, foot.above(3), pot.defaultBlockState());
	}

	/** Ivy up a wall as far as there is wall behind it. */
	private static void ivy(ServerLevel level, BlockPos foot, Direction wall, int high) {
		for (int y = 0; y < high; y++) {
			BlockPos pos = foot.above(y);
			if (level.getBlockState(pos.relative(wall))
				.isFaceSturdy(level, pos.relative(wall), wall.getOpposite()))
				place(level, pos, Blocks.VINE.defaultBlockState()
					.setValue(VineBlock.getPropertyForFace(wall), true));
		}
	}

	/** The two walls over the race: the hall's end with the wheel in front of it, and the wing's side. */
	private static void west(ServerLevel level, BlockPos at) {
		RandomSource random = RandomSource.create(14);
		Block[] pots = {Blocks.POTTED_CORNFLOWER, Blocks.POTTED_OXEYE_DAISY, Blocks.POTTED_FERN, Blocks.POTTED_ALLIUM};
		for (int z = CZ - 6; z <= CZ + 6; z++)
			pent(level, at.offset(HALL_WEST, 0, z), Direction.WEST, random);
		for (int c : new int[] {-5, -2, 2, 5}) {
			BlockPos foot = at.offset(HALL_WEST, 0, CZ + c);
			bracket(level, foot, Direction.WEST, Math.abs(c) == 5);
			shutter(level, foot, Direction.WEST);
		}
		for (int c : new int[] {-4, -3, 3, 4})
			sill(level, at.offset(HALL_WEST, 0, CZ + c), pots[Math.floorMod(c, pots.length)]);

		for (int z = WING_NORTH + 1; z < 0; z++) {
			BlockPos foot = at.offset(WING_WEST, 0, z);
			pent(level, foot, Direction.WEST, random);
			if (Math.floorMod(z, 3) == 1) {
				// The sluice's own lantern hangs further on
				bracket(level, foot, Direction.WEST, z == -11);
				if (z > WING_NORTH + 2)
					shutter(level, foot, Direction.WEST);
			} else if (z > -11)
				sill(level, foot, pots[Math.floorMod(z, pots.length)]);
		}
		int[] ivy = {9, 7, 3, 2};
		for (int i = 0; i < ivy.length; i++)
			ivy(level, at.offset(WING_WEST, 0, WING_NORTH + 2 + i), Direction.EAST, ivy[i]);
	}

	/** Over the door the ore comes in by. */
	private static void north(ServerLevel level, BlockPos at) {
		RandomSource random = RandomSource.create(15);
		for (int x = -22; x <= -10; x++)
			pent(level, at.offset(x, 0, WING_NORTH), Direction.NORTH, random);
		for (int x : new int[] {-21, -18, -14, -11})
			bracket(level, at.offset(x, 0, WING_NORTH), Direction.NORTH, x == -18 || x == -14);
		ivy(level, at.offset(-21, 0, WING_NORTH), Direction.SOUTH, 6);
		ivy(level, at.offset(-20, 0, WING_NORTH), Direction.SOUTH, 3);
	}

	/** A beam out of the hall's gable with a block and chain, to lift the wheel by. */
	private static void hoist(ServerLevel level, BlockPos at) {
		int end = HALL_WEST - 2;
		for (int x = end; x <= HALL_WEST; x++)
			place(level, at.offset(x, 12, CZ), axisState(Blocks.STRIPPED_SPRUCE_LOG, Axis.X));
		place(level, at.offset(end, 11, CZ), Blocks.GRINDSTONE.defaultBlockState()
			.setValue(BlockStateProperties.ATTACH_FACE, AttachFace.CEILING)
			.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
		for (int y = 10; y >= 8; y--)
			place(level, at.offset(end, y, CZ), Blocks.CHAIN.defaultBlockState());
	}

	/** Tools on the back wall's posts, the job sheet by the designer, ivy on the west end, and the sign over the door. */
	private static void shop(ServerLevel level, BlockPos at) {
		String[][] tools = {{"create:wrench", "create_engines:timing_tool"}, {"create_engines:piston", "create_engines:spark_plug"},
			{"create:goggles", "create_engines:bank_builder"}};
		for (int i = 0; i < tools.length; i++)
			for (int up = 0; up < 2; up++)
				tool(level, at.offset(6 + 4 * i, 3 + up, -17), tools[i][up]);
		place(level, at.offset(4, 3, -14), AllBlocks.CLIPBOARD.getDefaultState()
			.setValue(BlockStateProperties.ATTACH_FACE, AttachFace.WALL)
			.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
		ivy(level, at.offset(2, 0, -17), Direction.EAST, 5);
		ivy(level, at.offset(2, 0, -16), Direction.EAST, 3);
		ivy(level, at.offset(2, 0, -14), Direction.EAST, 4);
		sign(level, at.offset(8, 5, -10), "Engines", "built and", "mended");
	}

	/** An item on one of Create's placards, on the wall behind it. */
	private static void tool(ServerLevel level, BlockPos pos, String name) {
		Item item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(name));
		if (item == Items.AIR)
			throw new IllegalStateException("There is no item " + name);
		place(level, pos, AllBlocks.PLACARD.getDefaultState()
			.setValue(BlockStateProperties.ATTACH_FACE, AttachFace.WALL)
			.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
		if (level.getBlockEntity(pos) instanceof PlacardBlockEntity placard)
			placard.setHeldItem(new ItemStack(item));
	}

	/** A board on two chains under a beam, read from the south. */
	private static void sign(ServerLevel level, BlockPos pos, String... lines) {
		place(level, pos, Blocks.SPRUCE_HANGING_SIGN.defaultBlockState());
		if (level.getBlockEntity(pos) instanceof SignBlockEntity sign)
			sign.updateText(text -> {
				for (int i = 0; i < lines.length; i++)
					text = text.setMessage(i, Component.literal(lines[i]));
				return text;
			}, true);
	}

	/** A lantern on either post of the paddock's gate. */
	private static void gate(ServerLevel level, BlockPos at) {
		for (int side : new int[] {-1, 1}) {
			int x = ShowcaseRunFilmAnimals.GATE + side;
			place(level, at.offset(x, top(level, at, x, ShowcaseRunFilmAnimals.NORTH), ShowcaseRunFilmAnimals.NORTH), Blocks.LANTERN.defaultBlockState());
		}
	}
}
