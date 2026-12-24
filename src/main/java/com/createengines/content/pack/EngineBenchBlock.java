package com.createengines.content.pack;

import com.createengines.content.blueprint.BlueprintItem;
import com.createengines.content.blueprint.RecordedBlueprint;
import com.createengines.content.pack.bench.BenchContents;
import com.createengines.content.pack.bench.EngineBenchBlockEntity;
import com.createengines.content.pack.bench.EngineBenchMenu;
import com.createengines.registry.CEBlockEntities;
import com.createengines.registry.CELang;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The Engine Bench (benchtop designer, docs/ROADMAP-3.0.md): where a design is built and packed. Packing happens nowhere else.
 * Use it with an empty hand to open its editor, and sneaking to change the size it packs at. A recorded Blueprint used on it
 * packs that engine straight away, taking the parts from the player (a creative player pays nothing).
 */
public class EngineBenchBlock extends Block implements IWrenchable, IBE<EngineBenchBlockEntity> {

	/** Index into {@link PackSize#values}: 0 is 1/2, 1 is 1/4, 2 is 1/8. */
	public static final IntegerProperty SIZE = IntegerProperty.create("size", 0, PackSize.values().length - 1);

	public EngineBenchBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(SIZE, 0));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(SIZE);
	}

	/** The size this bench packs at. */
	public static PackSize sizeOf(BlockState state) {
		return PackSize.values()[state.getValue(SIZE)];
	}

	@Override
	protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
		InteractionHand hand, BlockHitResult hit) {
		RecordedBlueprint recorded = stack.getItem() instanceof BlueprintItem ? BlueprintItem.recorded(stack) : null;
		if (recorded == null)
			return super.useItemOn(stack, state, level, pos, player, hand, hit);
		if (!level.isClientSide) {
			PackSize size = sizeOf(state);
			EngineBench.report(player, EngineBench.pack(player, level, recorded, size), recorded.name(), size);
		}
		return ItemInteractionResult.sidedSuccess(level.isClientSide);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (level.isClientSide)
			return InteractionResult.SUCCESS;
		if (!(level.getBlockEntity(pos) instanceof EngineBenchBlockEntity bench))
			return InteractionResult.PASS;
		if (player.isShiftKeyDown()) {
			BlockState next = state.cycle(SIZE);
			level.setBlock(pos, next, UPDATE_ALL);
			bench.changed();
			player.displayClientMessage(CELang.translate("bench.size", EngineBench.sizeName(sizeOf(next)))
				.component()
				.copy()
				.withStyle(ChatFormatting.GOLD), true);
		} else {
			bench.sendData();
			MenuProvider menu = new SimpleMenuProvider((id, inventory, opener) -> EngineBenchMenu.server(id, inventory, bench),
				getName());
			player.openMenu(menu, buffer -> buffer.writeBlockPos(pos));
		}
		return InteractionResult.CONSUME;
	}

	@Override
	protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
		// What stands on the bench and in its stash is real: breaking the bench hands all of it over
		if (!state.is(newState.getBlock()) && level instanceof ServerLevel world
			&& world.getBlockEntity(pos) instanceof EngineBenchBlockEntity bench)
			BenchContents.spill(world, bench);
		IBE.onRemove(state, level, pos, newState);
	}

	@Override
	public Class<EngineBenchBlockEntity> getBlockEntityClass() {
		return EngineBenchBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends EngineBenchBlockEntity> getBlockEntityType() {
		return CEBlockEntities.ENGINE_BENCH.get();
	}
}
