package com.createengines.client.designer;

import java.util.ArrayList;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.createengines.registry.CELang;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/**
 * The problems of the build as rows of the pane: pointing at one marks its blocks in the view and says what to do, clicking one
 * brings them into view and keeps them marked, and the wheel goes through more than fit.
 */
final class DesignerIssueList {

	private static final int LINE = 9;
	/** Most lines a row's words take. */
	private static final int LINES = 3;
	/** Left of a row's words: the bar of its severity and a gap. */
	private static final int BAR = 5;

	private record Row(DesignerIssue issue, int top, int bottom) {
	}

	private List<DesignerIssue> issues = List.of();
	private final List<Row> rows = new ArrayList<>();
	/** The first issue shown. */
	private int first;
	/** The issue picked, by what it says, so that it outlasts the list being made again. */
	private @Nullable String picked;
	private int x, width;

	void show(List<DesignerIssue> found) {
		issues = found;
		first = Math.max(0, Math.min(first, found.size() - 1));
		if (picked != null && chosen() == null)
			picked = null;
	}

	List<DesignerIssue> issues() {
		return issues;
	}

	/** The issue clicked or gone to by key, while it lasts. */
	@Nullable DesignerIssue chosen() {
		if (picked != null)
			for (DesignerIssue issue : issues)
				if (picked.equals(key(issue)))
					return issue;
		return null;
	}

	private static String key(DesignerIssue issue) {
		return issue.title()
			.getString();
	}

	/** The issue whose row is under the mouse, or null. */
	@Nullable DesignerIssue under(double mouseX, double mouseY) {
		if (mouseX < x || mouseX >= x + width)
			return null;
		for (Row row : rows)
			if (mouseY >= row.top() && mouseY < row.bottom())
				return row.issue();
		return null;
	}

	/** Picks an issue, or lets the picked one go when it is picked again; returns the blocks to bring into view. */
	List<BlockPos> pick(DesignerIssue issue) {
		if (key(issue).equals(picked)) {
			picked = null;
			return List.of();
		}
		picked = key(issue);
		return issue.cells();
	}

	/** On to the next issue that has blocks to show, round to the first again; returns those blocks. */
	List<BlockPos> next() {
		DesignerIssue now = chosen();
		int from = now == null ? -1 : issues.indexOf(now);
		for (int i = 1; i <= issues.size(); i++) {
			int at = Math.floorMod(from + i, issues.size());
			DesignerIssue issue = issues.get(at);
			if (issue.cells()
				.isEmpty())
				continue;
			picked = key(issue);
			if (rows.stream()
				.noneMatch(row -> row.issue() == issue))
				first = at;
			return issue.cells();
		}
		return List.of();
	}

	void scroll(double notches) {
		first = Math.max(0, Math.min(issues.size() - 1, first - (int) Math.signum(notches)));
	}

	/** Draws the rows from {@code y} down to no lower than {@code bottom}; returns where they ended. */
	int render(GuiGraphics graphics, Font font, int left, int y, int wide, int bottom, double mouseX, double mouseY) {
		x = left;
		width = wide;
		rows.clear();
		int at = y;
		int shown = first;
		for (; shown < issues.size(); shown++) {
			DesignerIssue issue = issues.get(shown);
			List<FormattedCharSequence> words = font.split(issue.title(), wide - BAR);
			int lines = Math.min(LINES, words.size());
			// Room is kept for the line that says more follow
			int kept = shown < issues.size() - 1 ? LINE : 0;
			if (at + lines * LINE > bottom - kept) {
				lines = (bottom - kept - at) / LINE;
				if (lines < 1 || !rows.isEmpty())
					break;
			}
			int end = at + lines * LINE;
			rows.add(new Row(issue, at - 1, end + 1));
			boolean marked = issue == chosen() || mouseX >= x && mouseX < x + width && mouseY >= at - 1 && mouseY < end + 1;
			if (marked)
				graphics.fill(x - 2, at - 1, x + wide + 1, end, 0x30FFFFFF);
			graphics.fill(x, at, x + 2, end - 1, issue.severity().colour);
			int colour = marked || issue.severity() != DesignerIssue.Severity.NOTE ? DesignerSkin.TEXT : DesignerSkin.DIM;
			boolean more = words.size() > lines;
			for (int line = 0; line < lines; line++) {
				// The last line of words that go on stops short, so the dots after it lie over none of them
				boolean dotted = more && line == lines - 1;
				int ends = graphics.drawString(font, dotted ? shortened(font, words.get(line), wide - BAR - font.width("..."))
					: words.get(line), x + BAR, at + line * LINE, colour, false);
				if (dotted)
					graphics.drawString(font, "...", ends, at + line * LINE, DesignerSkin.DIM, false);
			}
			at = end + 3;
		}
		int hidden = issues.size() - shown + first;
		if (hidden > 0 && at + LINE <= bottom + 2) {
			DesignerSkin.cut(graphics, font, CELang.translate("designer.issue.more", hidden)
				.component(), x + BAR, at, wide - BAR, DesignerSkin.DIM);
			at += LINE + 2;
		}
		return at;
	}

	/** A line of a row's words cut to {@code wide} pixels, in the order it is drawn in. */
	private static FormattedCharSequence shortened(Font font, FormattedCharSequence line, int wide) {
		return sink -> {
			float[] taken = {0};
			return line.accept((index, style, letter) -> {
				taken[0] += font.width(FormattedCharSequence.codepoint(letter, style));
				return taken[0] <= wide && sink.accept(index, style, letter);
			});
		};
	}

	/** What the row under the mouse says in full, or nothing off the rows. */
	List<Component> tooltip(double mouseX, double mouseY) {
		DesignerIssue issue = under(mouseX, mouseY);
		List<Component> said = new ArrayList<>();
		if (issue == null)
			return said;
		said.add(issue.title());
		said.addAll(issue.detail());
		if (!issue.cells()
			.isEmpty())
			said.add(CELang.translate("designer.issue.find")
				.component());
		return said;
	}
}
