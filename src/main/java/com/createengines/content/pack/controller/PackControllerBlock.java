package com.createengines.content.pack.controller;

import com.createengines.content.PartShapes;
import com.createengines.registry.CEBlockEntities;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Takes redstone into a packed engine: set against its casing, {@link #FACING} towards it, it hands the signal it receives to
 * every part in the design of the kind its dial names, wherever in the design each is.
 */
public class PackControllerBlock extends DirectionalBlock implements IWrenchable, IBE<PackControllerBlockEntity> {

	public static final com.mojang.serialization.MapCodec<PackControllerBlock> CODEC = simpleCodec(PackControllerBlock::new);

	public PackControllerBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected com.mojang.serialization.MapCodec<? extends DirectionalBlock> codec() {
		return CODEC;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(FACING));
	}

	/** Put on a face, it looks into the block it was put on: the pack. */
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return defaultBlockState().setValue(FACING, context.getClickedFace()
			.getOpposite());
	}

	@Override
	protected BlockState rotate(BlockState state, Rotation rotation) {
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}

	@Override
	protected BlockState mirror(BlockState state, Mirror mirror) {
		return state.rotate(mirror.getRotation(state.getValue(FACING)));
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return PartShapes.PACK_CONTROLLER[state.getValue(FACING)
			.ordinal()];
	}

	/** A full cube to anything mounted on it: levers and buttons go straight on. */
	@Override
	protected VoxelShape getBlockSupportShape(BlockState state, BlockGetter level, BlockPos pos) {
		return Shapes.block();
	}

	/** Redstone dust beside it points into it. */
	@Override
	public boolean canConnectRedstone(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
		return true;
	}

	@Override
	protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
		IBE.onRemove(state, level, pos, newState);
	}

	@Override
	public Class<PackControllerBlockEntity> getBlockEntityClass() {
		return PackControllerBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends PackControllerBlockEntity> getBlockEntityType() {
		return CEBlockEntities.PACK_CONTROLLER.get();
	}
}
