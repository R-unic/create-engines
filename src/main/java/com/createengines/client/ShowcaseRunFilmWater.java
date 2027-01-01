package com.createengines.client;

import static com.createengines.client.ShowcaseRun.CY;
import static com.createengines.client.ShowcaseRun.CZ;
import static com.createengines.client.ShowcaseRun.axisX;
import static com.createengines.client.ShowcaseRun.set;
import static com.createengines.client.ShowcaseRunFilmRails.RAIL;
import static com.createengines.client.ShowcaseRunWorks.axisState;

import com.createengines.CreateEngines;
import com.createengines.content.starter.StarterBlock;
import com.createengines.registry.CEBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.decoration.girder.GirderBlock;
import com.simibubi.create.content.kinetics.speedController.SpeedControllerBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

/**
 * The film's water: a mill pond behind a bank, a stone race past the hall's west end under a wheel two blocks wide, and the stream
 * that runs on under the railway to a pool in the meadow. The wheel is what starts the hero. Real water turns it, a Rotation Speed
 * Controller gears it up, and a shaft under the floor carries it to the engine's starter and its fuel pump. Part of {@link ShowcaseRunFilm}.
 */
final class ShowcaseRunFilmWater {

	/** The race's two columns of water, and the wheel over them. */
	private static final int RACE = -26;
	private static final int WIDE = 2;
	private static final int AXLE = 1;
	/** Where the race leaves the pond, falls to the wheel, and drops twice more. Flowing water carries seven blocks on the flat. */
	private static final int SLUICE = -7;
	private static final int FALL = 3;
	private static final int STEP = 10;
	private static final int LAST_STEP = 17;
	private static final int POOL = 24;
	private static final BlockPos POND = new BlockPos(-29, 0, -12);
	static final BlockPos LOW_POND = new BlockPos(RACE - 2, 0, POOL + 6);
	/** The height of the water in it. */
	static final int LOW_WATER = -3;
	/** How far a pond's bank reaches past its water. */
	private static final int BANK = 5;
	/** The speed the wheel's four a minute is geared up to. Its sign is the way the starter turns the crank. */
	private static final int STARTER_RPM = -64;
	private static final int GEARING = -21;
	/** How deep the shaft to the starter runs, and the line it runs on. */
	private static final int UNDER = -2;
	private static final int UNDER_Z = CZ - 2;

	/** Nothing of the mill's hangs lower than this over the race. */
	private static final int UNDER_EAVES = 5;

	private ShowcaseRunFilmWater() {
	}

	/** Fells what stands where the water will be. */
	static void fell(ServerLevel level, BlockPos at) {
		for (BlockPos pond : new BlockPos[] {POND, LOW_POND})
			ShowcaseRunFilmYard.fell(level, at.offset(pond)
				.offset(-7 - BANK, -5, -7 - BANK), at.offset(pond)
					.offset(7 + BANK, 34, 7 + BANK));
		ShowcaseRunFilmYard.fell(level, at.offset(RACE - 5, -4, SLUICE), at.offset(RACE + WIDE + 5, 34, POOL));
	}

	static void build(ServerLevel level, BlockPos at) {
		pond(level, at, POND.getX(), POND.getZ(), 5, 6, 0);
		pond(level, at, LOW_POND.getX(), LOW_POND.getZ(), 7, 6.5, LOW_WATER);
		race(level, at);
		sluice(level, at);
		bridge(level, at);
		wheel(level, at);
	}

	private static BlockState stone(RandomSource random) {
		int roll = random.nextInt(10);
		return (roll < 5 ? Blocks.STONE_BRICKS : roll < 7 ? Blocks.MOSSY_STONE_BRICKS : roll < 8 ? Blocks.CRACKED_STONE_BRICKS
			: roll < 9 ? Blocks.COBBLESTONE : Blocks.ANDESITE).defaultBlockState();
	}

