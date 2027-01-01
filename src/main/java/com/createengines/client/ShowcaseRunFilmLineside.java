package com.createengines.client;

import static com.createengines.client.ShowcaseRun.set;
import static com.createengines.client.ShowcaseRunFilmRails.RAIL;
import static com.createengines.client.ShowcaseRunFilmRails.SPAN;
import static com.createengines.client.ShowcaseRunFilmRails.WEST_END;
import static com.createengines.client.ShowcaseRunFilmYard.shaped;
import static com.createengines.client.ShowcaseRunFilmYard.stairs;
import static com.createengines.client.ShowcaseRunFilmYard.top;
import static com.createengines.client.ShowcaseRunWorks.axisState;

import com.createengines.registry.CEFluids;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.decoration.girder.GirderBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * What stands beside the film's railway: the telegraph, a signal, lamps on the viaduct, the platelayers' hut and their stacks of
 * sleepers and rail, and the stand that fuels the locomotive. Part of {@link ShowcaseRunFilm}.
 */
final class ShowcaseRunFilmLineside {

	/** The telegraph's posts stand on every second pier of the viaduct, and at the same distance where there is none. */
	private static final int POSTS = 2 * SPAN;
	private static final int POST_Z = RAIL - 3;
	/** Well over the train's roof: arms on a level with it caught the locomotive's sheets as it swayed, and stopped the train dead. */
	private static final int WIRE = 10;
	private static final int TELEGRAPH_EAST = -31;

	private static final int STAND = -35;
	private static final int SIGNAL = -39;
	static final int HUT = -50;

	private ShowcaseRunFilmLineside() {
	}

	static void build(ServerLevel level, BlockPos at) {
		telegraph(level, at);
		lamps(level, at);
		signal(level, at);
		hut(level, at);
		fuelStand(level, at);
		stacks(level, at);
		fence(level, at);
	}

	/** Places a block unless the land is in its way. */
	private static void place(ServerLevel level, BlockPos pos, BlockState state) {
		if (level.getBlockState(pos)
			.canBeReplaced())
			shaped(level, pos, state);
	}

	/** Stone from the ground there is up to under {@code y}, so nothing that stands on a slope hangs over it. */
	private static void footing(ServerLevel level, BlockPos at, int x, int y, int z) {
		for (int down = y - 1; down >= y - 8 && level.getBlockState(at.offset(x, down, z))
			.canBeReplaced(); down--)
			set(level, at, x, down, z, Blocks.STONE_BRICKS.defaultBlockState());
	}

	private static void telegraph(ServerLevel level, BlockPos at) {
		int last = WEST_END;
		for (int x = TELEGRAPH_EAST; x > WEST_END; x--) {
			if (Math.floorMod(x, POSTS) == 1) {
				last = x;
				BlockPos foot = at.offset(x, Math.max(-12, top(level, at, x, POST_Z)), POST_Z);
				place(level, foot, Blocks.COBBLESTONE_WALL.defaultBlockState());
				for (BlockPos pos = foot.above(); pos.getY() < at.getY() + WIRE; pos = pos.above())
					place(level, pos, Blocks.DARK_OAK_FENCE.defaultBlockState());
				for (int side : new int[] {-1, 1, 0})
					place(level, at.offset(x, WIRE, POST_Z + side), Blocks.DARK_OAK_FENCE.defaultBlockState());
				// The two arms were up before the post they hang on
				for (int side : new int[] {-1, 1}) {
					BlockPos arm = at.offset(x, WIRE, POST_Z + side);
					if (level.getBlockState(arm)
						.is(Blocks.DARK_OAK_FENCE))
						shaped(level, arm, Blocks.DARK_OAK_FENCE.defaultBlockState());
				}
			}
		}
		for (int x = TELEGRAPH_EAST; x >= last; x--)
			if (Math.floorMod(x - 1, POSTS) != 0 && x < Math.floorDiv(TELEGRAPH_EAST - 1, POSTS) * POSTS + 1)
				for (int side : new int[] {-1, 1})
					place(level, at.offset(x, WIRE, POST_Z + side), axisState(Blocks.CHAIN, Axis.X));
	}

