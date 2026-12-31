package com.createengines.client;

import static com.createengines.client.ShowcaseRunGalleryBrush.facing;
import static com.createengines.client.ShowcaseRunGalleryBrush.leaves;
import static com.createengines.client.ShowcaseRunGalleryBrush.log;
import static com.createengines.client.ShowcaseRunGalleryBrush.stair;

import com.createengines.content.CasingPaint;
import com.createengines.content.EngineCasingBlock;
import com.createengines.registry.CECasingBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.decoration.placard.PlacardBlockEntity;

import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** What stands about in more than one of the gallery's places: roofs, lamps, goods, tools and a few animals. Part of {@link ShowcaseRunGallery}. */
final class ShowcaseRunGalleryProps {

	private ShowcaseRunGalleryProps() {
	}

	/** A block by name, of the game or of a mod in the run. */
	static Block block(String name) {
		Block block = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(name));
		if (block == Blocks.AIR)
			throw new IllegalStateException("There is no block " + name);
		return block;
	}

	/** What a roof is laid in: its stairs, the full block under a steep step, the ridge's slab, and the boards along its gables. */
	record Roofing(Block stairs, Block full, Block slab, Block boards) {
	}

	/**
	 * A gabled roof over {@code from} to {@code to} along its ridge at {@code line}. {@code heights} is the height of its slates by how
	 * far they are from the ridge, the ridge first: two blocks a step makes it steep, one shallow.
	 */
	static void roof(ShowcaseRunGalleryBrush brush, boolean alongX, int line, int from, int to, int[] heights, Roofing of) {
		int eaves = heights.length - 1;
		for (int a = from; a <= to; a++) {
			boolean end = a == from || a == to;
			for (int c = -eaves; c <= eaves; c++) {
				int off = Math.abs(c);
				int x = alongX ? a : line + c;
				int z = alongX ? line + c : a;
				Direction in = alongX ? c < 0 ? Direction.SOUTH : Direction.NORTH : c < 0 ? Direction.EAST : Direction.WEST;
				int under = off == eaves ? heights[off] : heights[off + 1] + 1;
				for (int y = under; y < heights[off]; y++)
					brush.set(x, y, z, end ? of.boards() : of.full());
				if (off == 0) {
					brush.slab(x, heights[0], z, of.slab(), false);
					brush.set(x, heights[0] - 1, z, end ? of.boards() : of.full());
				} else
					brush.set(x, heights[off], z, stair(of.stairs(), in, false));
				if (end && off > 0 && brush.free(x, heights[off] - 1, z))
					brush.set(x, heights[off] - 1, z, of.boards());
			}
		}
	}

	/** The wall under a gable, from {@code sill} up to the roof. */
	static void gable(ShowcaseRunGalleryBrush brush, boolean alongX, int line, int along, int half, int sill, int[] heights, Block... wall) {
		for (int c = -half; c <= half; c++)
			for (int y = sill; y < heights[Math.abs(c)]; y++)
				brush.add(alongX ? along : line + c, y, alongX ? line + c : along, wall);
	}

	/** A post with an arm and a lantern hung from it towards {@code arm}. */
	static void lamp(ShowcaseRunGalleryBrush brush, int x, int y, int z, int tall, Block foot, Block fence, Block lantern, Direction arm) {
		brush.set(x, y, z, foot);
		for (int up = 1; up <= tall; up++)
			brush.set(x, y + up, z, fence);
		brush.set(x + arm.getStepX(), y + tall, z + arm.getStepZ(), fence);
		brush.hang(x + arm.getStepX(), y + tall - 1, z + arm.getStepZ(), lantern);
	}

	/** Barrels stacked as somebody would: three on their sides or ends, one over them. */
	static void barrels(ShowcaseRunGalleryBrush brush, int x, int y, int z, Direction out) {
		brush.set(x, y, z, brush.barrel(Direction.UP));
		brush.set(x + 1, y, z, brush.barrel(out));
		brush.set(x, y, z + 1, brush.barrel(out));
		brush.set(x, y + 1, z, brush.barrel(out));
	}

	/** What a mechanic leaves on the corner of a bed: a barrel with a toolbox on it, a crate behind, a lamp and a can. */
	static void kit(ShowcaseRunGalleryBrush brush, int x, int y, int z, String toolbox) {
		brush.set(x, y, z, brush.barrel(Direction.UP));
		brush.set(x, y + 1, z, facing(block("create:" + toolbox + "_toolbox"), Direction.WEST));
		brush.set(x, y, z + 1, brush.barrel(Direction.WEST));
		brush.set(x - 1, y, z, Blocks.LANTERN);
	}

	/**
	 * White lamps over the camera's side of a room, higher than its pictures reach. The shader pack gives every lamp's light its own
	 * colour, and a machine lit by lanterns alone is all one orange.
	 */
	static void keyLights(ShowcaseRunGalleryBrush brush, int y, int[] xs, int[] zs) {
		for (int x : xs)
			for (int z : zs)
				if (brush.free(x, y, z))
					brush.raw(x, y, z, Blocks.SEA_LANTERN.defaultBlockState());
	}

	/**
	 * Unseen light close by a machine, along a line or over a patch of {@code y}. The pack takes how bright lamplight is from the game's
	 * own light and only its colour from the lamps, so this lifts an engine out of the shade in the colour of the lamps about it.
	 */
	static void fillLight(ShowcaseRunGalleryBrush brush, int y, int x0, int x1, int z0, int z1) {
		for (int x = x0; x <= x1; x++)
			for (int z = z0; z <= z1; z++)
				brush.light(x, y, z, 15);
	}

	/** Cans of fuel in a row. */
	static void cans(ShowcaseRunGalleryBrush brush, int x, int y, int z, int count, Direction facing) {
		for (int i = 0; i < count; i++) {
			BlockState can = block("create_engines:jerry_can").defaultBlockState();
			if (can.hasProperty(BlockStateProperties.HORIZONTAL_FACING))
				can = can.setValue(BlockStateProperties.HORIZONTAL_FACING, facing);
			brush.set(x + i, y, z, can);
		}
	}

	/** Logs laid in a stack, their cut ends towards the axis. */
	static void woodpile(ShowcaseRunGalleryBrush brush, int x, int y, int z, int wide, int high, Block log, Axis axis) {
		for (int up = 0; up < high; up++)
			for (int i = up / 2; i < wide - (up + 1) / 2; i++)
				brush.set(axis == Axis.Z ? x + i : x, y + up, axis == Axis.Z ? z : z + i, log(log, axis));
	}

	/** An item on one of Create's placards, on a wall behind it. */
	static void tool(ShowcaseRunGalleryBrush brush, int x, int y, int z, Direction out, String name) {
		Item item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(name));
		if (item == Items.AIR)
			throw new IllegalStateException("There is no item " + name);
		brush.set(x, y, z, AllBlocks.PLACARD.getDefaultState()
			.setValue(BlockStateProperties.ATTACH_FACE, AttachFace.WALL)
			.setValue(BlockStateProperties.HORIZONTAL_FACING, out));
		if (brush.level.getBlockEntity(brush.pos(x, y, z)) instanceof PlacardBlockEntity placard)
			placard.setHeldItem(new ItemStack(item));
	}

	static BlockState casing(Block casing, CasingPaint paint) {
		return casing.defaultBlockState()
			.setValue(EngineCasingBlock.PAINT, paint);
	}

	/** A cabinet of painted steel with drawers, two wide. */
	static void cabinet(ShowcaseRunGalleryBrush brush, int x, int y, int z, boolean alongX, CasingPaint paint) {
		for (int i = 0; i < 2; i++)
			brush.set(alongX ? x + i : x, y, alongX ? z : z + i, casing(CECasingBlocks.ENGINE_LOUVRED_CASING.get(), paint));
	}

	/** A round bush of a leaf, on the ground there. */
	static void bush(ShowcaseRunGalleryBrush brush, int x, int z, double size, Block... leaf) {
		BlockState[] of = new BlockState[leaf.length];
		for (int i = 0; i < leaf.length; i++)
			of[i] = leaves(leaf[i]);
		brush.lump(x, brush.top(x, z) + 0.2, z, size, size * 0.8, size, of);
	}

	static void rock(ShowcaseRunGalleryBrush brush, int x, int z, double size, Block... stone) {
		BlockState[] of = new BlockState[stone.length];
		for (int i = 0; i < stone.length; i++)
			of[i] = stone[i].defaultBlockState();
		brush.lump(x, brush.top(x, z), z, size * 1.2, size * 0.8, size, of);
	}

	/** Smoke from a chimney: a fire out of sight in its top. */
	static void chimneyFire(ShowcaseRunGalleryBrush brush, int x, int y, int z, boolean tall) {
		brush.set(x, y, z, Blocks.CAMPFIRE.defaultBlockState()
			.setValue(CampfireBlock.SIGNAL_FIRE, tall));
		for (Direction side : Direction.Plane.HORIZONTAL)
			if (brush.free(x + side.getStepX(), y, z + side.getStepZ()))
				brush.shutter(x + side.getStepX(), y, z + side.getStepZ(), Blocks.SPRUCE_TRAPDOOR, side);
	}

	/** An animal that stands where it is put. */
	static void animal(ShowcaseRunGalleryBrush brush, EntityType<? extends Mob> type, double x, double y, double z, float yaw) {
		Mob mob = type.create(brush.level);
		mob.moveTo(brush.at.getX() + x, brush.at.getY() + y, brush.at.getZ() + z, yaw, 0);
		mob.setYHeadRot(yaw + 20);
		mob.setYBodyRot(yaw);
		mob.setNoAi(true);
		mob.setSilent(true);
		mob.setPersistenceRequired();
		brush.level.addFreshEntity(mob);
	}

	static void pot(ShowcaseRunGalleryBrush brush, int x, int y, int z, Block pot) {
		brush.set(x, y, z, pot);
	}

	/** A bench of stairs with a sign at either end. */
	static void bench(ShowcaseRunGalleryBrush brush, int x, int y, int z, int wide, boolean alongX, Block stairs, Direction back) {
		for (int i = 0; i < wide; i++)
			brush.set(alongX ? x + i : x, y, alongX ? z : z + i, facing(stairs, back));
	}
}