	/** A round of still water whose top is at {@code surface}, with a bank that holds it where the ground is lower. */
	private static void pond(ServerLevel level, BlockPos at, int x0, int z0, double wide, double deep, int surface) {
		RandomSource random = RandomSource.create(x0 * 31L + z0);
		SimplexNoise noise = new SimplexNoise(RandomSource.create(12));
		int reach = (int) Math.max(wide, deep) + BANK;
		for (int x = x0 - reach; x <= x0 + reach; x++)
			for (int z = z0 - reach; z <= z0 + reach; z++) {
				double r = Math.hypot((x - x0) / wide, (z - z0) / deep) + 0.16 * noise.getValue(x * 0.21, z * 0.21);
				// The mill's own ground is not the pond's
				if (r > 1.75 || x > RACE + WIDE)
					continue;
				int natural = ShowcaseRunFilmYard.top(level, at, x, z);
				if (r < 1) {
					for (int y = Math.max(natural, surface + 6); y > surface; y--)
						set(level, at, x, y, z, Blocks.AIR.defaultBlockState());
					int depth = r < 0.8 ? 2 : 1;
					set(level, at, x, surface - depth, z, (random.nextInt(3) == 0 ? Blocks.CLAY : random.nextBoolean() ? Blocks.GRAVEL : Blocks.DIRT)
						.defaultBlockState());
					set(level, at, x, surface - depth - 1, z, Blocks.DIRT.defaultBlockState());
					for (int y = surface - depth + 1; y <= surface; y++)
						set(level, at, x, y, z, Blocks.WATER.defaultBlockState());
					if (r > 0.55 && random.nextInt(7) == 0)
						set(level, at, x, surface + 1, z, Blocks.LILY_PAD.defaultBlockState());
					continue;
				}
				// The bank stands level with the water, then eases to the ground there was
				double ease = Math.max(0, Math.min(1, (r - 1.35) / 0.4));
				int top = (int) Math.round(surface + 1 + (natural - surface - 1) * ease);
				for (int y = Math.max(natural, top) + 2; y >= top; y--)
					set(level, at, x, y, z, Blocks.AIR.defaultBlockState());
				for (int y = Math.min(natural, top) - 2; y < top - 1; y++)
					set(level, at, x, y, z, Blocks.DIRT.defaultBlockState());
				int roll = random.nextInt(9);
				set(level, at, x, top - 1, z, (r < 1.2 && roll < 2 ? Blocks.MOSSY_COBBLESTONE : r < 1.3 && roll == 2 ? Blocks.MOSS_BLOCK : Blocks.GRASS_BLOCK)
					.defaultBlockState());
				if (roll == 3 && r < 1.12)
					for (int y = 0; y < 2 + random.nextInt(2); y++)
						set(level, at, x, top + y, z, Blocks.SUGAR_CANE.defaultBlockState());
				else if (roll > 5)
					set(level, at, x, top, z, (roll == 6 ? Blocks.FERN : roll == 7 ? Blocks.SHORT_GRASS : random.nextInt(3) == 0 ? Blocks.BLUE_ORCHID
						: Blocks.SHORT_GRASS).defaultBlockState());
			}
	}

	/** The height of the water in the race at a line, by the drops it has passed. */
	private static int surface(int z) {
		return z < FALL ? 0 : z < STEP ? -1 : z < LAST_STEP ? -2 : -3;
	}

	/**
	 * The race from the pond to the pool: stone beside the mill, an earth cutting past the railway. Only the water above the fall is
	 * laid; from there it runs by itself.
	 */
	private static void race(ServerLevel level, BlockPos at) {
		RandomSource random = RandomSource.create(77);
		int rough = RAIL + 4;
		for (int z = SLUICE; z < POOL + 1; z++) {
			int water = surface(z);
			int floor = water - 1;
			for (int x = RACE - 1; x <= RACE + WIDE; x++) {
				boolean bank = x < RACE || x >= RACE + WIDE;
				int natural = ShowcaseRunFilmYard.top(level, at, x, z);
				// Beside the mill that is its roof, which hangs over the race and stays
				if (z < rough)
					natural = Math.min(natural, UNDER_EAVES);
				int head = bank ? z < FALL ? 0 : -1 : water;
				if (bank && z >= rough)
					head = Math.min(natural - 1, water + 1);
				for (int y = Math.max(natural, 1) + 1; y > (bank ? head : water - 1); y--)
					set(level, at, x, y, z, Blocks.AIR.defaultBlockState());
				BlockState side = z >= rough ? Blocks.GRASS_BLOCK.defaultBlockState() : stone(random);
				if (bank)
					for (int y = floor - 1; y <= head; y++)
						set(level, at, x, y, z, y < head && z >= rough ? Blocks.DIRT.defaultBlockState() : side);
				else {
					set(level, at, x, floor, z, z >= rough ? Blocks.GRAVEL.defaultBlockState() : stone(random));
					set(level, at, x, floor - 1, z, Blocks.DIRT.defaultBlockState());
					if (z < FALL)
						set(level, at, x, water, z, Blocks.WATER.defaultBlockState());
				}
			}
			// The cutting's sides lie back a block for each block up
			for (int out = 1; z >= rough && out <= 3; out++)
				for (int x : new int[] {RACE - 1 - out, RACE + WIDE + out}) {
					int natural = ShowcaseRunFilmYard.top(level, at, x, z);
					int top = Math.min(natural, water + 2 + out);
					for (int y = natural + 1; y >= top; y--)
						set(level, at, x, y, z, Blocks.AIR.defaultBlockState());
					if (top < natural)
						set(level, at, x, top - 1, z, Blocks.GRASS_BLOCK.defaultBlockState());
					if (random.nextInt(3) == 0)
						set(level, at, x, top, z, Blocks.SHORT_GRASS.defaultBlockState());
				}
		}
		// A plank over the race for whoever greases the wheel's far bearing
		for (int x = RACE - 1; x <= RACE + WIDE; x++)
			set(level, at, x, 0, STEP - 1, Blocks.SPRUCE_SLAB.defaultBlockState());
	}

