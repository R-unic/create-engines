package com.createengines.content.pack;

import net.createmod.catnip.levelWrappers.SchematicLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A design level whose blocks may be replaced after they are placed, as on the bench. {@link SchematicLevel} keeps a block
 * entity by its position in the level but clears it by its offset from the corner, so it never clears one: a tank put where a
 * pump was would keep the pump's block entity, join no pipe and count as loose.
 */
public class DesignLevel extends SchematicLevel {

	public DesignLevel(BlockPos corner, Level world) {
		super(corner, world);
	}

	@Override
	public boolean setBlock(BlockPos pos, BlockState state, int flags) {
		boolean set = super.setBlock(pos, state, flags);
		BlockEntity held = blockEntities.get(pos);
		if (held == null)
			return set;
		if (held.getType()
			.isValid(state)) {
			// Create's propagation reads the entity's copy of the state
			held.setBlockState(state);
		} else {
			held.setRemoved();
			blockEntities.remove(pos);
			renderedBlockEntities.remove(held);
		}
		return set;
	}
}
