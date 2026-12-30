package com.createengines.content.pack;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.jetbrains.annotations.Nullable;

import com.createengines.content.battery.BatteryBlockEntity;
import com.createengines.content.sump.SumpBlockEntity;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;

import net.createmod.catnip.levelWrappers.SchematicLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * The tanks a packed engine's miniature shows, and the sumps and batteries its goggles read (benchtop designer,
 * docs/ROADMAP-3.0.md). The design as seen is sent only when it changes shape, so what these hold is sent on its own: the server
 * looks at them now and then and tells of each that has moved, and the client hands that to the block it has in the miniature,
 * easing a tank's level along as a ticking tank in the world does. A battery's lamps are its block state, which only the design as
 * seen carries, so a change of those is told apart ({@link #relit}).
 */
final class PackTanks {

	/** Ticks between two looks at the tanks. */
	static final int LOOK_EVERY = 10;

	/** Shares of a tank: a level that has moved by less than one is not worth telling. */
	private static final int STEPS = 100;

	private static final String TANKS = "Tanks";
	private static final String POS = "pos";
	private static final String DATA = "data";

	private final SchematicLevel level;
	/** The design's edges, which its positions are counted within. */
	private final BlockPos size;
	/** Each store once, a tank of several cells at the cell that holds its fluid, then each sump and battery. */
	private final List<BlockPos> tanks;
	/** What each held when clients were last told of it: a {@link Charge} for a battery, else its fluids. */
	private final List<Object> told = new ArrayList<>();
	/** The blocks the next update has to carry. */
	private final Set<BlockPos> due = new LinkedHashSet<>();
	/** A battery's lamps have changed since {@link #relit} was last asked. */
	private boolean relit;

	/** What a battery's goggles read, and its lamps. */
	private record Charge(BlockState lamps, float charge, float capacity, float rate, float cold, boolean reserve) {

		private static Charge of(BatteryBlockEntity battery) {
			return new Charge(battery.getBlockState(), battery.charge(), battery.capacity(), battery.rate(), battery.coldness(),
				battery.isReserve());
		}

		/** Whether it has moved as far as a battery in the world moves before it tells its own clients. */
		private boolean movedFrom(Charge then) {
			return lamps != then.lamps || capacity != then.capacity || reserve != then.reserve
				|| Math.abs(charge - then.charge) >= capacity * 0.01f || Math.abs(rate - then.rate) >= 0.05f
				|| Math.abs(cold - then.cold) >= 0.02f;
		}
	}

	PackTanks(SchematicLevel level, BlockPos size, List<BlockPos> tanks) {
		this.level = level;
		this.size = size;
		this.tanks = tanks;
		for (BlockPos pos : tanks)
			told.add(reading(pos));
	}

	/** On the server: whether anything has moved since clients were told, which the next {@link #writeDue} then carries. */
	boolean look() {
		boolean moved = false;
		for (int i = 0; i < tanks.size(); i++) {
			BlockPos pos = tanks.get(i);
			Object now = reading(pos);
			Object then = told.get(i);
			if (now instanceof Charge charge && then instanceof Charge before) {
				if (!charge.movedFrom(before))
					continue;
				relit |= charge.lamps() != before.lamps();
			} else if (!differs(pos, fluids(now), fluids(then)))
				continue;
			told.set(i, now);
			due.add(pos);
			moved = true;
		}
		return moved;
	}

	/** On the server: whether a battery's lamps have changed, asked once, for which the design as seen has to be sent again. */
	boolean relit() {
		boolean was = relit;
		relit = false;
		return was;
	}

	private Object reading(BlockPos pos) {
		return level.getBlockEntity(pos) instanceof BatteryBlockEntity battery ? Charge.of(battery) : held(pos);
	}

	@SuppressWarnings("unchecked")
	private static List<FluidStack> fluids(Object reading) {
		return reading instanceof List<?> held ? (List<FluidStack>) held : List.of();
	}

	/** Has the block at {@code pos}, as it is now, sent with the next update, moved or not: a player is reading it. */
	void tell(BlockPos pos) {
		due.add(pos);
	}

	/** Puts the tanks that have moved in an update, once. */
	void writeDue(CompoundTag tag) {
		if (due.isEmpty())
			return;
		write(tag, due);
		due.clear();
	}

	/** Puts every tank in the tag of a chunk being sent, whose design as seen may be older than what they hold. */
	void writeAll(CompoundTag tag) {
		if (!tanks.isEmpty())
			write(tag, tanks);
	}

	private void write(CompoundTag tag, Iterable<BlockPos> which) {
		ListTag list = new ListTag();
		BlockPos corner = PackedEngine.CORNER;
		for (BlockPos pos : which) {
			BlockEntity entity = level.getBlockEntity(pos);
			if (entity == null)
				continue;
			CompoundTag one = new CompoundTag();
			BlockPos at = pos.subtract(corner);
			one.putIntArray(POS, new int[] {at.getX(), at.getY(), at.getZ()});
			one.put(DATA, PackedPositions.relative(entity.getUpdateTag(level.registryAccess()), corner, size));
			list.add(one);
		}
		tag.put(TANKS, list);
	}

	private List<FluidStack> held(BlockPos pos) {
		IFluidHandler handler = handler(pos);
		if (handler == null)
			return List.of();
		List<FluidStack> held = new ArrayList<>(handler.getTanks());
		for (int tank = 0; tank < handler.getTanks(); tank++)
			held.add(handler.getFluidInTank(tank)
				.copy());
		return held;
	}

	/** A pan's own tanks, not its line's: oil levelled from one pan to another is news though the line holds no more. */
	private @Nullable IFluidHandler handler(BlockPos pos) {
		return level.getBlockEntity(pos) instanceof SumpBlockEntity sump ? sump.ownCapability()
			: PackStores.handler(level, pos);
	}

	private boolean differs(BlockPos pos, List<FluidStack> now, List<FluidStack> then) {
		if (now.size() != then.size())
			return true;
		IFluidHandler handler = handler(pos);
		for (int tank = 0; tank < now.size(); tank++) {
			FluidStack is = now.get(tank);
			FluidStack was = then.get(tank);
			if (is.isEmpty() != was.isEmpty())
				return true;
			if (!is.isEmpty() && (is.getFluid() != was.getFluid()
				|| Math.abs(is.getAmount() - was.getAmount()) >= Math.max(1, handler.getTankCapacity(tank) / STEPS)))
				return true;
		}
		return false;
	}

	/** On the client: hands the tanks an update carries to the ones drawn in {@code view}'s miniature. */
	static void read(CompoundTag tag, PackView view, HolderLookup.Provider registries) {
		ListTag list = tag.getList(TANKS, Tag.TAG_COMPOUND);
		for (int i = 0; i < list.size(); i++) {
			CompoundTag one = list.getCompound(i);
			int[] at = one.getIntArray(POS);
			if (at.length != 3)
				continue;
			BlockEntity drawn = view.level()
				.getBlockEntity(new BlockPos(at[0], at[1], at[2]));
			if (drawn != null)
				drawn.handleUpdateTag(PackedPositions.absolute(one.getCompound(DATA), BlockPos.ZERO, view.seen()
					.size()), registries);
		}
	}

	/** One client tick of every drawn tank's level, which nothing else in a miniature moves. */
	static void ease(SchematicLevel miniature) {
		for (BlockEntity entity : miniature.getBlockEntities())
			if (entity instanceof FluidTankBlockEntity tank && tank.getFluidLevel() != null)
				tank.getFluidLevel()
					.tickChaser();
	}
}
