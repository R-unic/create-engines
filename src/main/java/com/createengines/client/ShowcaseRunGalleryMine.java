package com.createengines.client;

import static com.createengines.client.ShowcaseRunGalleryBrush.facing;
import static com.createengines.client.ShowcaseRunGalleryBrush.log;
import static com.createengines.client.ShowcaseRunGalleryBrush.stair;
import static com.createengines.client.ShowcaseRunGalleryProps.block;

import com.createengines.client.ShowcaseRun.Fuel;
import com.createengines.client.ShowcaseRun.Kit;
import com.createengines.client.ShowcaseRunGalleryEngines.Plinth;
import com.createengines.content.CasingPaint;
import com.createengines.content.tool.BankBuilderItem.Layout;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.entity.vehicle.MinecartChest;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

/**
 * The blown inline six's place: a cavern the miners have reached, with timbering, a railway, ore in the walls, crystals, and a corner
 * where the lush caves come through. Part of {@link ShowcaseRunGallery}.
 */
final class ShowcaseRunGalleryMine {

	/** The cavern's middle and how far it goes from there. */
	private static final double X = 9;
	private static final double Y = 1;
	private static final double Z = 11;
	private static final double WIDE = 25;
	private static final double HIGH = 15;
	private static final double DEEP = 22;
	private static final int RAILS = 14;

	private ShowcaseRunGalleryMine() {
	}

	/** Solid rock first, whatever caves were there; then the hollow, its floor level where people have worked. */
	static void land(ShowcaseRunGalleryBrush brush) {
		SimplexNoise noise = new SimplexNoise(RandomSource.create(31));
		SimplexNoise vein = new SimplexNoise(RandomSource.create(32));
		for (int x = (int) (X - WIDE - 6); x <= X + WIDE + 6; x++)
			for (int z = (int) (Z - DEEP - 6); z <= Z + DEEP + 6; z++)
				for (int y = -7; y <= HIGH + 6; y++) {
					double rough = 0.13 * noise.getValue(x * 0.09, y * 0.12, z * 0.09) + 0.07 * noise.getValue(x * 0.23, y * 0.27, z * 0.23);
					double off = Math.sqrt(ShowcaseRunGalleryBrush.sq((x - X) / WIDE) + ShowcaseRunGalleryBrush.sq((y - Y) / HIGH) + ShowcaseRunGalleryBrush.sq((z - Z) / DEEP)) + rough;
					double floor = 1.2 * noise.getValue(x * 0.11, z * 0.11) + Math.max(0, off - 0.72) * 9;
					boolean worked = x > -6 && x < 16 && z > -6 && z < 17;
					if (off < 1 && y >= (worked ? 0 : Math.max(0, (int) Math.round(floor)))) {
						put(brush, x, y, z, Blocks.AIR);
						continue;
					}
					double seam = vein.getValue(x * 0.07, y * 0.11, z * 0.07);
					put(brush, x, y, z, y <= 0 && off < 0.95 && seam > 0.35 ? Blocks.GRAVEL : seam > 0.55 ? Blocks.TUFF : seam < -0.6 ? Blocks.DIORITE
						: y > 7 ? Blocks.STONE : brush.random.nextInt(5) == 0 ? Blocks.COBBLED_DEEPSLATE : Blocks.DEEPSLATE);
				}
	}

	private static void put(ShowcaseRunGalleryBrush brush, int x, int y, int z, Block block) {
		brush.level.setBlock(brush.pos(x, y, z), block.defaultBlockState(), Block.UPDATE_CLIENTS);
	}


