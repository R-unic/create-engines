package com.createengines.content.blueprint;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.jetbrains.annotations.Nullable;

import com.createengines.content.WearService;
import com.createengines.content.cylinder.CylinderBlock;
import com.createengines.content.cylinder.CylinderBlockEntity;
import com.createengines.content.head.CylinderHeadBlock;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.createengines.engine.sim.Wear;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The parts a player fits into a cylinder or a cylinder head that are not on the block's state: a light or heavy connecting
 * rod, and a gasket. They change how the engine runs (drag, mass, seal) with the wear mode on or off, so a blueprint carries
 * them beside the dials, under the names below, and a build fits them and pays for them.
 * <p>
 * Only parts that differ from what a fresh block has are recorded, so a blueprint of a plain engine is the same as it always was.
 * Applying a blueprint to a standing engine leaves them alone: swapping parts is not setting a dial.
 */
public final class EngineFittings {

	/** The connecting rod's kind ({@link Wear.Rod} ordinal): 1 light, 2 heavy. Not written for a standard rod. */
	public static final String ROD = "rod";
	/** The gasket fitted in a head: 0 none (never written), else the {@link Wear.Gasket} ordinal plus one. */
	public static final String GASKET = "gasket";

	private EngineFittings() {
	}

	/** Whether a block takes this fitting. */
	public static boolean has(String blockId, String name) {
		Block block = EngineBlueprintPolicy.block(blockId);
		return ROD.equals(name) && block instanceof CylinderBlock || GASKET.equals(name) && block instanceof CylinderHeadBlock;
	}

	public static int min(String blockId, String name) {
		return has(blockId, name) ? 1 : Integer.MAX_VALUE;
	}

	public static int max(String blockId, String name) {
		if (!has(blockId, name))
			return Integer.MIN_VALUE;
		return ROD.equals(name) ? Wear.Rod.values().length - 1 : Wear.Gasket.values().length;
	}

	/** The fittings on this block entity that differ from a fresh block's, by name. */
	public static void read(BlockEntity entity, Map<String, Integer> into) {
		if (entity instanceof CylinderBlockEntity cylinder && cylinder.rodKind() != Wear.Rod.STANDARD
			&& cylinder.getBlockState()
				.getValue(CylinderBlock.HAS_ROD))
			into.put(ROD, cylinder.rodKind()
				.ordinal());
		if (entity instanceof CylinderHeadBlockEntity head && head.hasGasketItem() && !head.showsBroken())
			into.put(GASKET, head.gasket()
				.ordinal() + 1);
	}

	/** Fits what the part records into the block entity just placed. */
	public static void apply(@Nullable BlockEntity entity, Map<String, Integer> dials) {
		if (entity instanceof CylinderBlockEntity cylinder && dials.containsKey(ROD))
			cylinder.setRodKind(Wear.Rod.byId(dials.get(ROD)));
		if (entity instanceof CylinderHeadBlockEntity head && dials.containsKey(GASKET) && dials.get(GASKET) > 0)
			head.fit(Wear.Gasket.byId(dials.get(GASKET) - 1));
	}

	/**
	 * What one block costs with its fittings: the standard cost, except that a light or heavy rod is paid for in place of the
	 * standard one, and a gasket is paid for on top. Null if the block has nothing to pay for it with, as {@code cost} says.
	 */
	public static @Nullable List<ItemStack> cost(BlockState state, Map<String, Integer> dials) {
		Integer rod = dials.get(ROD);
		boolean rodFitted = rod != null && state.getBlock() instanceof CylinderBlock && state.getValue(CylinderBlock.HAS_ROD)
			&& Wear.Rod.byId(rod) != Wear.Rod.STANDARD;
		List<ItemStack> stacks = BlueprintBuilder.cost(rodFitted ? state.setValue(CylinderBlock.HAS_ROD, false) : state);
		if (stacks == null)
			return null;
		stacks = new ArrayList<>(stacks);
		if (rodFitted)
			stacks.add(WearService.itemFor(Wear.Rod.byId(rod)));
		Integer gasket = dials.get(GASKET);
		if (gasket != null && gasket > 0 && state.getBlock() instanceof CylinderHeadBlock)
			stacks.add(WearService.itemFor(Wear.Gasket.byId(gasket - 1)));
		return stacks;
	}
}
