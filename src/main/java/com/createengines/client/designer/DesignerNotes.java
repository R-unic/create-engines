package com.createengines.client.designer;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import net.neoforged.neoforge.client.event.ClientChatReceivedEvent;

/**
 * What the game tells the player while the designer's screen is open, shown over its view. The line above the hotbar, where a refusal
 * and a part's own "fit the piston first" go, is behind the screen, and so is the chat with the list of missing parts.
 */
public final class DesignerNotes {

	/** How long a note stays, milliseconds. */
	private static final long STAYS = 6000;
	/** A chat line this soon after a note belongs to it: the list under "You are missing". */
	private static final long TOGETHER = 400;
	private static final int MOST_LINES = 7;

	private static final List<Component> NOTES = new ArrayList<>();
	private static long said;

	private DesignerNotes() {
	}

	public static void hear(ClientChatReceivedEvent.System event) {
		if (Minecraft.getInstance().screen instanceof BenchtopDesignerScreen)
			add(event.getMessage(), event.isOverlay(), System.currentTimeMillis());
	}

	static void add(Component message, boolean overlay, long now) {
		if (!overlay && now - said > TOGETHER)
			return;
		if (overlay) {
			NOTES.clear();
			said = now;
		}
		NOTES.add(message);
	}

	static void clear() {
		NOTES.clear();
	}

	/** Draws the note across the top of a view of this width. */
	static void render(GuiGraphics graphics, Font font, int x, int y, int width) {
		if (NOTES.isEmpty() || System.currentTimeMillis() - said > STAYS)
			return;
		List<FormattedCharSequence> lines = new ArrayList<>();
		for (Component note : NOTES)
			lines.addAll(font.split(note, width - 8));
		int shown = Math.min(MOST_LINES, lines.size());
		graphics.fill(x, y, x + width, y + shown * 9 + 5, 0xE0141216);
		graphics.fill(x, y + shown * 9 + 5, x + width, y + shown * 9 + 6, DesignerSkin.BRASS_DARK);
		for (int i = 0; i < shown; i++)
			graphics.drawString(font, lines.get(i), x + 4, y + 3 + i * 9, DesignerSkin.TEXT, false);
	}
}