	static void build(ShowcaseRunGalleryBrush brush, ServerPlayer player) {
		floor(brush);
		ores(brush);
		ShowcaseRunGalleryEngines.banked(brush, player, Layout.INLINE, 6, new Kit(Fuel.GASOLINE, 0, false, 1, true, true, false), Direction.UP, false,
			new Plinth(Blocks.POLISHED_DEEPSLATE, Blocks.DARK_OAK_PLANKS, Blocks.DEEPSLATE_TILES, Blocks.POLISHED_DEEPSLATE,
				Blocks.POLISHED_DEEPSLATE_STAIRS, CasingPaint.YELLOW));
		// Ore brought up to be looked at
		brush.set(12, 1, 2, Blocks.RAW_GOLD_BLOCK);
		brush.set(12, 1, 3, brush.barrel(Direction.UP));
		brush.set(12, 2, 3, Blocks.RAW_COPPER_BLOCK);
		brush.set(11, 1, 2, Blocks.LANTERN);
		timbers(brush);
		railway(brush);
		crystals(brush, 27, 4, 8);
		lush(brush);
		stuff(brush);
		lights(brush);
	}

	/** The first free block over the cavern's floor, or a high number where there is none. */
	private static int floorAt(ShowcaseRunGalleryBrush brush, int x, int z) {
		for (int y = 0; y < 9; y++)
			if (brush.state(x, y, z)
				.isAir())
				return y;
		return 100;
	}

	private static void floor(ShowcaseRunGalleryBrush brush) {
		SimplexNoise noise = new SimplexNoise(RandomSource.create(33));
		for (int x = -6; x <= 16; x++)
			for (int z = -6; z <= 17; z++) {
				double worn = noise.getValue(x * 0.15, z * 0.15) + 0.4 * brush.random.nextDouble();
				if (brush.free(x, 0, z))
					brush.set(x, -1, z, worn > 0.65 ? Blocks.GRAVEL : worn > -0.1 ? Blocks.COBBLED_DEEPSLATE : worn > -0.45 ? Blocks.DEEPSLATE_TILES
						: Blocks.CRACKED_DEEPSLATE_TILES);
			}
	}

	/** Seams of ore where the walls show, and glow lichen here and there. */
	private static void ores(ShowcaseRunGalleryBrush brush) {
		Block[] ores = {Blocks.DEEPSLATE_GOLD_ORE, Blocks.DEEPSLATE_REDSTONE_ORE, Blocks.DEEPSLATE_DIAMOND_ORE, Blocks.DEEPSLATE_COPPER_ORE,
			Blocks.DEEPSLATE_LAPIS_ORE, Blocks.DEEPSLATE_IRON_ORE, Blocks.DEEPSLATE_EMERALD_ORE, block("create:deepslate_zinc_ore")};
		for (int seam = 0; seam < 70; seam++) {
			double turn = brush.random.nextDouble() * Math.PI * 2;
			double up = brush.random.nextDouble() * 0.7;
			BlockPos wall = wall(brush, turn, up);
			if (wall == null)
				continue;
			Block ore = ores[seam % ores.length];
			for (int i = 0; i < 9; i++) {
				BlockPos pos = wall.offset(brush.random.nextInt(3) - 1, brush.random.nextInt(3) - 1, brush.random.nextInt(3) - 1);
				if (!brush.free(pos.getX(), pos.getY(), pos.getZ()))
					put(brush, pos.getX(), pos.getY(), pos.getZ(), ore);
			}
		}
		for (int i = 0; i < 160; i++) {
			BlockPos wall = wall(brush, brush.random.nextDouble() * Math.PI * 2, brush.random.nextDouble() * 0.8);
			if (wall == null)
				continue;
			for (Direction side : Direction.values()) {
				BlockPos free = wall.relative(side);
				if (brush.state(free.getX(), free.getY(), free.getZ())
					.isAir()) {
					brush.raw(free.getX(), free.getY(), free.getZ(), Blocks.GLOW_LICHEN.defaultBlockState()
						.setValue(MultifaceBlock.getFaceProperty(side.getOpposite()), true));
					break;
				}
			}
		}
	}