	/** A timber gate frame over the race's head, its board drawn up. */
	private static void sluice(ServerLevel level, BlockPos at) {
		int z = SLUICE + 3;
		for (int x : new int[] {RACE - 1, RACE + WIDE})
			for (int y = 1; y <= 4; y++)
				set(level, at, x, y, z, axisState(ShowcaseRunFilmHall.TIMBER, Axis.Y));
		for (int x = RACE - 1; x <= RACE + WIDE; x++)
			set(level, at, x, 5, z, axisX(ShowcaseRunFilmHall.TIMBER.defaultBlockState()));
		for (int x = RACE; x < RACE + WIDE; x++) {
			for (int y = 2; y <= 3; y++)
				set(level, at, x, y, z, Blocks.SPRUCE_TRAPDOOR.defaultBlockState()
					.setValue(TrapDoorBlock.FACING, Direction.NORTH)
					.setValue(TrapDoorBlock.OPEN, true));
			set(level, at, x, 4, z, Blocks.CHAIN.defaultBlockState());
			// A walk along the gate
			set(level, at, x, 1, z + 1, Blocks.SPRUCE_SLAB.defaultBlockState());
		}
		for (int x : new int[] {RACE - 1, RACE + WIDE})
			set(level, at, x, 1, z + 1, Blocks.SPRUCE_SLAB.defaultBlockState());
		set(level, at, RACE + WIDE, 6, z, Blocks.LANTERN.defaultBlockState());
	}

	/** Where the railway crosses the race: iron side beams and a timber deck between two stone abutments. */
	private static void bridge(ServerLevel level, BlockPos at) {
		RandomSource random = RandomSource.create(5);
		BlockState beam = AllBlocks.METAL_GIRDER.get()
			.defaultBlockState()
			.setValue(GirderBlock.AXIS, Axis.X)
			.setValue(GirderBlock.X, true)
			.setValue(GirderBlock.Z, false)
			.setValue(GirderBlock.TOP, false)
			.setValue(GirderBlock.BOTTOM, false);
		for (int z = RAIL - 3; z <= RAIL + 3; z++) {
			for (int x : new int[] {RACE - 2, RACE - 1, RACE + WIDE, RACE + WIDE + 1})
				for (int y = -5; y <= -1; y++)
					set(level, at, x, y, z, stone(random));
			boolean side = Math.abs(z - RAIL) == 2;
			if (Math.abs(z - RAIL) <= 2)
				for (int x = RACE - 1; x <= RACE + WIDE; x++)
					set(level, at, x, -1, z, side ? beam : Blocks.DARK_OAK_PLANKS.defaultBlockState());
			else
				for (int x : new int[] {RACE - 1, RACE + WIDE})
					set(level, at, x, 0, z, Blocks.STONE_BRICK_WALL.defaultBlockState());
		}
	}

