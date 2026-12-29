package com.createengines.client;

import static com.createengines.client.ShowcaseRun.CY;
import static com.createengines.client.ShowcaseRun.set;
import static com.createengines.client.ShowcaseRunFilmHero.red;
import static com.createengines.client.ShowcaseRunFilmRails.RAIL;
import static com.createengines.client.ShowcaseRunFilmYard.shaped;
import static com.createengines.client.ShowcaseRunFilmYard.stairs;

import com.createengines.content.CasingPaint;
import com.createengines.content.EngineCasingBlock;
import com.createengines.registry.CECasingBlocks;
import com.createengines.registry.CEFluids;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.contraptions.glue.SuperGlueEntity;
import com.simibubi.create.content.redstone.link.LinkBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.AABB;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * The train that takes the works' plate away: a Create: Loconautics locomotive with one of this mod's engines in it
 * ({@link ShowcaseRunFilmTrainEngine}), and the wagons and brake van behind it ({@link ShowcaseRunFilmTrainWagons}). It is laid out
 * in blocks on the track like a player would, behind the station's mark, then glued, put together and driven by
 * {@link ShowcaseRunFilmTrainDriver}. Loconautics is somebody else's mod, looked up by name only: without it there is no train and the
 * works fill a crate. Part of {@link ShowcaseRunFilm}.
 *
 * <p>Nothing is wider than three blocks. A low nose with the lamps on it stands before a cab with windows all round; behind the cab
 * the engine sits down in the frame, its sides open, under a roof that carries its stack. The frame is one black line from buffer to
 * buffer. The driver's Analog Lever sets the transmission by a Redstone Link.
 */
final class ShowcaseRunFilmTrain {

	static final String MOD = "loconautics";

	/** The locomotive, from its front beam to its rear step. {@link #ENGINE} is the post behind the cab, where the chain drive is. */
	static final int LOCO_WEST = -23;
	static final int LOCO_EAST = -8;
	private static final int NOSE = LOCO_WEST + 1;
	private static final int CAB_WEST = NOSE + 2;
	private static final int CAB_EAST = CAB_WEST + 2;
	static final int ENGINE = CAB_EAST + 1;
	static final int THROWS = 3;
	/** The first journal's place. */
	static final int JOURNAL = ENGINE + 1;
	/** Where a shaft comes out of the side towards the dock, for the engine to be started by. */
	static final int COUPLING_X = ENGINE;
	private static final int TAIL = LOCO_EAST - 1;
	private static final int FRONT_BOGEY = NOSE + 1;
	private static final int REAR_BOGEY = TAIL - 1;
	static final int DECK = 2;
	static final int ROOF = DECK + 4;

	private ShowcaseRunFilmTrain() {
	}

	static boolean present() {
		return ModList.get()
			.isLoaded(MOD);
	}

	/** The dock's side of the hatch, facing the wagon's: false without the train, whose place a crate then takes. */
	static boolean hatch(ServerLevel level, BlockPos pos, Direction facing) {
		if (present())
			level.setBlock(pos, hatch(facing), Block.UPDATE_ALL);
		return present();
	}

	static BlockState hatch(Direction facing) {
		return AllBlocks.PORTABLE_STORAGE_INTERFACE.getDefaultState()
			.setValue(BlockStateProperties.FACING, facing);
	}

