package com.createengines.content.pack;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import com.createengines.CreateEngines;
import com.createengines.content.pack.designer.DesignerDials;
import com.simibubi.create.AllItems;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * A dial of a Packed Engine turned where it stands: what a player's wrench and wheel ask of the server. The part is named by
 * its cell in the design, as the miniature shows it. The server takes none of it on trust: the player needs a wrench in hand,
 * the right to build there and the part within reach, and is answered once a tick, since each turn starts the engine again.
 * <p>
 * The turn is made on the design as it has run, and the pack then takes it over as it takes a serviced one
 * ({@link PackedEngineBlockEntity#serviced}): its engine is built again with the motion it had, so a dial that changes the
 * engine's layout or its gearing needs nothing of its own.
 *
 * @param pack  the pack's own block
 * @param cell  the part, counted from the design's lowest corner
 * @param which its dial, numbered as {@link DesignerDials#on} lists them
 * @param steps how far, either way
 */
public record PackDialAction(BlockPos pack, BlockPos cell, int which, int steps) implements CustomPacketPayload {

	/** Furthest a part is turned from, in blocks. */
	private static final double REACH = 8;

	public static final Type<PackDialAction> TYPE = new Type<>(CreateEngines.asResource("pack_dial"));

	public static final StreamCodec<RegistryFriendlyByteBuf, PackDialAction> CODEC =
		StreamCodec.of(PackDialAction::write, PackDialAction::read);

	/** The tick each player last turned a dial in; one per server, since packets are handled on the server thread. */
	private static final Map<Player, Integer> ASKED = new WeakHashMap<>();

	private static void write(RegistryFriendlyByteBuf buffer, PackDialAction action) {
		buffer.writeBlockPos(action.pack);
		buffer.writeBlockPos(action.cell);
		buffer.writeVarInt(action.which);
		buffer.writeVarInt(action.steps);
	}

	private static PackDialAction read(RegistryFriendlyByteBuf buffer) {
		return new PackDialAction(buffer.readBlockPos(), buffer.readBlockPos(), buffer.readVarInt(), buffer.readVarInt());
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	public static void register(PayloadRegistrar registrar) {
		registrar.playToServer(TYPE, CODEC, (payload, context) -> payload.apply(context.player()));
	}

	/** Turns the dial for {@code player}, if they may. Returns whether it moved. */
	public boolean apply(Player player) {
		if (!(player.level() instanceof ServerLevel world) || player.isSpectator() || !player.mayBuild()
			|| !AllItems.WRENCH.isIn(player.getMainHandItem()) || !world.isLoaded(pack) || !world.mayInteract(player, pack)
			|| !(world.getBlockEntity(pack) instanceof PackedEngineBlockEntity engine) || engine.casing() == null)
			return false;
		Vec3 part = PackAim.box(engine.casing()
			.origin(pack, engine.size()), engine.size()
				.divisor(), cell)
			.getCenter();
		int now = world.getServer()
			.getTickCount();
		if (player.getEyePosition()
			.distanceToSqr(part) > REACH * REACH || Integer.valueOf(now)
				.equals(ASKED.put(player, now)))
			return false;
		return turn(world, engine, cell, which, steps);
	}

	/** Server only: turns one dial of the design's block at {@code cell}, whoever asks. Returns whether it moved. */
	public static boolean turn(Level world, PackedEngineBlockEntity pack, BlockPos cell, int which, int steps) {
		PackedDesign design = pack.currentDesign();
		if (design == null || steps == 0)
			return false;
		// The engine's own level while it runs; one that will not start is worked on in a level made for the purpose
		PackedEngine engine = pack.engine();
		DesignLevel idle = engine == null ? new DesignLevel(PackedEngine.CORNER, world) : null;
		if (idle != null)
			design.fill(idle, PackedEngine.CORNER, world);
		Level bench = idle != null ? idle : engine.level();
		List<BlockPos> blocks = PackService.blocks(design);
		try {
			BlockPos at = PackedEngine.CORNER.offset(cell);
			if (!blocks.contains(at) || !DesignerDials.move(bench, at, which, steps))
				return false;
			pack.serviced(PackedDesign.capture(bench, blocks));
			return true;
		} finally {
			if (idle != null)
				idle.forget();
		}
	}
}
