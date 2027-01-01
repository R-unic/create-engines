package com.createengines.registry;

import java.nio.ByteBuffer;
import java.util.function.Supplier;

import com.createengines.CreateEngines;
import com.createengines.content.blueprint.RecordedBlueprint;
import com.createengines.content.pack.SentDesign;
import com.createengines.forge.shim.DataComponentType;
import com.mojang.serialization.Codec;

import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fluids.FluidStack;

/**
 * Hand-ported: 1.20.1 has no data components to register, so each one is an entry of the item's NBT under its id. Keep them
 * in step with the main build's file; the names and the codecs are the same.
 */
public final class CEComponents {

	/** The fluid in a Jerry Can. */
	public static final Supplier<DataComponentType<FluidStack>> CAN_FLUID = component("can_fluid", FluidStack.CODEC);

	/** The engine recorded in a blueprint, as the blueprint string. */
	public static final Supplier<DataComponentType<RecordedBlueprint>> BLUEPRINT = component("blueprint", RecordedBlueprint.CODEC);

	/** How worn a part is, 0 new to 1 spent. Absent on a new part. */
	public static final Supplier<DataComponentType<Double>> WEAR = component("wear", Codec.doubleRange(0, 1));

	/** Carried by the item of a block that was broken while failed. Absent on every other stack. */
	public static final Supplier<DataComponentType<Boolean>> FAILED = component("failed", Codec.BOOL);

	/** Carried by the item of a turbocharger broken while its oil seal was leaking, so breaking and placing it again is no repair. */
	public static final Supplier<DataComponentType<Boolean>> SEAL_LEAK = component("seal_leak", Codec.BOOL);

	/**
	 * A design on a stack, as a compressed array of bytes. 1.20.1 sends a stack's whole NBT and reads it under a quota of 2 MiB of
	 * memory, which a very large pack is over as plain NBT: whoever was sent it would be disconnected.
	 */
	private static final Codec<CompoundTag> DESIGN = Codec.BYTE_BUFFER.xmap(bytes -> {
		CompoundTag read = new CompoundTag();
		byte[] packed = new byte[bytes.remaining()];
		bytes.duplicate()
			.get(packed);
		read.putByteArray("z", packed);
		return SentDesign.get(read, "z");
	}, design -> {
		CompoundTag written = new CompoundTag();
		SentDesign.put(written, "z", design);
		return ByteBuffer.wrap(written.getByteArray("z"));
	});

	/** Carried by the item of a packed engine: the design as it has run and its size. */
	public static final Supplier<DataComponentType<CompoundTag>> PACKED_DESIGN = component("packed_design", DESIGN);

	/** Carried by an Engine Plan and by an engine in assembly: the pack's data, its parts and how many are in. */
	public static final Supplier<DataComponentType<CompoundTag>> ENGINE_PLAN = component("engine_plan", DESIGN);

	private CEComponents() {
	}

	private static <T> Supplier<DataComponentType<T>> component(String name, Codec<T> codec) {
		DataComponentType<T> type = DataComponentType.of(CreateEngines.MOD_ID + ":" + name, codec);
		return () -> type;
	}

	public static void register(IEventBus modEventBus) {
	}
}
