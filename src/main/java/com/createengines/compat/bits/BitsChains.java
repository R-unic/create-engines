package com.createengines.compat.bits;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Optional;

import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import com.mojang.logging.LogUtils;
import com.simibubi.create.foundation.blockEntity.behaviour.BehaviourType;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.fml.ModList;

/**
 * Create: Bits 'n' Bobs (mod id {@value #MOD_ID}): its chains round cogwheels. In the world a player puts one on by clicks the
 * mod reads on the client and a packet it acts on in the world, neither of which reaches a build on the Benchtop Designer, so
 * the designer makes the same calls itself. Optional and one way, by reflection: the mod's 1.20.1 build is an older line with
 * its chain classes elsewhere, a chain that is always a chain, and the chained cogwheel a block of its own.
 */
public final class BitsChains {

	public static final String MOD_ID = "bits_n_bobs";

	private static final Logger LOGGER = LogUtils.getLogger();
	private static final String NEW = "com.kipti.bnb.content.kinetics.cogwheel_chain.";
	private static final String OLD = "com.kipti.bnb.content.cogwheel_chain.";

	private static @Nullable Api api;
	private static boolean broken;

	private BitsChains() {
	}

	/** What the mod said when it would not have a chain go where it was asked to. */
	public static final class Refused extends Exception {
		private final transient Component why;

		private Refused(Component why) {
			super(why.getString(), null, false, false);
			this.why = why;
		}

		public Component why() {
			return why;
		}
	}

	private static @Nullable Api api() {
		if (broken || ModList.get() == null || !ModList.get()
			.isLoaded(MOD_ID))
			return null;
		if (api == null)
			try {
				api = Api.find();
			} catch (ReflectiveOperationException | LinkageError e) {
				turnOff(e);
			}
		return api;
	}

	private static void turnOff(Throwable e) {
		broken = true;
		LOGGER.warn("The chains of Create: Bits 'n' Bobs are not where they were; the Benchtop Designer will not put them on this session", e);
	}

	/** Whether {@code stack} is something the mod makes a loop round cogwheels of. */
	public static boolean isChain(ItemStack stack) {
		Api found = api();
		if (found == null || stack.isEmpty())
			return false;
		try {
			return found.type(stack.getItem()) != null;
		} catch (ReflectiveOperationException e) {
			turnOff(e);
			return false;
		}
	}

	/** Whether a chain may go round the block {@code state}. */
	public static boolean takesChain(BlockState state) {
		Api found = api();
		if (found == null)
			return false;
		try {
			return (boolean) found.valid.invoke(null, state);
		} catch (ReflectiveOperationException e) {
			turnOff(e);
			return false;
		}
	}

	/**
	 * Works out a loop of {@code chain} round the cogwheels at {@code cogs}, in that order, and back to the first of them.
	 *
	 * @throws Refused with the mod's own words if no chain can go that way
	 */
	public static @Nullable Loop loop(Level level, List<BlockPos> cogs, ItemStack chain) throws Refused {
		Api found = api();
		if (found == null || cogs.isEmpty())
			return null;
		try {
			Object type = found.type(chain.getItem());
			if (type == null)
				return null;
			BlockState first = level.getBlockState(cogs.get(0));
			Object placing = found.placing.newInstance(cogs.get(0), axis(first), found.large.invoke(null, first), found.offset(first));
			for (int i = 1; i < cogs.size(); i++)
				if (!found.add(placing, cogs.get(i), level.getBlockState(cogs.get(i)), type))
					return null;
			return new Loop(found, placing, type, chain.getItem(), cogs.size());
		} catch (InvocationTargetException e) {
			throw refusal(e);
		} catch (ReflectiveOperationException e) {
			turnOff(e);
			return null;
		}
	}

