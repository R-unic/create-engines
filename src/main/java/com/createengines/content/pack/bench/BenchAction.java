package com.createengines.content.pack.bench;

import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.function.Consumer;

import com.createengines.CreateEngines;
import com.createengines.content.pack.EngineBenchBlock;
import com.createengines.content.pack.PackSize;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * What the Engine Bench's screen asks of the server: one edit of the build or one button. The server trusts none of it: it acts
 * only for a player who has that bench's screen open and can still reach it, on cells inside the bench, with the stack it knows is
 * on the player's cursor, and never more than a few times a tick.
 *
 * @param container the menu the ask is for
 * @param kind      what is asked: an edit's {@link BenchEditor.Op} ordinal, or one of the buttons after them
 * @param argument  the size for {@link #SIZE}
 */
public record BenchAction(int container, int kind, int argument, BlockPos cell, int face, float x, float y, float z, float yaw,
	float pitch) implements CustomPacketPayload {

	public static final int SIZE = 4;
	public static final int PACK = 5;
	public static final int LOAD = 6;
	public static final int RECORD = 7;
	public static final int CLEAR = 8;

	/** Most asks of one player answered in a tick: more than any hand makes, and no more work than a tick bears. */
	static final int PER_TICK = 4;

	public static final Type<BenchAction> TYPE = new Type<>(CreateEngines.asResource("bench_action"));

	public static final StreamCodec<RegistryFriendlyByteBuf, BenchAction> CODEC = StreamCodec.of(BenchAction::write, BenchAction::read);

	/** The tick each player last asked in, and how often; one per server, since packets are handled on the server thread. */
	private static final Map<UUID, long[]> ASKED = new WeakHashMap<>();

	public static BenchAction edit(int container, BenchEditor.Op op, BenchEditor.Aim aim) {
		return new BenchAction(container, op.ordinal(), 0, aim.cell(), aim.face()
			.get3DDataValue(), (float) aim.within().x, (float) aim.within().y, (float) aim.within().z, aim.yaw(), aim.pitch());
	}

	public static BenchAction button(int container, int kind, int argument) {
		return new BenchAction(container, kind, argument, BlockPos.ZERO, 0, 0, 0, 0, 0, 0);
	}

	private static void write(RegistryFriendlyByteBuf buffer, BenchAction action) {
		buffer.writeVarInt(action.container);
		buffer.writeVarInt(action.kind);
		buffer.writeVarInt(action.argument);
		buffer.writeBlockPos(action.cell);
		buffer.writeVarInt(action.face);
		buffer.writeFloat(action.x);
		buffer.writeFloat(action.y);
		buffer.writeFloat(action.z);
		buffer.writeFloat(action.yaw);
		buffer.writeFloat(action.pitch);
	}

	private static BenchAction read(RegistryFriendlyByteBuf buffer) {
		return new BenchAction(buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt(), buffer.readBlockPos(), buffer.readVarInt(),
			buffer.readFloat(), buffer.readFloat(), buffer.readFloat(), buffer.readFloat(), buffer.readFloat());
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	public static void register(PayloadRegistrar registrar) {
		registrar.playToServer(TYPE, CODEC, (payload, context) -> payload.apply(context.player()));
	}

	/** Does what is asked for {@code player}, if they may ask it. Returns whether anything may have changed. */
	public boolean apply(Player player) {
		if (!(player.containerMenu instanceof EngineBenchMenu menu) || menu.containerId != container || !menu.stillValid(player)
			|| !(player.level() instanceof ServerLevel world) || !allow(player, world.getGameTime()))
			return false;
		EngineBenchBlockEntity bench = menu.bench();
		BenchEditor.Hand hand = handOf(menu);
		Consumer<ItemStack> back = drop -> give(player, bench, drop);
		boolean changed = act(player, world, bench, hand, back);
		menu.broadcastChanges();
		return changed;
	}

	private boolean act(Player player, ServerLevel world, EngineBenchBlockEntity bench, BenchEditor.Hand hand,
		Consumer<ItemStack> back) {
		switch (kind) {
			case SIZE -> {
				if (argument < 0 || argument >= PackSize.values().length)
					return false;
				BlockState state = bench.getBlockState();
				world.setBlock(bench.getBlockPos(), state.setValue(EngineBenchBlock.SIZE, argument), Block.UPDATE_ALL);
				bench.changed();
				return true;
			}
			case PACK -> {
				return BenchCommands.pack(player, bench);
			}
			case LOAD -> {
				return BenchCommands.load(player, bench, hand);
			}
			case RECORD -> {
				return BenchCommands.record(player, bench, hand);
			}
			case CLEAR -> {
				return BenchCommands.clear(player, world, bench, back);
			}
			default -> {
				if (kind < 0 || kind >= BenchEditor.Op.values().length || face < 0 || face >= Direction.values().length
					|| !within(x) || !within(y) || !within(z) || !Float.isFinite(yaw) || !Float.isFinite(pitch))
					return false;
				BenchEditor.Aim aim = new BenchEditor.Aim(cell, Direction.from3DDataValue(face), new Vec3(x, y, z), yaw, pitch);
				boolean changed = BenchEditor.apply(player, world, bench.getBlockPos(), bench.build(), BenchEditor.Op.values()[kind],
					aim, hand, back);
				if (changed)
					bench.changed();
				return changed;
			}
		}
	}

	private static boolean within(float share) {
		return share >= 0 && share <= 1;
	}

	private static boolean allow(Player player, long now) {
		long[] asked = ASKED.computeIfAbsent(player.getUUID(), id -> new long[] {now, 0});
		if (asked[0] != now) {
			asked[0] = now;
			asked[1] = 0;
		}
		return ++asked[1] <= PER_TICK;
	}

	private static BenchEditor.Hand handOf(EngineBenchMenu menu) {
		return new BenchEditor.Hand() {
			@Override
			public ItemStack get() {
				return menu.getCarried();
			}

			@Override
			public void set(ItemStack stack) {
				menu.setCarried(stack);
			}
		};
	}

	/** What comes off the bench goes to its stash, then to the player, then to the floor at their feet. */
	private static void give(Player player, EngineBenchBlockEntity bench, ItemStack drop) {
		ItemStack left = drop;
		for (int slot = 0; slot < bench.stash()
			.getSlots() && !left.isEmpty(); slot++)
			left = bench.stash()
				.insertItem(slot, left, false);
		if (!left.isEmpty() && !player.getInventory()
			.add(left))
			player.drop(left, false);
	}
}