	/** A block by its name (Loconautics' unless it says whose), with the properties it has by those names. */
	static BlockState theirs(String name, Object... properties) {
		BlockState state = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(name.contains(":") ? name : MOD + ":" + name))
			.defaultBlockState();
		if (state.isAir())
			throw new IllegalStateException("There is no block " + name);
		for (int i = 0; i < properties.length; i += 2)
			state = with(state, (String) properties[i], properties[i + 1].toString());
		return state;
	}

	private static <T extends Comparable<T>> BlockState with(BlockState state, String name, String value) {
		for (Property<?> property : state.getProperties())
			if (property.getName()
				.equals(name)) {
				@SuppressWarnings("unchecked")
				Property<T> found = (Property<T>) property;
				return state.setValue(found, found.getValue(value)
					.orElseThrow());
			}
		throw new IllegalStateException(state + " has no " + name);
	}

	static void build(ServerLevel level, ServerPlayer player, BlockPos at) {
		if (!present())
			return;
		underframe(level, at);
		ShowcaseRunFilmTrainEngine.build(level, player, at);
		cab(level, at);
		hood(level, at);
		controls(level, at);
		ShowcaseRunFilmTrainWagons.build(level, at);
		ShowcaseRunFilmTrainWagons.hatch(level, at);
	}

	/** What a builder does with tools in hand once the blocks are down: times the engine, tunes the lever's link. */
	static void ready(ServerLevel level, BlockPos at) {
		if (!present())
			return;
		ShowcaseRunFilmTrainEngine.ready(level, at);
		tune(level, at);
	}

	/** Glues each carriage together. */
	static void glue(ServerLevel level, BlockPos at) {
		if (!present())
			return;
		glue(level, at, LOCO_WEST - 1, LOCO_EAST + 1);
		ShowcaseRunFilmTrainWagons.glue(level, at);
	}

	/** The lever at the driver's back, and the link under it that the transmission hears. */
	private static void controls(ServerLevel level, BlockPos at) {
		set(level, at, CAB_EAST, DECK + 1, RAIL, AllBlocks.REDSTONE_LINK.getDefaultState()
			.setValue(BlockStateProperties.FACING, Direction.UP));
		set(level, at, CAB_EAST, DECK + 2, RAIL, AllBlocks.ANALOG_LEVER.getDefaultState()
			.setValue(BlockStateProperties.ATTACH_FACE, AttachFace.WALL)
			.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
	}

	private static BlockPos transmission(BlockPos at) {
		return at.offset(FRONT_BOGEY + 2, 1, RAIL);
	}

	/** Gives the link and the transmission one frequency. A link has none to give until it has ticked once. */
	private static void tune(ServerLevel level, BlockPos at) {
		LinkBehaviour link = BlockEntityBehaviour.get(level, at.offset(CAB_EAST, DECK + 1, RAIL), LinkBehaviour.TYPE);
		link.setFrequency(true, new ItemStack(Items.IRON_INGOT));
		link.setFrequency(false, new ItemStack(Items.RED_DYE));
		BlockEntity transmission = level.getBlockEntity(transmission(at));
		try {
			transmission.getClass()
				.getMethod("setSpeedFrequency", ItemStack.class, ItemStack.class)
				.invoke(transmission, new ItemStack(Items.IRON_INGOT), new ItemStack(Items.RED_DYE));
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException("The transmission takes no frequency", e);
		}
	}

	/** Super Glue over a whole carriage, which is what tells the station the blocks belong together. */
	static void glue(ServerLevel level, BlockPos at, int west, int east) {
		level.addFreshEntity(new SuperGlueEntity(level, new AABB(at.getX() + west, at.getY() + 1, at.getZ() + RAIL - 1, at.getX() + east + 1,
			at.getY() + ROOF + 4, at.getZ() + RAIL + 2)));
	}

	/** The livery: smooth red over a black frame, with a dark roof. */
	static BlockState body() {
		return red(CECasingBlocks.ENGINE_CASING.get());
	}

	static BlockState windows() {
		return red(CECasingBlocks.ENGINE_WINDOW_CASING.get());
	}

	private static BlockState louvres() {
		return red(CECasingBlocks.ENGINE_LOUVRED_CASING.get());
	}

	static BlockState black(Block casing) {
		return casing.defaultBlockState()
			.setValue(EngineCasingBlock.PAINT, CasingPaint.BLACK);
	}

	static BlockState frame() {
		return black(CECasingBlocks.ENGINE_CASING.get());
	}

	static BlockState slab(Block block, SlabType type) {
		return block.defaultBlockState()
			.setValue(BlockStateProperties.SLAB_TYPE, type);
	}

	static void row(ServerLevel level, BlockPos at, int x, int y, BlockState state) {
		for (int z = RAIL - 1; z <= RAIL + 1; z++)
			set(level, at, x, y, z, state);
	}

	/** One slice of a rounded roof: a full block along the middle and a stair down to either side. */
	static void arch(ServerLevel level, BlockPos at, int x, int y) {
		set(level, at, x, y, RAIL, Blocks.POLISHED_DEEPSLATE.defaultBlockState());
		set(level, at, x, y, RAIL - 1, stairs(Blocks.POLISHED_DEEPSLATE_STAIRS, Direction.SOUTH, false));
		set(level, at, x, y, RAIL + 1, stairs(Blocks.POLISHED_DEEPSLATE_STAIRS, Direction.NORTH, false));
	}

	static BlockState bogey() {
		return AllBlocks.SMALL_BOGEY.getDefaultState()
			.setValue(BlockStateProperties.HORIZONTAL_AXIS, Axis.X);
	}

	/** Bogeys, transmission and fuel tank, the frame over them, and the couplers and buffers. */
	private static void underframe(ServerLevel level, BlockPos at) {
		for (int x = LOCO_WEST; x <= LOCO_EAST; x++) {
			// Behind the cab the frame is two rails, and the crank turns between them
			boolean open = x >= ENGINE && x < TAIL;
			for (int z = RAIL - 1; z <= RAIL + 1; z++)
				if (!open || z != RAIL)
					set(level, at, x, DECK, z, frame());
			if (x >= JOURNAL && x != REAR_BOGEY)
				set(level, at, x, 1, RAIL, frame());
		}
		set(level, at, FRONT_BOGEY, 1, RAIL, bogey());
		set(level, at, REAR_BOGEY, 1, RAIL, bogey());
		set(level, at, FRONT_BOGEY + 1, 1, RAIL, theirs("bearing_axle", "facing", "east"));
		level.setBlock(transmission(at), theirs("transmission", "axis", "x"), Block.UPDATE_ALL);
		int tank = ENGINE + 2;
		for (int x = tank; x < tank + 3; x++)
			row(level, at, x, 1, AllBlocks.FLUID_TANK.getDefaultState());
		ShowcaseRunWorks.stockTank(level, at.offset(tank, 1, RAIL - 1), new FluidStack(CEFluids.DIESEL.get()
			.getSource(), 56000));
		// Louvred boxes fill the frame between the tank and the rear bogey
		for (int x = tank + 3; x < REAR_BOGEY - 1; x++)
			for (int side : new int[] {-1, 1})
				set(level, at, x, 1, RAIL + side, black(CECasingBlocks.ENGINE_LOUVRED_CASING.get()));
		row(level, at, LOCO_WEST, 1, red(CECasingBlocks.ENGINE_RIVETED_CASING.get()));
		row(level, at, LOCO_EAST, 1, red(CECasingBlocks.ENGINE_RIVETED_CASING.get()));
		for (int side : new int[] {-1, 1})
			set(level, at, LOCO_WEST - 1, 1, RAIL + side, theirs("red_buffer", "facing", "west"));
		for (int end : new int[] {LOCO_WEST - 1, LOCO_EAST + 1})
			set(level, at, end, 1, RAIL, theirs("knuckle", "facing", end < LOCO_WEST ? "west" : "east"));
	}

	/** A low nose with the headlights, and the cab behind it: windows all round, a door to each side, a brow over the windscreen, a bell. */
	private static void cab(ServerLevel level, BlockPos at) {
		for (int x = NOSE; x < CAB_WEST; x++)
			row(level, at, x, DECK + 1, body());
		// Behind the big lamp, which burns only with a signal
		set(level, at, NOSE, DECK + 1, RAIL, Blocks.REDSTONE_BLOCK.defaultBlockState());
		for (int x = CAB_WEST; x <= CAB_EAST; x++) {
			row(level, at, x, DECK + 1, body());
			for (int z = RAIL - 1; z <= RAIL + 1; z++)
				if (z != RAIL || x == CAB_WEST)
					set(level, at, x, DECK + 2, z, windows());
			row(level, at, x, DECK + 3, body());
			arch(level, at, x, ROOF);
		}
		row(level, at, CAB_WEST - 1, ROOF, slab(Blocks.POLISHED_DEEPSLATE_SLAB, SlabType.BOTTOM));
		for (int side : new int[] {-1, 1})
			for (String half : new String[] {"lower", "upper"})
				level.setBlock(at.offset(CAB_WEST + 1, DECK + (half.equals("lower") ? 1 : 2), RAIL + side),
					theirs("create:train_door", "facing", side < 0 ? Direction.SOUTH : Direction.NORTH, "half", half),
					Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		set(level, at, CAB_WEST + 1, DECK + 1, RAIL, theirs("create:red_seat"));
		set(level, at, CAB_WEST + 1, DECK + 2, RAIL, Blocks.LANTERN.defaultBlockState()
			.setValue(LanternBlock.HANGING, true));
		set(level, at, CAB_WEST + 1, ROOF + 1, RAIL, Blocks.BELL.defaultBlockState()
			.setValue(BellBlock.FACING, Direction.WEST));
		lamp(level, at.offset(LOCO_WEST, DECK + 1, RAIL), "red_big_headlight", Direction.WEST);
		for (int side : new int[] {-1, 1})
			lamp(level, at.offset(LOCO_WEST, DECK + 1, RAIL + side), "red_small_headlight", Direction.WEST);
	}

	/** One lamp in the middle of its block. The block could hold four, and shows none until it is told where it has one. */
	static void lamp(ServerLevel level, BlockPos pos, String name, Direction facing) {
		BlockState state = theirs(name, "face", "wall", "facing", facing);
		for (String quarter : new String[] {"top_left", "top_right", "bottom_left", "bottom_right"})
			state = with(state, "slot_" + quarter, "true");
		level.setBlock(pos, state, Block.UPDATE_ALL);
		BlockEntity lamp = level.getBlockEntity(pos);
		CompoundTag tag = lamp.saveWithoutMetadata(level.registryAccess());
		CompoundTag part = new CompoundTag();
		part.putString("Align", "center");
		CompoundTag parts = new CompoundTag();
		parts.put("top_left", part);
		tag.put("Parts", parts);
		lamp.loadWithComponents(tag, level.registryAccess());
		lamp.setChanged();
	}

	/** The engine's roof, a step lower than the cab's, on the post behind the cab and a louvred tail with a grille in it; and the rear step's rail. */
	private static void hood(ServerLevel level, BlockPos at) {
		// The post on the exhaust's side is the fuel's riser
		for (int y = DECK + 1; y < CY + 2; y++)
			set(level, at, ENGINE, y, RAIL - 1, frame());
		for (int y = DECK + 1; y < ROOF; y++)
			for (int z = RAIL - 1; z <= RAIL + 1; z++)
				set(level, at, TAIL, y, z, y == ROOF - 1 ? body() : z == RAIL ? theirs("red_grille_grate") : louvres());
		for (int x = ENGINE; x <= TAIL; x++)
			for (int z = RAIL - 1; z <= RAIL + 1; z++)
				if (level.getBlockState(at.offset(x, ROOF, z))
					.canBeReplaced())
					set(level, at, x, ROOF, z, z == RAIL ? Blocks.POLISHED_DEEPSLATE.defaultBlockState()
						: slab(Blocks.POLISHED_DEEPSLATE_SLAB, SlabType.BOTTOM));
		BlockState rail = theirs("create:brass_bars");
		for (int z = RAIL - 1; z <= RAIL + 1; z++)
			shaped(level, at.offset(LOCO_EAST, DECK + 1, z), rail);
	}
}