	/** Whether a chain runs round the block at {@code at}. */
	public static boolean hasChain(Level level, BlockPos at) {
		Api found = api();
		BlockEntity entity = found == null ? null : level.getBlockEntity(at);
		if (entity == null)
			return false;
		try {
			return found.hasChain(entity);
		} catch (ReflectiveOperationException e) {
			turnOff(e);
			return false;
		}
	}

	/** Takes the chain off the cogwheel at {@code at}, and so off every other in its loop. Returns what it was made of, or nothing. */
	public static ItemStack takeOff(Level level, BlockPos at) {
		Api found = api();
		BlockEntity entity = found == null ? null : level.getBlockEntity(at);
		if (entity == null)
			return ItemStack.EMPTY;
		try {
			return found.takeOff(entity);
		} catch (ReflectiveOperationException e) {
			turnOff(e);
			return ItemStack.EMPTY;
		}
	}

	private static Refused refusal(InvocationTargetException e) {
		Throwable cause = e.getCause();
		try {
			return new Refused((Component) cause.getClass()
				.getMethod("getComponent")
				.invoke(cause));
		} catch (ReflectiveOperationException | ClassCastException | NullPointerException odd) {
			return new Refused(Component.literal(String.valueOf(cause == null ? e : cause.getMessage())));
		}
	}

	private static Direction.Axis axis(BlockState state) {
		return state.getValue(BlockStateProperties.AXIS);
	}

	/** A chain that can go on: what it costs, and putting it on. */
	public static final class Loop {
		private final Api api;
		private final Object placing;
		private final Object type;
		private final Item item;
		private final int cogs;

		private Loop(Api api, Object placing, Object type, Item item, int cogs) {
			this.api = api;
			this.placing = placing;
			this.type = type;
			this.item = item;
			this.cogs = cogs;
		}

		/** How many of the chain's item it takes. */
		public int cost() {
			try {
				return (int) (api.old ? api.cost.invoke(placing) : api.cost.invoke(placing, type));
			} catch (ReflectiveOperationException e) {
				turnOff(e);
				return Integer.MAX_VALUE;
			}
		}

		/**
		 * Puts the chain on. {@code free} for one nobody paid for, which hands nothing back when it comes off. Returns whether it
		 * went on.
		 */
		public boolean place(Level level, boolean free) throws Refused {
			if (cogs < 2)
				return false;
			try {
				List<?> path = (List<?>) api.path.invoke(null, placing);
				if (path == null)
					return false;
				if (api.old)
					api.place.invoke(api.chain.newInstance(path), level, placing);
				else
					api.place.invoke(api.chain.newInstance(path, type, item), level, placing, free);
				return true;
			} catch (InvocationTargetException e) {
				throw refusal(e);
			} catch (ReflectiveOperationException e) {
				turnOff(e);
				return false;
			}
		}
	}

	/** The mod's own methods, looked up once. */
	private static final class Api {
		final boolean old;
		final Method valid;
		final Method large;
		final Method add;
		final Method cost;
		final Method path;
		final Method place;
		final Constructor<?> placing;
		final Constructor<?> chain;
		private final @Nullable Object types;
		private final @Nullable BehaviourType<?> behaviour;

