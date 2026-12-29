package com.createengines.client;

import static com.createengines.client.ShowcaseRun.CY;
import static com.createengines.client.ShowcaseRun.CZ;
import static com.createengines.client.ShowcaseRun.set;
import static com.createengines.client.ShowcaseRunFilmHero.red;
import static com.createengines.client.ShowcaseRunFilmRails.RAIL;
import static com.createengines.client.ShowcaseRunFilmYard.shaped;
import static com.createengines.client.ShowcaseRunWorks.axisState;

import com.createengines.content.CasingPaint;
import com.createengines.content.EngineCasingBlock;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.createengines.content.tool.BankBuilderItem;
import com.createengines.content.tool.TimingToolItem;
import com.createengines.engine.topology.FiringPlanner;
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.AABB;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * The train that takes the works' plate away: a Create: Loconautics locomotive driven by one of this mod's engines, and two flat
 * wagons with shipping containers from Create: Vibrant Vaults. It is laid out in blocks on the track like a player would, behind the
 * station's mark, then glued, put together and driven by {@link ShowcaseRunFilmTrainDriver}. Both are other people's mods, looked up by
 * name only: without Loconautics there is no train and the works fill a crate, and without Vibrant Vaults the wagons carry Create's
 * Item Vaults. Part of {@link ShowcaseRunFilm}.
 *
 * <p>Nothing is wider than three blocks. The cab stands over the driven bogey with a low nose before it; the engine sits down in the
 * frame behind it under a hood with open sides, its crank a block over the deck's height. Its shaft goes from its near end down a
 * chain drive to Loconautics' Transmission and Bearing Axle, and so to the front bogey. The same chain drive turns the pump that
 * lifts diesel from the tank between the bogeys to the heads. The driver's Analog Lever sets the transmission by a Redstone Link.
 */
final class ShowcaseRunFilmTrain {

	static final String MOD = "loconautics";
	private static final String VAULTS = "create_vibrant_vaults";
	/** The speed the locomotive's governor holds. */
	private static final int RPM = 128;

	/** The locomotive, from its front step to its rear one. The engine's corner is at the chain drive. */
	static final int LOCO_WEST = -22;
	private static final int LOCO_EAST = -7;
	private static final int NOSE = LOCO_WEST + 1;
	private static final int CAB_WEST = NOSE + 1;
	private static final int CAB_EAST = CAB_WEST + 2;
	private static final int ENGINE = CAB_EAST + 1;
	private static final int THROWS = 3;
	/** The first journal's place, over the starter. */
	static final int STARTER_X = ENGINE + 1;
	private static final int REAR_JOURNAL = ENGINE + THROWS + 2;
	private static final int TAIL = LOCO_EAST - 1;
	private static final int FRONT_BOGEY = CAB_WEST;
	private static final int REAR_BOGEY = TAIL - 1;
	private static final int DECK = 2;
	private static final int ROOF = DECK + 4;

	/** The wagons' west ends and their length. Two couplers touch, which is how near they join. */
	private static final int[] WAGONS = {LOCO_EAST + 3, LOCO_EAST + 3 + 11};
	private static final int WAGON = 9;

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

	private static BlockState hatch(Direction facing) {
		return AllBlocks.PORTABLE_STORAGE_INTERFACE.getDefaultState()
			.setValue(BlockStateProperties.FACING, facing);
	}