	/** The first rock out from the middle, {@code turn} round and {@code up} (0 level, 1 straight up); from the corner. */
	private static BlockPos wall(ShowcaseRunGalleryBrush brush, double turn, double up) {
		for (double far = 6; far < 32; far += 0.5) {
			int x = (int) Math.round(X + Math.cos(turn) * far);
			int z = (int) Math.round(Z + Math.sin(turn) * far);
			int y = (int) Math.round(3 + up * far * 0.8);
			if (!brush.free(x, y, z))
				return new BlockPos(x, y, z);
		}
		return null;
	}

	/** Frames of dark oak across the cavern, props with braces and planks over them where the roof wants holding. */
	private static void timbers(ShowcaseRunGalleryBrush brush) {
		for (int x : new int[] {-4, 5, 14, 23})
			frame(brush, x, 9, 18, 9);
		for (int x = -4; x <= 23; x++)
			for (int z : new int[] {9, 18})
				brush.add(x, 9, z, log(Blocks.STRIPPED_DARK_OAK_LOG, Axis.X));
		for (int x = -3; x <= 22; x++)
			for (int z = 10; z <= 17; z++)
				if (brush.random.nextInt(9) > 0 && (x + 4) % 9 > 1)
					brush.add(x, 10, z, Blocks.DARK_OAK_PLANKS, Blocks.DARK_OAK_PLANKS, Blocks.SPRUCE_PLANKS);
	}

	private static void frame(ShowcaseRunGalleryBrush brush, int x, int z0, int z1, int high) {
		for (int z : new int[] {z0, z1}) {
			if (z == z0 && x > -2 && x < 14)
				continue;
			for (int y = 0; y < high; y++)
				if (brush.free(x, y, z))
					brush.set(x, y, z, log(Blocks.STRIPPED_DARK_OAK_LOG, Axis.Y));
			for (Direction side : new Direction[] {Direction.EAST, Direction.WEST})
				brush.add(x + side.getStepX(), high - 1, z, stair(Blocks.DARK_OAK_STAIRS, side.getOpposite(), true));
		}
		for (int z = z0; z <= z1; z++)
			brush.set(x, high, z, log(Blocks.STRIPPED_DARK_OAK_LOG, Axis.Z));
		brush.hang(x, high - 3, z0 + 3, x > 0 && x < 20 ? Blocks.SOUL_LANTERN : Blocks.LANTERN);
		brush.hang(x, high - 2, z1 - 2, Blocks.LANTERN);
	}

	/** A line across the cavern into a heading at either end, with tubs of ore on it. */
	private static void railway(ShowcaseRunGalleryBrush brush) {
		for (int x = -30; x <= 48; x++) {
			for (int z = RAILS - 1; z <= RAILS + 1; z++)
				for (int y = 0; y <= 3; y++)
					if (!brush.free(x, y, z) && (x < -5 || x > 15) && !brush.state(x, y, z)
						.is(Blocks.STRIPPED_DARK_OAK_LOG))
						put(brush, x, y, z, Blocks.AIR);
			brush.set(x, -1, RAILS, x % 2 == 0 ? Blocks.SPRUCE_PLANKS : Blocks.GRAVEL);
			brush.raw(x, 0, RAILS, Blocks.RAIL.defaultBlockState()
				.setValue(RailBlock.SHAPE, RailShape.EAST_WEST));
			if ((x < -14 || x > 32) && Math.floorMod(x, 5) == 0)
				for (int side : new int[] {-1, 1}) {
					for (int y = 0; y < 3; y++)
						brush.set(x, y, RAILS + side, Blocks.DARK_OAK_FENCE);
					brush.set(x, 3, RAILS + side, Blocks.DARK_OAK_PLANKS);
					brush.set(x, 3, RAILS, Blocks.DARK_OAK_PLANKS);
				}
		}
		Block[] loads = {Blocks.RAW_GOLD_BLOCK, Blocks.RAW_COPPER_BLOCK, Blocks.RAW_IRON_BLOCK};
		for (int i = 0; i < loads.length; i++) {
			AbstractMinecart cart = AbstractMinecart.createMinecart(brush.level, brush.at.getX() + 6.5 + i * 1.7, brush.at.getY() + 0.1,
				brush.at.getZ() + RAILS + 0.5, AbstractMinecart.Type.RIDEABLE, net.minecraft.world.item.ItemStack.EMPTY, null);
			cart.setDisplayBlockState(loads[i].defaultBlockState());
			cart.setDisplayOffset(6);
			brush.level.addFreshEntity(cart);
		}
		brush.level.addFreshEntity(new MinecartChest(brush.level, brush.at.getX() + 12.5, brush.at.getY() + 0.1, brush.at.getZ() + RAILS + 0.5));
	}