		private Api(boolean old) throws ReflectiveOperationException {
			this.old = old;
			String home = old ? OLD : NEW;
			Class<?> loop = Class.forName(home + "graph.PlacingCogwheelChain");
			Class<?> made = Class.forName(home + "graph.CogwheelChain");
			placing = loop.getConstructor(BlockPos.class, Direction.Axis.class, boolean.class, boolean.class);
			path = Class.forName(home + "graph.CogwheelChainPathfinder")
				.getMethod("buildChainPath", loop);
			if (old) {
				valid = loop.getMethod("isValidBlockTarget", BlockState.class);
				large = loop.getMethod("isLargeBlockTarget", BlockState.class);
				add = loop.getMethod("tryAddNode", BlockPos.class, BlockState.class);
				cost = loop.getMethod("getChainsRequiredInLoop");
				chain = made.getConstructor(List.class);
				place = made.getMethod("placeInLevel", Level.class, loop);
				types = null;
				behaviour = null;
				return;
			}
			Class<?> candidate = Class.forName(home + "graph.CogwheelChainCandidate");
			Class<?> type = Class.forName(home + "types.CogwheelChainType");
			valid = candidate.getMethod("isValidCandidate", BlockState.class);
			large = candidate.getMethod("isLargeCogwheel", BlockState.class);
			add = loop.getMethod("tryAddNode", BlockPos.class, BlockState.class, type);
			cost = loop.getMethod("getChainsRequiredInLoop", type);
			chain = made.getConstructor(List.class, type, Item.class);
			place = made.getMethod("placeInLevel", Level.class, loop, boolean.class);
			types = type.getField("COGWHEEL_TYPE_BY_ITEM")
				.get(null);
			behaviour = (BehaviourType<?>) Class.forName(home + "behaviour.CogwheelChainBehaviour")
				.getField("TYPE")
				.get(null);
		}

		static Api find() throws ReflectiveOperationException {
			try {
				Class.forName(NEW + "graph.CogwheelChainCandidate");
			} catch (ClassNotFoundException e) {
				return new Api(true);
			}
			return new Api(false);
		}

		/** The kind of chain {@code item} makes, or null for none. The older line has the one, so any object stands for it. */
		@Nullable Object type(Item item) throws ReflectiveOperationException {
			if (old)
				return item == Items.CHAIN ? item : null;
			return ((com.simibubi.create.api.registry.SimpleRegistry<Item, ?>) registry()).get(item);
		}

		@SuppressWarnings("unchecked")
		private com.simibubi.create.api.registry.SimpleRegistry<Item, ?> registry() {
			return (com.simibubi.create.api.registry.SimpleRegistry<Item, ?>) types;
		}

		/** Whether the cogwheel sits off its block's middle, as the chain has to know of the first one. */
		boolean offset(BlockState state) throws ReflectiveOperationException {
			if (old)
				return (boolean) placing.getDeclaringClass()
					.getMethod("hasSmallCogwheelOffset", BlockState.class)
					.invoke(null, state);
			Class<?> candidate = valid.getDeclaringClass();
			Object described = candidate.getMethod("getForBlock", BlockState.class)
				.invoke(null, state);
			return (boolean) candidate.getMethod("hasSmallCogwheelOffset")
				.invoke(described);
		}

		boolean add(Object loop, BlockPos at, BlockState state, Object type) throws ReflectiveOperationException {
			return (boolean) (old ? add.invoke(loop, at, state) : add.invoke(loop, at, state, type));
		}

		boolean hasChain(BlockEntity entity) throws ReflectiveOperationException {
			if (old)
				return chained().isInstance(entity);
			Optional<?> found = behaviour(entity);
			return found.isPresent() && (boolean) found.get()
				.getClass()
				.getMethod("isPartOfChain")
				.invoke(found.get());
		}

		private static Class<?> chained() throws ClassNotFoundException {
			return Class.forName(OLD + "block.CogwheelChainBlockEntity");
		}

		private Optional<?> behaviour(BlockEntity entity) throws ReflectiveOperationException {
			return (Optional<?>) Class.forName("com.cake.azimuth.behaviour.SuperBlockEntityBehaviour")
				.getMethod("getOptional", BlockEntity.class, BehaviourType.class)
				.invoke(null, entity, behaviour);
		}

		ItemStack takeOff(BlockEntity entity) throws ReflectiveOperationException {
			if (old)
				return !chained().isInstance(entity) ? ItemStack.EMPTY : (ItemStack) chained().getMethod("destroyChain", boolean.class)
					.invoke(entity, false);
			Optional<?> found = behaviour(entity);
			return found.isEmpty() ? ItemStack.EMPTY : (ItemStack) found.get()
				.getClass()
				.getMethod("destroyChain", boolean.class, boolean.class)
				.invoke(found.get(), false, false);
		}
	}
}
