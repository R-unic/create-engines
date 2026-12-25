package com.createengines.forge.shim;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.OnDatapackSyncEvent;

/**
 * Sends the synced data maps to a player who joins and to everyone after {@code /reload}, as NeoForge does by itself: without it a
 * client of a dedicated server knows no fuel and no pack figures.
 */
public final class DataMapSync {

	/** One whole map. */
	public record Payload(ResourceLocation map, CompoundTag entries) implements CustomPacketPayload {

		public static final Type<Payload> TYPE = new Type<>(new ResourceLocation("create_engines", "data_map"));

		static final StreamCodec<RegistryFriendlyByteBuf, Payload> CODEC = StreamCodec.of((buf, payload) -> {
			buf.writeResourceLocation(payload.map());
			buf.writeNbt(payload.entries());
		}, buf -> {
			ResourceLocation map = buf.readResourceLocation();
			CompoundTag entries = buf.readNbt();
			return new Payload(map, entries == null ? new CompoundTag() : entries);
		});

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	private DataMapSync() {
	}

	static void register() {
		new PayloadRegistrar("1").playToClient(Payload.TYPE, Payload.CODEC, (payload, context) -> receive(payload));
	}

	public static Payload payload(DataMapType<?, ?> type) {
		return new Payload(type.id(), type.write());
	}

	private static void receive(Payload payload) {
		for (DataMapType<?, ?> type : DataMapType.synced())
			if (type.id()
				.equals(payload.map()))
				type.receive(payload.entries());
	}

	static void onDatapackSync(OnDatapackSyncEvent event) {
		if (event.getPlayer() != null)
			send(event.getPlayer());
		else
			event.getPlayerList()
				.getPlayers()
				.forEach(DataMapSync::send);
	}

	/** The player whose own game is the server already has the maps: they are the same ones. */
	private static void send(ServerPlayer player) {
		if (player.server.isSingleplayerOwner(player.getGameProfile()))
			return;
		for (DataMapType<?, ?> type : DataMapType.synced())
			PacketDistributor.sendToPlayer(player, payload(type));
	}
}