	/** Amethyst grown out of the far wall in long points. */
	private static void crystals(ShowcaseRunGalleryBrush brush, int x, int y, int z) {
		BlockState[] skin = {Blocks.AMETHYST_BLOCK.defaultBlockState(), Blocks.AMETHYST_BLOCK.defaultBlockState(), Blocks.BUDDING_AMETHYST
			.defaultBlockState(), Blocks.CALCITE.defaultBlockState()};
		for (int i = 0; i < 9; i++) {
			double tilt = -0.9 + brush.random.nextDouble() * 1.1;
			double turn = Math.PI + (brush.random.nextDouble() - 0.5) * 1.9;
			int long_ = 4 + brush.random.nextInt(5);
			double fromY = y - 3 + brush.random.nextInt(6);
			double fromZ = z - 4 + brush.random.nextInt(9);
			for (int out = -2; out < long_; out++)
				brush.lump(x + 2 + Math.cos(turn) * out, fromY + 0.45 * out - tilt * out * 0.3, fromZ + Math.sin(turn) * out, 1.5 - 1.1 * Math.max(0, out)
					/ long_, 1.5 - 1.1 * Math.max(0, out) / long_, 1.5 - 1.1 * Math.max(0, out) / long_, skin);
		}
		for (BlockPos pos : BlockPos.betweenClosed(x - 9, y - 5, z - 9, x + 5, y + 8, z + 9))
			for (Direction side : Direction.values()) {
				BlockPos behind = pos.relative(side.getOpposite());
				if (brush.random.nextInt(5) == 0 && brush.free(pos.getX(), pos.getY(), pos.getZ()) && brush.state(behind.getX(), behind.getY(), behind.getZ())
					.is(Blocks.AMETHYST_BLOCK)) {
					brush.raw(pos.getX(), pos.getY(), pos.getZ(), Blocks.AMETHYST_CLUSTER.defaultBlockState()
						.setValue(BlockStateProperties.FACING, side));
					break;
				}
			}
		brush.light(x - 5, y + 1, z, 11);
		brush.light(x - 4, y + 4, z + 3, 11);
	}

