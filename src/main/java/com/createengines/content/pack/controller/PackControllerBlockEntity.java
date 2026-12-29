package com.createengines.content.pack.controller;

import java.util.List;

import com.createengines.content.GoggleLines;
import com.createengines.engine.Signals;
import com.createengines.registry.CELang;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollOptionBehaviour;

import net.createmod.catnip.math.VecHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The dial of a {@link PackControllerBlock}, and what the pack it stands against last told it: how many parts it works, for
 * the goggles.
 */
public class PackControllerBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation {

	/** {@link #parts} of a controller no running pack has taken up. */
	private static final int NO_PACK = -1;
	private static final String PARTS = "Parts";

	public ScrollOptionBehaviour<ControlTarget> target;
	/** How many parts of its kind the engine it stands against has; not saved, the pack says again. */
	private int parts = NO_PACK;
	private int shownSignal;

	public PackControllerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
		target = new ScrollOptionBehaviour<>(ControlTarget.class, CELang.translate("value.pack_control")
			.component(), this, new Dial());
		behaviours.add(target);
	}

	public ControlTarget target() {
		return target.get();
	}

	/** The signal it receives now. */
	public int signal() {
		return level == null ? 0 : Signals.bestNeighbour(level, worldPosition);
	}

	/** The pack's word, each tick it runs: the signal taken and how many parts it reaches. */
	public void report(int signal, int parts) {
		if (signal == shownSignal && parts == this.parts)
			return;
		shownSignal = signal;
		this.parts = parts;
		sendData();
	}

	/** No pack takes it up any more. */
	public void disengage() {
		report(0, NO_PACK);
	}

	public int parts() {
		return parts;
	}

	@Override
	protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.write(tag, registries, clientPacket);
		if (clientPacket) {
			tag.putInt(PARTS, parts);
			tag.putInt("Signal", shownSignal);
		}
	}

	@Override
	protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.read(tag, registries, clientPacket);
		if (clientPacket) {
			parts = tag.getInt(PARTS);
			shownSignal = tag.getInt("Signal");
		}
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		CELang.translate("goggles.pack_control", Component.translatable(target().getTranslationKey()))
			.forGoggles(tooltip);
		if (parts == NO_PACK)
			GoggleLines.add(CELang.translate("goggles.pack_control.no_pack")
				.style(ChatFormatting.GOLD), tooltip, 1);
		else if (parts == 0)
			GoggleLines.add(CELang.translate("goggles.pack_control.none")
				.style(ChatFormatting.GOLD), tooltip, 1);
		else
			GoggleLines.add(CELang.translate("goggles.pack_control.parts", parts, shownSignal)
				.style(ChatFormatting.AQUA), tooltip, 1);
		return true;
	}

	/** On each side of the box, clear of the face that is against the pack and the one away from it. */
	private static class Dial extends ValueBoxTransform.Sided {

		@Override
		protected Vec3 getSouthLocation() {
			return VecHelper.voxelSpace(8, 8, 14.5);
		}

		@Override
		protected boolean isSideActive(BlockState state, Direction direction) {
			return direction.getAxis() != state.getValue(PackControllerBlock.FACING)
				.getAxis();
		}
	}
}
