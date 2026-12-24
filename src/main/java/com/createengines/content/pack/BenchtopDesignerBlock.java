package com.createengines.content.pack;

import com.createengines.content.PartBoxes;
import com.createengines.content.PartShapes;
import com.createengines.content.blueprint.BlueprintItem;
import com.createengines.content.blueprint.RecordedBlueprint;
import com.createengines.content.pack.assembly.EngineAssemblyItem;
import com.createengines.content.pack.assembly.EnginePlanItem;
import com.createengines.content.pack.designer.DesignerAssembly;
import com.createengines.content.pack.designer.DesignerContents;
import com.createengines.content.pack.designer.BenchtopDesignerBlockEntity;
import com.createengines.content.pack.designer.BenchtopDesignerMenu;
import com.createengines.registry.CEBlockEntities;
import com.createengines.registry.CELang;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The Benchtop Designer (docs/ROADMAP-3.0.md): where a design is built and packed. Packing happens nowhere else.
 * Use it with an empty hand to open its editor, and sneaking to change the size it packs at. A recorded Blueprint used on it
 * packs that engine straight away, taking the parts and a casing from the player (a creative player pays nothing). An Engine Plan
 * used on it builds the pack the same way, and a half-built engine comes apart on it.
 */
public class BenchtopDesignerBlock extends Block implements IWrenchable, IBE<BenchtopDesignerBlockEntity> {

	/** Index into {@link PackSize#values}: 0 is 1/2, 1 is 1/4, 2 is 1/8. */
	public static final IntegerProperty SIZE = IntegerProperty.create("size", 0, PackSize.values().length - 1);

	/** The side the drawer is on; the screen stands at the other. */
	public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

	/** The outline by size, then by facing (the direction's 3D number, north first). */
	private static final VoxelShape[][] SHAPES = shapes();

	private static VoxelShape[][] shapes() {
		VoxelShape[][] out = new VoxelShape[PartBoxes.BENCHTOP_DESIGNER.length][4];
		for (int size = 0; size < out.length; size++)
			for (Direction facing : Direction.Plane.HORIZONTAL)
				out[size][facing.get3DDataValue() - PartBoxes.NORTH] =
					PartShapes.union(PartBoxes.turned(facing.get3DDataValue(), PartBoxes.BENCHTOP_DESIGNER[size]));
		return out;
	}

	public BenchtopDesignerBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(SIZE, 0)
			.setValue(FACING, Direction.NORTH));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(SIZE, FACING);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return defaultBlockState().setValue(FACING, context.getHorizontalDirection()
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
	public VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
		return SHAPES[state.getValue(SIZE)][state.getValue(FACING)
			.get3DDataValue() - PartBoxes.NORTH];
	}

	/** The size this designer packs at. */
	public static PackSize sizeOf(BlockState state) {
		return PackSize.values()[state.getValue(SIZE)];
	}

	@Override
	protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
		InteractionHand hand, BlockHitResult hit) {
		if (stack.getItem() instanceof EnginePlanItem || stack.getItem() instanceof EngineAssemblyItem) {
			if (!level.isClientSide && level.getBlockEntity(pos) instanceof BenchtopDesignerBlockEntity designer)
				if (stack.getItem() instanceof EnginePlanItem)
					DesignerAssembly.build(player, designer, stack);
				else
					DesignerAssembly.dismantle(player, stack);
			return ItemInteractionResult.sidedSuccess(level.isClientSide);
		}
		RecordedBlueprint recorded = stack.getItem() instanceof BlueprintItem ? BlueprintItem.recorded(stack) : null;
		if (recorded == null)
			return super.useItemOn(stack, state, level, pos, player, hand, hit);
		if (!level.isClientSide) {
			PackSize size = sizeOf(state);
			BenchtopDesigner.report(player, BenchtopDesigner.pack(player, level, recorded, size), recorded.name(), size);
		}
		return ItemInteractionResult.sidedSuccess(level.isClientSide);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (level.isClientSide)
			return InteractionResult.SUCCESS;
		if (!(level.getBlockEntity(pos) instanceof BenchtopDesignerBlockEntity designer))
			return InteractionResult.PASS;
		if (player.isShiftKeyDown()) {
			BlockState next = state.cycle(SIZE);
			level.setBlock(pos, next, UPDATE_ALL);
			designer.changed();
			player.displayClientMessage(CELang.translate("designer.size", BenchtopDesigner.sizeName(sizeOf(next)))
				.component()
				.copy()
				.withStyle(ChatFormatting.GOLD), true);
		} else {
			designer.sendData();
			MenuProvider menu = new SimpleMenuProvider((id, inventory, opener) -> BenchtopDesignerMenu.server(id, inventory, designer),
				getName());
			player.openMenu(menu, buffer -> buffer.writeBlockPos(pos));
		}
		return InteractionResult.CONSUME;
	}

	@Override
	protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
		// What stands on the designer and in its stash is real: breaking the designer hands all of it over
		if (!state.is(newState.getBlock()) && level instanceof ServerLevel world
			&& world.getBlockEntity(pos) instanceof BenchtopDesignerBlockEntity designer)
			DesignerContents.spill(world, designer);
		IBE.onRemove(state, level, pos, newState);
	}

	@Override
	public Class<BenchtopDesignerBlockEntity> getBlockEntityClass() {
		return BenchtopDesignerBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends BenchtopDesignerBlockEntity> getBlockEntityType() {
		return CEBlockEntities.BENCHTOP_DESIGNER.get();
	}
}