	/** A lantern on an iron post over every fourth pier. */
	private static void lamps(ServerLevel level, BlockPos at) {
		for (int x = WEST_END; x < TELEGRAPH_EAST; x++) {
			BlockPos parapet = at.offset(x, 0, RAIL + 3);
			if (Math.floorMod(x, 2 * POSTS) != 1 || !level.getBlockState(parapet)
				.is(Blocks.CHISELED_STONE_BRICKS))
				continue;
			for (int y = 1; y <= 2; y++)
				shaped(level, parapet.above(y), Blocks.POLISHED_BLACKSTONE_WALL.defaultBlockState());
			shaped(level, parapet.above(3), Blocks.LANTERN.defaultBlockState());
		}
	}

	/** A signal on an iron post: its red arm with a lamp under it, and a ladder for whoever trims that. */
	private static void signal(ServerLevel level, BlockPos at) {
		int z = RAIL + 3;
		int y = top(level, at, SIGNAL, z);
		footing(level, at, SIGNAL, y, z);
		set(level, at, SIGNAL, y, z, AllBlocks.INDUSTRIAL_IRON_BLOCK.getDefaultState());
		for (int up = 1; up <= 5; up++)
			set(level, at, SIGNAL, y + up, z, AllBlocks.METAL_GIRDER.getDefaultState());
		set(level, at, SIGNAL, y + 6, z, AllBlocks.TRACK_SIGNAL.getDefaultState());
		set(level, at, SIGNAL, y + 5, z + 1, Blocks.MANGROVE_SLAB.defaultBlockState());
		set(level, at, SIGNAL, y + 5, z + 2, Blocks.SMOOTH_QUARTZ_SLAB.defaultBlockState());
		set(level, at, SIGNAL, y + 4, z + 1, Blocks.LANTERN.defaultBlockState()
			.setValue(LanternBlock.HANGING, true));
		for (int up = 1; up <= 5; up++)
			set(level, at, SIGNAL + 1, y + up, z, Blocks.LADDER.defaultBlockState()
				.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
	}

	/** The platelayers' hut: timber and plaster on a stone foot, a stove pipe through a steep roof, and the door towards the line. */
	private static void hut(ServerLevel level, BlockPos at) {
		int north = RAIL + 5;
		int wide = 4;
		int deep = 4;
		int y = 0;
		for (int x : new int[] {HUT, HUT + wide})
			for (int z : new int[] {north, north + deep})
				y = Math.max(y, top(level, at, x, z));
		ShowcaseRunFilmYard.fell(level, at.offset(HUT - 2, -4, north - 2), at.offset(HUT + wide + 2, 20, north + deep + 2));
		for (int x = HUT; x <= HUT + wide; x++)
			for (int z = north; z <= north + deep; z++) {
				boolean edgeX = x == HUT || x == HUT + wide;
				boolean edgeZ = z == north || z == north + deep;
				footing(level, at, x, y, z);
				for (int up = 0; up <= 3; up++) {
					BlockState wall = edgeX && edgeZ ? axisState(ShowcaseRunFilmHall.TIMBER, Axis.Y)
						: edgeX || edgeZ ? (up == 0 ? Blocks.STONE_BRICKS : ShowcaseRunFilmHall.PLASTER).defaultBlockState()
							: up == 0 ? Blocks.SPRUCE_PLANKS.defaultBlockState() : Blocks.AIR.defaultBlockState();
					set(level, at, x, y + up, z, wall);
				}
			}
		int door = HUT + 1;
		for (DoubleBlockHalf half : DoubleBlockHalf.values())
			level.setBlock(at.offset(door, y + (half == DoubleBlockHalf.LOWER ? 1 : 2), north), Blocks.SPRUCE_DOOR.defaultBlockState()
				.setValue(DoorBlock.FACING, Direction.SOUTH)
				.setValue(DoorBlock.HALF, half), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		set(level, at, door, y, north - 1, stairs(Blocks.STONE_BRICK_STAIRS, Direction.SOUTH, false));
		footing(level, at, door, y, north - 1);
		for (int[] pane : new int[][] {{HUT + 3, north}, {HUT + 2, north + deep}, {HUT, north + 2}, {HUT + wide, north + 2}})
			shaped(level, at.offset(pane[0], y + 2, pane[1]), Blocks.GLASS_PANE.defaultBlockState());
		set(level, at, HUT + 2, y + 3, north + 2, Blocks.LIGHT.defaultBlockState()
			.setValue(BlockStateProperties.LEVEL, 12));
		// The ridge runs along the line, and the roof hangs a block over every wall
		int middle = north + deep / 2;
		for (int x = HUT - 1; x <= HUT + wide + 1; x++) {
			boolean end = x < HUT || x > HUT + wide;
			for (int out = 1; out <= 3; out++)
				for (int side : new int[] {-1, 1}) {
					set(level, at, x, y + 6 - out, middle + side * out, stairs(end ? Blocks.SPRUCE_STAIRS : ShowcaseRunFilmRoofs.SLATE_STAIRS, side < 0 ? Direction.SOUTH : Direction.NORTH, false));
					if ((x == HUT || x == HUT + wide) && out < 2)
						set(level, at, x, y + 4, middle + side * out, ShowcaseRunFilmHall.PLASTER.defaultBlockState());
				}
			if (x == HUT || x == HUT + wide)
				for (int up = 4; up <= 5; up++)
					set(level, at, x, y + up, middle, ShowcaseRunFilmHall.PLASTER.defaultBlockState());
			set(level, at, x, y + 6, middle, (end ? Blocks.SPRUCE_SLAB : ShowcaseRunFilmRoofs.SLATE_SLAB).defaultBlockState());
		}
		// The stem's inside shows where a window was cut into it, unless it is put back whole
		for (BlockPos pos : BlockPos.betweenClosed(at.offset(HUT, y, north), at.offset(HUT + wide, y + 5, north + deep)))
			if (level.getBlockState(pos)
				.is(ShowcaseRunFilmHall.PLASTER))
				level.setBlock(pos, ShowcaseRunFilmHall.PLASTER.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		for (int up = 5; up <= 7; up++)
			set(level, at, HUT + 3, y + up, middle + 1, Blocks.BRICK_WALL.defaultBlockState());
		set(level, at, HUT + 3, y + 8, middle + 1, Blocks.CAMPFIRE.defaultBlockState()
			.setValue(CampfireBlock.LIT, true));
		ShowcaseRunFilmFittings.cowl(level, at.offset(HUT + 3, y + 8, middle + 1));
		// A bench and a barrel under the eaves, and tools' worth of clutter
		set(level, at, HUT + 3, y, north - 1, stairs(Blocks.SPRUCE_STAIRS, Direction.SOUTH, false));
		footing(level, at, HUT + 3, y, north - 1);
		set(level, at, HUT + wide, y, north - 1, Blocks.BARREL.defaultBlockState()
			.setValue(BlockStateProperties.FACING, Direction.UP));
		footing(level, at, HUT + wide, y, north - 1);
		set(level, at, HUT + wide, y + 1, north - 1, Blocks.LANTERN.defaultBlockState());
	}

	/** Where the locomotive is fuelled: a tank on a brick pier under a slate cap, with a pipe that reaches out towards the line. */
	private static void fuelStand(ServerLevel level, BlockPos at) {
		int z = RAIL + 5;
		int y = -20;
		for (int x = STAND; x <= STAND + 1; x++)
			for (int across = z; across <= z + 1; across++)
				y = Math.max(y, top(level, at, x, across));
		for (int x = STAND - 1; x <= STAND + 2; x++)
			for (int across = z - 1; across <= z + 2; across++) {
				footing(level, at, x, y, across);
				set(level, at, x, y - 1, across, ((x + across) % 3 == 0 ? Blocks.COBBLESTONE : Blocks.STONE_BRICKS).defaultBlockState());
				for (int up = 0; up <= 8; up++)
					set(level, at, x, y + up, across, Blocks.AIR.defaultBlockState());
			}
		for (int x = STAND; x <= STAND + 1; x++)
			for (int across = z; across <= z + 1; across++) {
				for (int up = 0; up < 3; up++)
					set(level, at, x, y + up, across, (up == 1 ? Blocks.BRICKS : Blocks.STONE_BRICKS).defaultBlockState());
				ShowcaseRunWorks.tank(level, at, x, y + 3, across, 2);
				set(level, at, x, y + 6, across, ShowcaseRunFilmRoofs.SLATE_SLAB.defaultBlockState());
			}
		// A slate cap that hangs a block over on every side, with a timber ledge under the tank to stand on
		for (int x = STAND - 1; x <= STAND + 2; x++)
			for (int across = z - 1; across <= z + 2; across++) {
				boolean outX = x < STAND || x > STAND + 1;
				boolean outZ = across < z || across > z + 1;
				if (!outX && !outZ)
					continue;
				Direction in = outZ ? across < z ? Direction.SOUTH : Direction.NORTH : x < STAND ? Direction.EAST : Direction.WEST;
				set(level, at, x, y + 5, across, stairs(ShowcaseRunFilmRoofs.SLATE_STAIRS, in, false));
				if (outX != outZ)
					set(level, at, x, y + 2, across, stairs(ShowcaseRunFilmHall.BRACE, in, true));
			}
		for (int x : new int[] {STAND - 1, STAND + 2})
			for (int across : new int[] {z - 1, z + 2})
				shaped(level, at.offset(x, y + 5, across), level.getBlockState(at.offset(x, y + 5, across)));
		ShowcaseRunWorks.stockTank(level, at.offset(STAND, y + 3, z), new FluidStack(CEFluids.DIESEL.get()
			.getSource(), 40000));
		ShowcaseRunWorks.pipes(level, at, new int[][] {{STAND, y + 3, z - 1}, {STAND, y + 3, z - 2}, {STAND, y + 2, z - 2}});
		set(level, at, STAND + 2, y, z, Blocks.BARREL.defaultBlockState()
			.setValue(BlockStateProperties.FACING, Direction.UP));
		set(level, at, STAND + 2, y + 1, z, Blocks.LANTERN.defaultBlockState());
	}

	/** Sleepers and rail for the next repair, stacked across the siding from the dock. */
	private static void stacks(ServerLevel level, BlockPos at) {
		int z = RAIL + 5;
		int x = 18;
		int y = Math.max(top(level, at, x, z), top(level, at, x + 3, z + 1));
		for (int along = x; along <= x + 3; along++)
			for (int across = z; across <= z + 1; across++) {
				footing(level, at, along, y, across);
				set(level, at, along, y, across, axisState(Blocks.STRIPPED_DARK_OAK_LOG, Axis.X));
				if (along > x)
					set(level, at, along, y + 1, across, Blocks.DARK_OAK_SLAB.defaultBlockState()
						.setValue(BlockStateProperties.SLAB_TYPE, across == z ? SlabType.DOUBLE : SlabType.BOTTOM));
			}
		for (int along = x - 1; along <= x + 4; along++) {
			footing(level, at, along, y, z + 3);
			set(level, at, along, y, z + 3, AllBlocks.METAL_GIRDER.getDefaultState()
				.setValue(GirderBlock.AXIS, Axis.X)
				.setValue(GirderBlock.X, true)
				.setValue(GirderBlock.Z, false)
				.setValue(GirderBlock.TOP, false)
				.setValue(GirderBlock.BOTTOM, false));
		}
	}

	/** An old post and rail fence between the line and the wood, with rails missing. */
	private static void fence(ServerLevel level, BlockPos at) {
		int z = RAIL + 8;
		for (int x = HUT - 26; x < HUT - 3; x++) {
			if (Math.floorMod(x * 7, 11) == 3)
				continue;
			int y = top(level, at, x, z);
			if (y > -5)
				place(level, at.offset(x, y, z), Blocks.DARK_OAK_FENCE.defaultBlockState());
		}
	}
}