	/** Moss and water in the south-west, under vines of glow berries. */
	private static void lush(ShowcaseRunGalleryBrush brush) {
		for (int x = -14; x <= 12; x++)
			for (int z = 16; z <= 34; z++) {
				int y = floorAt(brush, x, z);
				if (y > 8 || z < 18 && y == 0 || Math.abs(z - RAILS) < 2)
					continue;
				double pool = Math.hypot((x + 1) / 1.5, z - 22);
				if (pool < 3.4) {
					brush.set(x, y - 1, z, Blocks.WATER);
					brush.set(x, y - 2, z, Blocks.CLAY);
					if (brush.random.nextInt(7) == 0)
						brush.raw(x, y, z, Blocks.LILY_PAD.defaultBlockState());
					continue;
				}
				brush.set(x, y - 1, z, Blocks.MOSS_BLOCK);
				int roll = brush.random.nextInt(14);
				if (roll < 4)
					brush.set(x, y, z, Blocks.MOSS_CARPET);
				else if (roll == 4)
					brush.set(x, y, z, Blocks.FLOWERING_AZALEA);
				else if (roll == 5)
					brush.set(x, y, z, Blocks.AZALEA);
				else if (roll < 8)
					brush.plant(x, y, z, Blocks.FERN);
			}
		for (int x = -14; x <= 26; x++)
			for (int z = 11; z <= 32; z++) {
				int y = 9;
				while (y < 20 && brush.free(x, y, z))
					y++;
				boolean plank = brush.state(x, y, z)
					.is(Blocks.DARK_OAK_PLANKS);
				if (y >= 20 || y < 9 || plank)
					continue;
				if (z > 17 && brush.random.nextInt(3) > 0)
					brush.set(x, y, z, Blocks.MOSS_BLOCK);
				if (brush.random.nextInt(z > 17 ? 4 : 11) == 0) {
					int long_ = 2 + brush.random.nextInt(5);
					for (int down = 1; down <= long_ && brush.free(x, y - down, z); down++)
						brush.raw(x, y - down, z, (down == long_ ? Blocks.CAVE_VINES : Blocks.CAVE_VINES_PLANT).defaultBlockState()
							.setValue(BlockStateProperties.BERRIES, brush.random.nextInt(5) < 2));
				}
			}
	}

	private static void stuff(ShowcaseRunGalleryBrush brush) {
		ShowcaseRunGalleryProps.barrels(brush, 15, 0, 1, Direction.WEST);
		brush.set(16, 0, 3, Blocks.CRAFTING_TABLE);
		brush.set(17, 0, 3, Blocks.SMITHING_TABLE);
		brush.set(16, 1, 3, Blocks.LANTERN);
		ShowcaseRunGalleryProps.cans(brush, 4, 0, 11, 3, Direction.NORTH);
		for (int[] heap : new int[][] {{18, 11}, {-5, 1}})
			brush.lump(heap[0], 0, heap[1], 2.2, 1.7, 1.9, Blocks.COBBLED_DEEPSLATE.defaultBlockState(), Blocks.GRAVEL.defaultBlockState(),
				Blocks.DEEPSLATE_GOLD_ORE.defaultBlockState(), Blocks.COBBLED_DEEPSLATE.defaultBlockState());
		for (int y = 0; y < 9; y++)
			brush.add(22, y, 17, facing(Blocks.LADDER, Direction.NORTH));
		ShowcaseRunGalleryProps.woodpile(brush, 15, 0, 6, 3, 2, Blocks.DARK_OAK_LOG, Axis.X);
	}

	/** Lamps on posts about the floor, and the unseen light that a camera needs down here. */
	private static void lights(ShowcaseRunGalleryBrush brush) {
		for (int[] lamp : new int[][] {{-4, 9}, {14, -3}, {19, 5}})
			ShowcaseRunGalleryProps.lamp(brush, lamp[0], 0, lamp[1], 4, Blocks.COBBLED_DEEPSLATE_WALL, Blocks.DARK_OAK_FENCE, Blocks.LANTERN,
				lamp[0] < 5 ? Direction.EAST : Direction.WEST);
		ShowcaseRunGalleryProps.keyLights(brush, 11, new int[] {-3, 1, 5, 9, 13}, new int[] {-5, -2, 1, 4});
		ShowcaseRunGalleryProps.keyLights(brush, 9, new int[] {-6, -2, 2}, new int[] {-7});
		ShowcaseRunGalleryProps.fillLight(brush, 4, 0, 11, 0, 0);
		ShowcaseRunGalleryProps.fillLight(brush, 2, 0, 11, -1, -1);
		ShowcaseRunGalleryProps.fillLight(brush, 4, -3, -3, 0, 8);
		for (int x = -8; x <= 26; x += 5)
			for (int z = -4; z <= 26; z += 5)
				for (int y : new int[] {5, 10})
					brush.light(x, y, z, 12);
	}
}
