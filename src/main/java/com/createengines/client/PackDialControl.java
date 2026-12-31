package com.createengines.client;

import java.util.List;
import java.util.Objects;

import org.jetbrains.annotations.Nullable;

import com.createengines.content.pack.PackDialAction;
import com.createengines.content.pack.PackView;
import com.createengines.content.pack.PackedEngineBlockEntity;
import com.createengines.content.pack.designer.DesignerDials;
import com.createengines.registry.CELang;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The dials of a Packed Engine under a wrench: the action bar says the setting of the part aimed at, Ctrl and the wheel turn
 * it, as on the Benchtop Designer, and a use of the wrench moves on to a part's next dial. {@link PackAimPreview} says what is
 * aimed at. Client only.
 */
public final class PackDialControl {

	/** Ticks between two sayings of the same line, which the action bar lets fade. */
	private static final int AGAIN = 30;

	private static @Nullable PackedEngineBlockEntity pack;
	private static @Nullable BlockPos cell;
	/** Which of the aimed part's dials the wheel turns. */
	private static int dial;
	/** Notches of the wheel not yet sent, and the part of one a touchpad has scrolled. */
	private static int steps;
	private static double wheel;
	private static String said = "";
	private static int sinceSaid;

	private PackDialControl() {
	}

	/**
	 * Each tick: {@code aimed} is the pack the player holds a wrench on and {@code at} the part of it aimed at, or null for
	 * none. Returns whether that part has a dial.
	 */
	static boolean aim(@Nullable PackedEngineBlockEntity aimed, @Nullable BlockPos at) {
		if (aimed != pack || !Objects.equals(at, cell)) {
			pack = aimed;
			cell = at;
			dial = 0;
			steps = 0;
			wheel = 0;
			said = "";
		}
		List<DesignerDials.Set> dials = dials();
		if (dials.isEmpty())
			return false;
		int which = Math.floorMod(dial, dials.size());
		// One ask a tick, since the server starts the engine again for each
		if (steps != 0) {
			PacketDistributor.sendToServer(new PackDialAction(pack.getBlockPos(), cell, which, steps));
			steps = 0;
		}
		var box = dials.get(which)
			.box();
		Component line = CELang.translate(dials.size() == 1 ? "pack.dial" : "pack.dial.more", box.label, box.formatValue())
			.component();
		if (!line.getString()
			.equals(said) || ++sinceSaid >= AGAIN) {
			said = line.getString();
			sinceSaid = 0;
			Minecraft.getInstance().player.displayClientMessage(line, true);
		}
		return true;
	}

	private static List<DesignerDials.Set> dials() {
		PackView view = pack == null || cell == null ? null : pack.view();
		return view == null ? List.of() : DesignerDials.on(view.level(), cell);
	}

	/** Ctrl and the wheel turn the dial, and leave the hotbar where it is. */
	public static void onScroll(InputEvent.MouseScrollingEvent event) {
		if (!Screen.hasControlDown() || Minecraft.getInstance().screen != null || dials().isEmpty())
			return;
		wheel += event.getScrollDeltaY();
		int notches = (int) wheel;
		wheel -= notches;
		steps += notches;
		event.setCanceled(true);
	}

	/** A use of the wrench on a part with more than one dial moves on to its next. Sneaking still unpacks. */
	public static void onUse(InputEvent.InteractionKeyMappingTriggered event) {
		Minecraft minecraft = Minecraft.getInstance();
		if (!event.isUseItem() || event.getHand() != InteractionHand.MAIN_HAND || minecraft.player == null
			|| minecraft.player.isShiftKeyDown() || dials().size() < 2)
			return;
		dial++;
		event.setCanceled(true);
		event.setSwingHand(true);
	}
}
