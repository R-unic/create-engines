package com.createengines.content.sump;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import com.createengines.registry.CEFluids;
import com.simibubi.create.foundation.fluid.SmartFluidTank;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * The pans of a line (see {@link SumpJoin}) working as one big pan. Each keeps its own four tanks, which are saved with it
 * as ever; the line spreads what it holds evenly between them, so every pan stands at one level, and pipes, buckets,
 * goggles and comparators are answered for the line. A pan broken out of a line takes its share with it.
 */
public final class SumpLine {

	/** The four kinds of tank, in the order pipes and the comparator dial number them. */
	public static final int OIL = 0, USED = 1, COOLANT = 2, PILOT = 3;

	private SumpLine() {
	}

	/** The pans of the line {@code pan} is in, from its west or north end; {@code pan} alone when it is in none. */
	public static List<SumpBlockEntity> of(SumpBlockEntity pan) {
		Level level = pan.getLevel();
		if (level == null || SumpJoin.axis(pan.getBlockState()) == null)
			return List.of(pan);
		List<SumpBlockEntity> line = new ArrayList<>();
		for (BlockPos pos : SumpJoin.line(at -> level.isLoaded(at) ? level.getBlockState(at)
			: Blocks.AIR.defaultBlockState(), pan.getBlockPos())) {
			if (pos.equals(pan.getBlockPos()))
				line.add(pan);
			else if (level.getBlockEntity(pos) instanceof SumpBlockEntity other)
				line.add(other);
		}
		return line.contains(pan) ? line : List.of(pan);
	}

	public static SmartFluidTank tank(SumpBlockEntity pan, int kind) {
		return switch (kind) {
			case OIL -> pan.tank();
			case USED -> pan.usedTank();
			case COOLANT -> pan.coolantTank();
			default -> pan.pilotTank();
		};
	}

	/** Millibuckets the line holds in tanks of one kind. */
	public static int amount(List<SumpBlockEntity> line, int kind) {
		int amount = 0;
		for (SumpBlockEntity pan : line)
			amount += tank(pan, kind).getFluidAmount();
		return amount;
	}

	public static int capacity(List<SumpBlockEntity> line, int kind) {
		return line.size() * tank(line.get(0), kind).getCapacity();
	}

	/**
	 * Spreads each kind of fluid evenly over the line's pans. Two different fluids of one kind (which only pans filled before
	 * they were joined can hold) are left where they are until one of them is used up.
	 */
	public static void level(List<SumpBlockEntity> line) {
		if (line.size() < 2)
			return;
		for (int kind = OIL; kind <= PILOT; kind++)
			level(line, kind);
	}

	private static void level(List<SumpBlockEntity> line, int kind) {
		FluidStack held = FluidStack.EMPTY;
		int total = 0, most = 0, least = Integer.MAX_VALUE;
		for (SumpBlockEntity pan : line) {
			SmartFluidTank tank = tank(pan, kind);
			int amount = tank.getFluidAmount();
			most = Math.max(most, amount);
			least = Math.min(least, amount);
			total += amount;
			if (amount == 0)
				continue;
			if (held.isEmpty())
				held = tank.getFluid();
			else if (!FluidStack.isSameFluidSameComponents(held, tank.getFluid()))
				return;
		}
		// A millibucket of difference is what will not divide
		if (most - least <= 1)
			return;
		FluidStack fluid = held.copy();
		for (int i = 0; i < line.size(); i++) {
			int share = total / line.size() + (i < total % line.size() ? 1 : 0);
			SmartFluidTank tank = tank(line.get(i), kind);
			if (tank.getFluidAmount() == share)
				continue;
			FluidStack part = fluid.copy();
			part.setAmount(share);
			tank.setFluid(share == 0 ? FluidStack.EMPTY : part);
		}
	}

	/**
	 * What pipes and buckets see on any pan of a line: the line's four tanks. A fluid goes to whichever tank takes it, and a
	 * line holds one fluid of a kind; only used oil comes back out, so a pump on a pan can never empty the oil or the coolant
	 * the engine is living on.
	 */
	static final class Ports implements IFluidHandler {