	/** The wheel on its axle, the controller that gears it up, and the shaft from there down and under the floor to the starter and the fuel pump. */
	private static void wheel(ServerLevel level, BlockPos at) {
		for (int x = RACE; x < RACE + WIDE; x++)
			set(level, at, x, AXLE, CZ, axisX(AllBlocks.LARGE_WATER_WHEEL.getDefaultState()));
		// The far bearing stands on a stone pier, the near one in the wall
		for (int y = 0; y < AXLE; y++)
			set(level, at, RACE - 1, y, CZ, Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
		set(level, at, RACE - 1, AXLE, CZ, axisX(AllBlocks.ANDESITE_ENCASED_SHAFT.getDefaultState()));
		for (int x = RACE + WIDE; x < GEARING; x++)
			set(level, at, x, AXLE, CZ, axisX(AllBlocks.SHAFT.getDefaultState()));

		set(level, at, GEARING, AXLE - 1, CZ, AllBlocks.INDUSTRIAL_IRON_BLOCK.getDefaultState());
		set(level, at, GEARING, AXLE, CZ, AllBlocks.ROTATION_SPEED_CONTROLLER.getDefaultState()
			.setValue(BlockStateProperties.HORIZONTAL_AXIS, Axis.X));
		if (level.getBlockEntity(at.offset(GEARING, AXLE, CZ)) instanceof SpeedControllerBlockEntity controller)
			controller.targetSpeed.setValue(STARTER_RPM);
		set(level, at, GEARING, AXLE + 1, CZ, axisState(AllBlocks.LARGE_COGWHEEL.get(), Axis.Z));
		for (int z = CZ - 1; z > UNDER_Z; z--)
			set(level, at, GEARING, AXLE + 1, z, axisState(AllBlocks.SHAFT.get(), Axis.Z));
		gearbox(level, at, GEARING, AXLE + 1, UNDER_Z, Axis.X);
		for (int y = AXLE; y > UNDER; y--)
			set(level, at, GEARING, y, UNDER_Z, axisState(AllBlocks.SHAFT.get(), Axis.Y));
		gearbox(level, at, GEARING, UNDER, UNDER_Z, Axis.Z);
		for (int x = GEARING + 1; x < 1; x++)
			set(level, at, x, UNDER, UNDER_Z, axisX(AllBlocks.SHAFT.getDefaultState()));
		gearbox(level, at, 1, UNDER, UNDER_Z, Axis.Y);
		for (int z = UNDER_Z + 1; z < CZ; z++)
			set(level, at, 1, UNDER, z, axisState(AllBlocks.SHAFT.get(), Axis.Z));
		gearbox(level, at, 1, UNDER, CZ, Axis.X);
		// The same shaft runs on under the plinth to the fuel tank's pump
		int pump = CZ + 4;
		for (int z = CZ + 1; z < pump; z++)
			set(level, at, 1, UNDER, z, axisState(AllBlocks.SHAFT.get(), Axis.Z));
		gearbox(level, at, 1, UNDER, pump, Axis.X);
		for (int y = UNDER + 1; y < ShowcaseRunFilmHero.PUMP; y++)
			set(level, at, 1, y, pump, axisState(y == 0 ? AllBlocks.BRASS_ENCASED_SHAFT.get() : AllBlocks.SHAFT.get(), Axis.Y));
		for (int y = UNDER + 1; y < CY - 1; y++)
			set(level, at, 1, y, CZ, axisState(AllBlocks.SHAFT.get(), Axis.Y));
		set(level, at, 1, CY - 1, CZ, CEBlocks.HEAVY_STARTER.getDefaultState()
			.setValue(StarterBlock.FACING, Direction.UP));
		set(level, at, 0, CY - 1, CZ, Blocks.LEVER.defaultBlockState()
			.setValue(LeverBlock.FACE, AttachFace.WALL)
			.setValue(LeverBlock.FACING, Direction.WEST));
	}

	/** A gearbox turns shafts on the four faces its own axis does not run through. */
	static void gearbox(ServerLevel level, BlockPos at, int x, int y, int z, Axis axis) {
		set(level, at, x, y, z, axisState(AllBlocks.GEARBOX.get(), axis));
	}

	/** Throws the lever that engages the hero's starter, or lets it go. */
	static void starter(ServerLevel level, BlockPos at, boolean on) {
		lever(level, at.offset(0, CY - 1, CZ), on);
	}

	/** Throws a lever the way a hand does. */
	static void lever(ServerLevel level, BlockPos pos, boolean on) {
		BlockState state = level.getBlockState(pos);
		if (!(state.getBlock() instanceof LeverBlock lever)) {
			CreateEngines.LOGGER.error("Film: there is no lever at {}, but {}", pos, state);
			return;
		}
		if (state.getValue(LeverBlock.POWERED) != on)
			lever.pull(state, level, pos, null);
	}

	/** The wheel's speed and what reaches the starter, for the log. */
	static String report(ServerLevel level, BlockPos at) {
		return "wheel " + ShowcaseRunFilmWorks.speed(level, at.offset(RACE, AXLE, CZ)) + ", starter "
			+ ShowcaseRunFilmWorks.speed(level, at.offset(1, CY - 1, CZ));
	}
}
