package com.createengines.engine;

import java.util.function.Supplier;

import com.createengines.content.cylinder.CylinderBlock;
import com.createengines.content.flywheel.DataFlywheelBlock;
import com.createengines.content.head.CylinderHeadBlock;
import com.createengines.registry.CEBlockEntities;

import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BlockEntityTypeAddBlocksEvent;

/**
 * Adds an addon's cylinder, head or flywheel to the block entity type that runs it. Its own class because this is where the
 * loaders differ: the Forge 1.20.1 port replaces it.
 */
final class PartRegistrar {

	private PartRegistrar() {
	}

	static void register(IEventBus modBus, Supplier<? extends Block> block) {
		modBus.addListener((BlockEntityTypeAddBlocksEvent event) -> {
			Block part = block.get();
			if (part instanceof CylinderBlock)
				event.modify(CEBlockEntities.CYLINDER.get(), part);
			else if (part instanceof CylinderHeadBlock)
				event.modify(CEBlockEntities.CYLINDER_HEAD.get(), part);
			else if (part instanceof DataFlywheelBlock)
				event.modify(CEBlockEntities.DATA_FLYWHEEL.get(), part);
			else
				throw new IllegalArgumentException(part
					+ " was not made by PartBlocks.cylinder, PartBlocks.cylinderHead or PartBlocks.flywheel");
		});
	}
}
