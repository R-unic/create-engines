package com.createengines.client;

import static com.createengines.client.ShowcaseRun.set;
import static com.createengines.client.ShowcaseRunFilmRails.RAIL;
import static com.createengines.client.ShowcaseRunFilmYard.shaped;
import static com.createengines.client.ShowcaseRunFilmYard.top;

import java.util.ArrayList;
import java.util.List;

import com.createengines.CreateEngines;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.animal.horse.Variant;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;

/**
 * The film's animals: a few in the paddock on the meadow across the railway, and three salmon in the pond. They are the game's own and
 * do as they please inside the fence, which stands higher than anything they can jump from. What the world brought of its own is
 * taken away round the set, or it would wander on to the line and into the crusher. Part of {@link ShowcaseRunFilm}.
 */
final class ShowcaseRunFilmAnimals {

	/** The paddock's fence, west to east and north to south. */
	private static final int WEST = -20;
	private static final int EAST = 0;
	private static final int NORTH = RAIL + 6;
	private static final int SOUTH = RAIL + 16;
	private static final int GATE = -9;
	/** How far round the engine no other animal is left. */
	private static final int ROUND = 110;

	private static final List<Mob> PENNED = new ArrayList<>();
	private static boolean released;
	private static int strays;

	private ShowcaseRunFilmAnimals() {
	}

	/** A post and rail fence that follows the ground, a gate towards the line, hay and a trough. */
	static void paddock(ServerLevel level, BlockPos at) {
		hollow(level, at);
		int[][] ground = new int[EAST - WEST + 3][SOUTH - NORTH + 3];
		for (int x = WEST - 1; x <= EAST + 1; x++)
			for (int z = NORTH - 1; z <= SOUTH + 1; z++)
				ground[x - WEST + 1][z - NORTH + 1] = top(level, at, x, z);
		// Level before the gate on both sides, so that it is as high as it has to be
		int sill = ground[GATE - WEST + 1][1];
		for (int x = GATE - 1; x <= GATE + 1; x++)
			for (int z = NORTH - 1; z <= NORTH + 1; z++) {
				for (int y = ground[x - WEST + 1][z - NORTH + 1]; y < sill; y++)
					set(level, at, x, y, z, Blocks.DIRT.defaultBlockState());
				for (int y = sill; y < sill + 3; y++)
					set(level, at, x, y, z, Blocks.AIR.defaultBlockState());
				set(level, at, x, sill - 1, z, (z < NORTH ? Blocks.COARSE_DIRT : Blocks.GRASS_BLOCK).defaultBlockState());
				ground[x - WEST + 1][z - NORTH + 1] = sill;
			}
		for (int x = WEST; x <= EAST; x++)
			for (int z = NORTH; z <= SOUTH; z++) {
				if (x != WEST && x != EAST && z != NORTH && z != SOUTH || x == GATE && z == NORTH)
					continue;
				int foot = ground[x - WEST + 1][z - NORTH + 1];
				// As high as the highest ground anything could jump from beside it
				int high = foot;
				for (int dx = 0; dx <= 2; dx++)
					for (int dz = 0; dz <= 2; dz++)
						high = Math.max(high, ground[x - WEST + dx][z - NORTH + dz]);
				for (int y = foot; y <= high; y++)
					shaped(level, at.offset(x, y, z), Blocks.SPRUCE_FENCE.defaultBlockState());
			}
		level.setBlock(at.offset(GATE, sill, NORTH), Blocks.SPRUCE_FENCE_GATE.defaultBlockState()
			.setValue(FenceGateBlock.FACING, Direction.NORTH), Block.UPDATE_ALL);
		// In the middle: beside the fence it would be a step over it. The last bale is on the first
		int z = (NORTH + SOUTH) / 2;
		for (int[] bale : new int[][] {{WEST + 5, z}, {WEST + 6, z}, {WEST + 5, z + 1}, {WEST + 5, z}})
			stand(level, at, bale[0], bale[1], Blocks.HAY_BLOCK.defaultBlockState()
				.setValue(BlockStateProperties.AXIS, Direction.Axis.X));
		for (int x = EAST - 6; x <= EAST - 5; x++)
			stand(level, at, x, z - 1, Blocks.WATER_CAULDRON.defaultBlockState()
				.setValue(LayeredCauldronBlock.LEVEL, 3));
	}