		private final Function<Void, List<SumpBlockEntity>> pans;

		/** Over the whole line {@code pan} is in. */
		static Ports line(SumpBlockEntity pan) {
			return new Ports(nothing -> of(pan));
		}

		/** Over one pan's own tanks, for a pack, which adds its pans up itself. */
		static Ports only(SumpBlockEntity pan) {
			List<SumpBlockEntity> alone = List.of(pan);
			return new Ports(nothing -> alone);
		}

		private Ports(Function<Void, List<SumpBlockEntity>> pans) {
			this.pans = pans;
		}

		private List<SumpBlockEntity> pans() {
			return pans.apply(null);
		}

		@Override
		public int getTanks() {
			return 4;
		}

		@Override
		public FluidStack getFluidInTank(int index) {
			List<SumpBlockEntity> line = pans();
			if (line.size() == 1)
				return tank(line.get(0), index).getFluid();
			FluidStack held = first(line, index);
			if (held.isEmpty())
				return FluidStack.EMPTY;
			int amount = 0;
			for (SumpBlockEntity pan : line)
				if (FluidStack.isSameFluidSameComponents(held, tank(pan, index).getFluid()))
					amount += tank(pan, index).getFluidAmount();
			FluidStack whole = held.copy();
			whole.setAmount(amount);
			return whole;
		}

		private static FluidStack first(List<SumpBlockEntity> line, int index) {
			for (SumpBlockEntity pan : line)
				if (!tank(pan, index).isEmpty())
					return tank(pan, index).getFluid();
			return FluidStack.EMPTY;
		}

		@Override
		public int getTankCapacity(int index) {
			return capacity(pans(), index);
		}

		@Override
		public boolean isFluidValid(int index, FluidStack stack) {
			// The used tank is only filled from inside
			return index != USED && tank(pans().get(0), index).isFluidValid(stack);
		}

		@Override
		public int fill(FluidStack resource, FluidAction action) {
			if (resource.isEmpty())
				return 0;
			List<SumpBlockEntity> line = pans();
			for (int kind : new int[] {OIL, COOLANT, PILOT})
				if (tank(line.get(0), kind).isFluidValid(resource))
					return fill(line, kind, resource, action);
			return 0;
		}

		private static int fill(List<SumpBlockEntity> line, int kind, FluidStack resource, FluidAction action) {
			boolean same = false, other = false;
			for (SumpBlockEntity pan : line) {
				SmartFluidTank tank = tank(pan, kind);
				if (tank.isEmpty())
					continue;
				if (FluidStack.isSameFluidSameComponents(resource, tank.getFluid()))
					same = true;
				else
					other = true;
			}
			if (other && !same)
				return 0;
			int filled = 0;
			for (SumpBlockEntity pan : line) {
				if (filled >= resource.getAmount())
					break;
				SmartFluidTank tank = tank(pan, kind);
				// A line holding a second fluid from before it was joined takes no more into its empty pans
				if (other && tank.isEmpty())
					continue;
				FluidStack rest = resource.copy();
				rest.setAmount(resource.getAmount() - filled);
				filled += tank.fill(rest, action);
			}
			if (filled > 0 && action.execute())
				level(line);
			return filled;
		}

		@Override
		public FluidStack drain(FluidStack resource, FluidAction action) {
			return CEFluids.isUsedOil(resource) ? drain(resource.getAmount(), action) : FluidStack.EMPTY;
		}

		@Override
		public FluidStack drain(int maxDrain, FluidAction action) {
			List<SumpBlockEntity> line = pans();
			FluidStack taken = FluidStack.EMPTY;
			for (SumpBlockEntity pan : line) {
				int rest = maxDrain - taken.getAmount();
				if (rest <= 0)
					break;
				FluidStack part = pan.usedTank()
					.drain(rest, action);
				if (part.isEmpty())
					continue;
				if (taken.isEmpty())
					taken = part.copy();
				else
					taken.grow(part.getAmount());
			}
			if (!taken.isEmpty() && action.execute())
				level(line);
			return taken;
		}
	}
}
