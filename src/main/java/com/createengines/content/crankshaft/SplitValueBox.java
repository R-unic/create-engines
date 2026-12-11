package com.createengines.content.crankshaft;

import java.util.concurrent.atomic.AtomicBoolean;

import com.createengines.content.cylinder.CylinderBlock;
import com.createengines.content.cylinder.CylinderSeat;

import net.createmod.catnip.math.VecHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/**
 * The split angle's value box: below the throw angle's on each side, and shown only while a rod on this throw rides a
 * split pin, so a throw with none keeps its one box.
 */
public class SplitValueBox extends SideValueBox {

	public SplitValueBox(float depth) {
		super(depth);
	}

	@Override
	protected Vec3 getSouthLocation() {
		return VecHelper.voxelSpace(8, 3, 14.5f);
	}

	@Override
	public boolean shouldRender(LevelAccessor level, BlockPos pos, BlockState state) {
		return super.shouldRender(level, pos, state) && anySplit(level, pos, state);
	}

	@Override
	public boolean testHit(LevelAccessor level, BlockPos pos, BlockState state, Vec3 localHit) {
		return anySplit(level, pos, state) && super.testHit(level, pos, state, localHit);
	}

	/** Whether a cylinder on the throw at {@code pos} has a split pin on its rod. */
	public static boolean anySplit(LevelAccessor level, BlockPos pos, BlockState state) {
		if (!state.hasProperty(BlockStateProperties.AXIS))
			return false;
		Axis axis = state.getValue(BlockStateProperties.AXIS);
		for (Direction bore : Direction.values()) {
			if (bore.getAxis() == axis)
				continue;
			if (splitAt(level.getBlockState(pos.relative(bore)), bore))
				return true;
		}
		AtomicBoolean found = new AtomicBoolean();
		CylinderSeat.forEachOffset(level::getBlockState, pos, axis, (bore, at) -> {
			if (splitAt(level.getBlockState(at), bore))
				found.set(true);
		});
		return found.get();
	}

	private static boolean splitAt(BlockState state, Direction bore) {
		return CylinderSeat.straight(state, bore) && state.getValue(CylinderBlock.SPLIT_PIN)
			&& state.getValue(CylinderBlock.HAS_ROD);
	}
}
