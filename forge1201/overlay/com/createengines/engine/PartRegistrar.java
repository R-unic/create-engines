package com.createengines.engine;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Supplier;

import com.createengines.content.cylinder.CylinderBlock;
import com.createengines.content.flywheel.DataFlywheelBlock;
import com.createengines.content.head.CylinderHeadBlock;
import com.createengines.registry.CEBlockEntities;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

/**
 * Hand-ported: adds an addon's cylinder, head or flywheel to the block entity type that runs it. Forge 47 has no event for
 * that, so the type's set is replaced at common setup. Keep the rest in step with the main build's file.
 */
final class PartRegistrar {

	/** {@code BlockEntityType.validBlocks}, by its SRG name. */
	private static final String VALID_BLOCKS = "f_58915_";

	private PartRegistrar() {
	}

	static void register(IEventBus modBus, Supplier<? extends Block> block) {
		modBus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(() -> {
			Block part = block.get();
			if (part instanceof CylinderBlock)
				add(CEBlockEntities.CYLINDER.get(), part);
			else if (part instanceof CylinderHeadBlock)
				add(CEBlockEntities.CYLINDER_HEAD.get(), part);
			else if (part instanceof DataFlywheelBlock)
				add(CEBlockEntities.DATA_FLYWHEEL.get(), part);
			else
				throw new IllegalArgumentException(part
					+ " was not made by PartBlocks.cylinder, PartBlocks.cylinderHead or PartBlocks.flywheel");
		}));
	}

	private static void add(BlockEntityType<?> type, Block block) {
		Set<Block> blocks = ObfuscationReflectionHelper.getPrivateValue(BlockEntityType.class, type, VALID_BLOCKS);
		Set<Block> more = new HashSet<>(blocks);
		more.add(block);
		ObfuscationReflectionHelper.setPrivateValue(BlockEntityType.class, type, more, VALID_BLOCKS);
	}
}
