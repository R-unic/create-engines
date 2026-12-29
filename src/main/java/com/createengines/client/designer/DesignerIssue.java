package com.createengines.client.designer;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

/**
 * One thing the matter with the build on the designer.
 *
 * @param severity how much it costs
 * @param title    what it is, in a few words, for the pane and the view's caption
 * @param detail   what to do about it, a line to each, for the tooltip
 * @param cells    the blocks it is about, empty when no one block is
 */
record DesignerIssue(Severity severity, Component title, List<Component> detail, List<BlockPos> cells) {

	/** Worst first. */
	enum Severity {
		/** It will not pack or run as it stands, or a part of it does nothing. */
		ERROR(DesignerSkin.BAD),
		/** It runs, but not as it should. */
		WARNING(DesignerSkin.WARN),
		/** Worth knowing. */
		NOTE(DesignerSkin.DIM);

		final int colour;

		Severity(int colour) {
			this.colour = colour;
		}
	}
}
