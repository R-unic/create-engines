package com.createengines.compat.electric.mixin.electroenergetics;

import java.util.Map;

import com.createengines.compat.electric.electroenergetics.ElectroTerminals;
import com.createengines.compat.electric.electroenergetics.TerminalDevice;
import com.createengines.content.alternator.AlternatorBlock;
import com.george_vi.electroenergetics.devices.device.SimulatedDeviceType;
import com.george_vi.electroenergetics.foundation.device.ElectricalDeviceBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Lets Electro Energetics' wires clip onto the Alternator. */
@Mixin(AlternatorBlock.class)
public abstract class AlternatorBlockMixin implements ElectricalDeviceBlock<TerminalDevice> {

	@Override
	public SimulatedDeviceType<TerminalDevice> getDevice() {
		return ElectroTerminals.Devices.alternator();
	}

	@Override
	public Map<Integer, Vec3> getNodePositions(Level level, BlockPos pos, BlockState state) {
		return ElectroTerminals.alternatorNodes(state);
	}

	@Override
	public Vec3 getNodePosition(Level level, BlockPos pos, BlockState state, int node) {
		return getNodePositions(level, pos, state).get(node);
	}

	@Inject(method = "onPlace", at = @At("TAIL"))
	private void createEngines$wirePoints(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved, CallbackInfo ci) {
		if (level instanceof ServerLevel server && !old.is(state.getBlock()))
			ensureNodesExist(server, pos, state);
	}
}