	/** Fills the hollow east of the paddock, which is a bare hole of earth in every picture of the train from the meadow. */
	private static void hollow(ServerLevel level, BlockPos at) {
		int rim = top(level, at, EAST, NORTH);
		for (int x = EAST + 1; x <= EAST + 16; x++)
			for (int z = NORTH; z <= SOUTH + 2; z++)
				for (int y = top(level, at, x, z); y < rim; y++)
					set(level, at, x, y, z, (y == rim - 1 ? Blocks.GRASS_BLOCK : Blocks.DIRT).defaultBlockState());
	}

	private static void stand(ServerLevel level, BlockPos at, int x, int z, BlockState state) {
		set(level, at, x, top(level, at, x, z), z, state);
	}

	static void release(ServerLevel level, BlockPos at) {
		int x = (WEST + EAST) / 2;
		int z = (NORTH + SOUTH) / 2;
		pen(level, at, EntityType.COW, x - 2, z - 2);
		pen(level, at, EntityType.COW, x + 2, z + 2);
		if (pen(level, at, EntityType.SHEEP, x + 5, z + 1) instanceof Sheep sheep)
			sheep.setColor(DyeColor.WHITE);
		if (pen(level, at, EntityType.SHEEP, x - 6, z + 3) instanceof Sheep sheep)
			sheep.setColor(DyeColor.BROWN);
		if (pen(level, at, EntityType.HORSE, x + 1, z - 3) instanceof Horse horse)
			horse.setVariant(Variant.CHESTNUT);
		// The pond north of the race
		for (int[] fish : new int[][] {{-30, -12}, {-28, -13}, {-31, -14}})
			join(level, EntityType.SALMON, at.offset(fish[0], 0, fish[1]));
		released = true;
	}

	private static Mob pen(ServerLevel level, BlockPos at, EntityType<? extends Mob> type, int x, int z) {
		Mob mob = join(level, type, at.offset(x, top(level, at, x, z), z));
		if (mob instanceof PathfinderMob walker)
			walker.restrictTo(at.offset((WEST + EAST) / 2, top(level, at, x, z), (NORTH + SOUTH) / 2), 9);
		PENNED.add(mob);
		return mob;
	}

	private static Mob join(ServerLevel level, EntityType<? extends Mob> type, BlockPos pos) {
		Mob mob = type.create(level);
		mob.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, level.getRandom()
			.nextInt(360), 0);
		mob.setPersistenceRequired();
		if (!level.addFreshEntity(mob))
			CreateEngines.LOGGER.error("Film: no {} at {}", type, pos);
		return mob;
	}

	/** Takes away what the world brought itself as its chunks come in, and brings back whoever got over the fence, which nobody should. */
	static void tick(ServerLevel level, BlockPos at) {
		if (!released || level.getGameTime() % 20 != 0)
			return;
		for (Animal animal : level.getEntitiesOfClass(Animal.class, new AABB(at).inflate(ROUND)))
			if (!PENNED.contains(animal) && !(animal instanceof Cat cat && cat.isTame()))
				animal.discard();
		AABB pen = new AABB(at.getX() + WEST, at.getY() - 20, at.getZ() + NORTH, at.getX() + EAST + 1, at.getY() + 20, at.getZ() + SOUTH + 1);
		for (Mob mob : PENNED)
			if (!pen.contains(mob.position())) {
				strays++;
				CreateEngines.LOGGER.error("Film: a {} got out of the paddock, at {}", mob.getType(), mob.blockPosition()
					.subtract(at)
					.toShortString());
				int x = (WEST + EAST) / 2;
				int z = (NORTH + SOUTH) / 2;
				mob.moveTo(at.getX() + x + 0.5, at.getY() + top(level, at, x, z), at.getZ() + z + 0.5);
			}
	}

	static void report() {
		CreateEngines.LOGGER.info("Film animals: {} in the paddock, {} got out", PENNED.size(), strays);
	}
}