	static BlockPos engine(BlockPos at) {
		return at.offset(ENGINE, 0, RAIL - CZ);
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
		// The engine first: the Bank Builder's stand is where the track goes
		BlockPos engine = engine(at);
		ShowcaseRunBuild.bank(level, player, engine, BankBuilderItem.Layout.INLINE, THROWS,
			new ShowcaseRun.Kit(ShowcaseRun.Fuel.DIESEL, 1, true, 0, false, false, false), ShowcaseRunBuild.STAGE_STRUCTURE | ShowcaseRunBuild.STAGE_BANK
				| ShowcaseRunBuild.STAGE_FITTINGS, true);
		// It burns what its own pump brings up from its own tank
		ShowcaseRun.TANKS.clear();
		for (int x = -1; x <= THROWS + 6; x++)
			for (int z = CZ - 2; z <= CZ + 2; z++)
				level.setBlock(engine.offset(x, 0, z), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		ShowcaseRunFilmRails.track(level, at);
		underframe(level, at);
		engineFittings(level, at);
		cab(level, at);
		hood(level, at);
		drive(level, at);
		fuelLine(level, at);
		controls(level, at);
		wagon(level, at, WAGONS[0], new Load("cyan", 7));
		wagon(level, at, WAGONS[1], new Load("orange", 3), new Load("lime", 3));
		// The dock's hatch is met by one in the first wagon's sill
		set(level, at, ShowcaseRunFilmWorks.HATCH.getX(), DECK, RAIL - 1, hatch(Direction.NORTH));
	}

	/** What a builder does with tools in hand once the blocks are down: times the engine, tunes the lever's link, primes the heads. */
	static void ready(ServerLevel level, BlockPos at) {
		if (!present())
			return;
		TimingToolItem.apply(level, engine(at).offset(1, CY, CZ), FiringPlanner.Style.SMOOTH);
		tune(level, at);
		// Once from a Jerry Can, as any engine whose pump is on its own crank needs: that pump turns only when the engine runs
		for (int head = ENGINE + 2; head < ENGINE + 2 + THROWS; head++)
			if (level.getBlockEntity(at.offset(head, CY + 2, RAIL)) instanceof CylinderHeadBlockEntity primed)
				primed.tank()
					.fill(new FluidStack(CEFluids.DIESEL.get()
						.getSource(), CylinderHeadBlockEntity.CAPACITY), IFluidHandler.FluidAction.EXECUTE);
	}

	private static BlockPos starterLever(BlockPos at) {
		return at.offset(ENGINE + 1, DECK + 1, RAIL + 1);
	}

	/** Throws the lever on the locomotive's starter, which the works turn from the dock. */
	static void starter(ServerLevel level, BlockPos at, boolean on) {
		if (present())
			ShowcaseRunFilmWater.lever(level, starterLever(at), on);
	}

	/** Takes out the shaft between the dock and the locomotive, and glues each carriage together. */
	static void uncouple(ServerLevel level, BlockPos at) {
		if (!present())
			return;
		level.removeBlock(at.offset(STARTER_X, 1, RAIL - 2), false);
		glue(level, at, LOCO_WEST - 1, LOCO_EAST + 1);
		for (int west : WAGONS)
			glue(level, at, west - 1, west + WAGON);
	}

	/**
	 * What turns: a chain drive from the crank's end down to the transmission and up to the fuel pump, and the starter under the
	 * crank, whose shaft comes out of the locomotive's side to meet the works' at the dock.
	 */
	private static void drive(ServerLevel level, BlockPos at) {
		ShowcaseRunFilmWorks.chain(level, at.offset(ENGINE, 1, RAIL), at.offset(ENGINE, CY + 1, RAIL), Axis.X);
		set(level, at, STARTER_X, 1, RAIL, axisState(AllBlocks.GEARBOX.get(), Axis.X));
		for (int z = RAIL - 2; z < RAIL; z++)
			set(level, at, STARTER_X, 1, z, axisState(AllBlocks.SHAFT.get(), Axis.Z));
		level.setBlock(starterLever(at), Blocks.LEVER.defaultBlockState()
			.setValue(LeverBlock.FACE, AttachFace.FLOOR)
			.setValue(LeverBlock.FACING, Direction.EAST), Block.UPDATE_ALL);
	}

	/** The pump over the first journal, and the riser that brings it diesel, which is also the hood's front post on the one side. */
	private static void fuelLine(ServerLevel level, BlockPos at) {
		int side = RAIL + 1;
		int pump = CY + 2;
		set(level, at, STARTER_X, CY + 1, RAIL, axisState(AllBlocks.COGWHEEL.get(), Axis.X));
		level.setBlock(at.offset(ENGINE, DECK, side), AllBlocks.ENCASED_FLUID_PIPE.getDefaultState()
			.setValue(BlockStateProperties.UP, true)
			.setValue(BlockStateProperties.DOWN, true), Block.UPDATE_ALL);
		ShowcaseRunWorks.pump(level, at, STARTER_X, pump, RAIL, Direction.EAST);
		ShowcaseRunWorks.pipes(level, at, new int[][] {{STARTER_X, 1, side}, {ENGINE, 1, side}, {ENGINE, DECK + 1, side}, {ENGINE, DECK + 2, side},
			{ENGINE, pump, side}, {ENGINE, pump, RAIL}});
	}

	/** The lever at the driver's back, and the link under it that the transmission hears. */
	private static void controls(ServerLevel level, BlockPos at) {
		set(level, at, CAB_EAST, DECK + 1, RAIL, AllBlocks.REDSTONE_LINK.getDefaultState()
			.setValue(BlockStateProperties.FACING, Direction.UP));
		set(level, at, CAB_EAST, DECK + 2, RAIL, AllBlocks.ANALOG_LEVER.getDefaultState()
			.setValue(BlockStateProperties.ATTACH_FACE, AttachFace.WALL)
			.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
	}

	/** Gives the link and the transmission one frequency. A link has none to give until it has ticked once. */
	private static void tune(ServerLevel level, BlockPos at) {
		LinkBehaviour link = BlockEntityBehaviour.get(level, at.offset(CAB_EAST, DECK + 1, RAIL), LinkBehaviour.TYPE);
		link.setFrequency(true, new ItemStack(Items.IRON_INGOT));
		link.setFrequency(false, new ItemStack(Items.RED_DYE));
		BlockEntity transmission = level.getBlockEntity(at.offset(CAB_EAST, 1, RAIL));
		try {
			transmission.getClass()
				.getMethod("setSpeedFrequency", ItemStack.class, ItemStack.class)
				.invoke(transmission, new ItemStack(Items.IRON_INGOT), new ItemStack(Items.RED_DYE));
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException("The transmission takes no frequency", e);
		}
	}

	/** Super Glue over a whole carriage, which is what tells the station the blocks belong together. */
	private static void glue(ServerLevel level, BlockPos at, int west, int east) {
		level.addFreshEntity(new SuperGlueEntity(level, new AABB(at.getX() + west, at.getY() + 1, at.getZ() + RAIL - 1, at.getX() + east + 1,
			at.getY() + ROOF + 3, at.getZ() + RAIL + 2)));
	}

	private static BlockState paint() {
		return red(CECasingBlocks.ENGINE_RIVETED_CASING.get());
	}

	/** The upper half of the livery. */
	private static BlockState cream() {
		return CECasingBlocks.ENGINE_RIVETED_CASING.get()
			.defaultBlockState()
			.setValue(EngineCasingBlock.PAINT, CasingPaint.WHITE);
	}

	private static BlockState louvres() {
		return red(CECasingBlocks.ENGINE_LOUVRED_CASING.get());
	}

	private static BlockState frame() {
		return AllBlocks.RAILWAY_CASING.getDefaultState();
	}

	private static BlockState slab(Block block, SlabType type) {
		return block.defaultBlockState()
			.setValue(BlockStateProperties.SLAB_TYPE, type);
	}

	private static void row(ServerLevel level, BlockPos at, int x, int y, BlockState state) {
		for (int z = RAIL - 1; z <= RAIL + 1; z++)
			set(level, at, x, y, z, state);
	}

	private static BlockState bogey() {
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
			if (x > ENGINE + 1 && x != REAR_BOGEY)
				set(level, at, x, 1, RAIL, frame());
		}
		set(level, at, FRONT_BOGEY, 1, RAIL, bogey());
		set(level, at, REAR_BOGEY, 1, RAIL, bogey());
		set(level, at, FRONT_BOGEY + 1, 1, RAIL, theirs("bearing_axle", "facing", "east"));
		set(level, at, FRONT_BOGEY + 2, 1, RAIL, theirs("transmission", "axis", "x"));
		int tank = ENGINE + 2;
		for (int x = tank; x < tank + 3; x++)
			row(level, at, x, 1, AllBlocks.FLUID_TANK.getDefaultState());
		ShowcaseRunWorks.stockTank(level, at.offset(tank, 1, RAIL - 1), new FluidStack(CEFluids.DIESEL.get()
			.getSource(), 56000));
		row(level, at, LOCO_WEST, 1, paint());
		row(level, at, LOCO_EAST, 1, paint());
		for (int side : new int[] {-1, 1})
			set(level, at, LOCO_WEST - 1, 1, RAIL + side, theirs("red_buffer", "facing", "west"));
		set(level, at, LOCO_EAST + 1, 1, RAIL, theirs("knuckle", "facing", "east"));
	}

	private static void engineFittings(ServerLevel level, BlockPos at) {
		for (int x = ENGINE + 2; x <= ENGINE + THROWS + 1; x++)
			ShowcaseRunFilmHero.paintBarrel(level, at.offset(x, CY + 1, RAIL));
		ShowcaseRunFilmHero.governor(level, at.offset(REAR_JOURNAL, CY + 1, RAIL), RPM);
		set(level, at, REAR_JOURNAL, DECK, RAIL, paint());
		ShowcaseRunFilmHero.sump(level, at.offset(ENGINE + 1, CY, RAIL - 1));
		ShowcaseRunFilmHero.radiator(level, at.offset(ENGINE + 3, CY, RAIL - 1));
	}

	/** A low nose with the headlights, and a small cab behind it: glass all round, a door to each side, cream above the red. */
	private static void cab(ServerLevel level, BlockPos at) {
		BlockState glass = theirs("create:framed_glass");
		row(level, at, NOSE, DECK + 1, paint());
		// Behind the big lamp, which burns only with a signal
		set(level, at, NOSE, DECK + 1, RAIL, Blocks.REDSTONE_BLOCK.defaultBlockState());
		for (int x = CAB_WEST; x <= CAB_EAST; x++) {
			row(level, at, x, DECK + 1, paint());
			row(level, at, x, DECK + 2, glass);
			row(level, at, x, DECK + 3, cream());
			row(level, at, x, ROOF, slab(Blocks.POLISHED_BLACKSTONE_SLAB, SlabType.BOTTOM));
		}
		for (int side : new int[] {-1, 1})
			for (String half : new String[] {"lower", "upper"})
				level.setBlock(at.offset(CAB_WEST + 1, DECK + (half.equals("lower") ? 1 : 2), RAIL + side),
					theirs("create:train_door", "facing", side < 0 ? Direction.SOUTH : Direction.NORTH, "half", half),
					Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		set(level, at, CAB_WEST + 1, DECK + 1, RAIL, theirs("create:red_seat"));
		set(level, at, CAB_WEST + 1, DECK + 2, RAIL, Blocks.LIGHT.defaultBlockState()
			.setValue(BlockStateProperties.LEVEL, 10));
		lamp(level, at.offset(LOCO_WEST, DECK + 1, RAIL), "red_big_headlight");
		lamp(level, at.offset(LOCO_WEST, DECK + 1, RAIL - 1), "red_small_headlight");
		lamp(level, at.offset(LOCO_WEST, DECK + 1, RAIL + 1), "red_small_headlight");
	}

	/** One lamp in the middle of its block, facing west. The block could hold four, and shows none until it is told where it has one. */
	private static void lamp(ServerLevel level, BlockPos pos, String name) {
		BlockState state = theirs(name, "face", "wall", "facing", "west");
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

	/** The hood: a thin roof on louvred posts with the sides left open, a grille at the tail, and a railing on the rear step. */
	private static void hood(ServerLevel level, BlockPos at) {
		for (int side : new int[] {-1, 1})
			for (int y = DECK + 1; y < ROOF; y++)
				set(level, at, ENGINE, y, RAIL + side, y == ROOF - 1 ? cream() : louvres());
		for (int x = ENGINE; x <= TAIL; x++)
			for (int z = RAIL - 1; z <= RAIL + 1; z++)
				if (level.getBlockState(at.offset(x, ROOF, z))
					.canBeReplaced())
					set(level, at, x, ROOF, z, slab(Blocks.POLISHED_BLACKSTONE_SLAB, SlabType.BOTTOM));
		for (int y = DECK + 1; y < ROOF; y++)
			for (int z = RAIL - 1; z <= RAIL + 1; z++)
				set(level, at, TAIL, y, z, y == ROOF - 1 ? cream() : louvres());
		BlockState rail = theirs("create:brass_bars");
		for (int z = RAIL - 1; z <= RAIL + 1; z++)
			shaped(level, at.offset(LOCO_EAST, DECK + 1, z), rail);
	}

	/** A container by its dye and its length along the wagon. */
	record Load(String dye, int length) {
	}

	private static BlockState container(String dye) {
		BlockState state = ModList.get()
			.isLoaded(VAULTS) ? theirs(VAULTS + ":" + dye + "_shipping_container") : AllBlocks.ITEM_VAULT.getDefaultState();
		return with(state, "axis", "x");
	}

	/** A flat wagon: a spine between two bogeys, a thin deck on it, and the containers one block apart. */
	private static void wagon(ServerLevel level, BlockPos at, int west, Load... loads) {
		int east = west + WAGON - 1;
		for (int x = west; x <= east; x++) {
			boolean end = x == west || x == east;
			for (int z = RAIL - 1; z <= RAIL + 1; z++)
				set(level, at, x, DECK, z, end || z == RAIL ? frame() : slab(Blocks.POLISHED_BLACKSTONE_SLAB, SlabType.TOP));
			if (x > west + 2 && x < east - 2)
				set(level, at, x, 1, RAIL, frame());
		}
		for (int x : new int[] {west + 1, east - 1})
			set(level, at, x, 1, RAIL, bogey());
		row(level, at, west, 1, paint());
		row(level, at, east, 1, paint());
		set(level, at, west - 1, 1, RAIL, theirs("knuckle", "facing", "west"));
		if (west == WAGONS[WAGONS.length - 1])
			for (int side : new int[] {-1, 1})
				set(level, at, east + 1, 1, RAIL + side, theirs("red_buffer", "facing", "east"));
		else
			set(level, at, east + 1, 1, RAIL, theirs("knuckle", "facing", "east"));
		int from = west + 1;
		for (Load load : loads) {
			for (int x = from; x < from + load.length(); x++)
				for (int y = DECK + 1; y <= DECK + 3; y++)
					row(level, at, x, y, container(load.dye()));
			from += load.length() + 1;
		}
	}

	/** Two containers left in the yard across the track, one on the other. */
	static void yard(ServerLevel level, BlockPos at) {
		if (!present())
			return;
		String[] dyes = {"red", "white"};
		for (int stack = 0; stack < dyes.length; stack++)
			for (int x = 7 + stack; x < 12 + stack; x++)
				for (int y = 3 * stack; y < 3 * stack + 3; y++)
					for (int z = RAIL + 5; z <= RAIL + 7; z++) {
						if (y == 0)
							set(level, at, x, -1, z, Blocks.GRAVEL.defaultBlockState());
						set(level, at, x, y, z, container(dyes[stack]));
					}
	}
}
