package com.createengines.client.designer;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

import com.createengines.config.Temperatures;
import com.createengines.content.pack.PackSize;
import com.createengines.content.pack.designer.DesignerReport;
import com.createengines.content.pack.designer.DesignerRun;
import com.createengines.engine.sim.Thermal;
import com.createengines.content.plate.MakerPlateBlockEntity;
import com.createengines.registry.CELang;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/**
 * What the designer says of the build, in the pane beside the view: the verdict in words, then the problems, each a row that finds
 * its blocks ({@link DesignerIssueList}), then a row to each figure, name on the left and value on the right. A row that would not
 * fit is left out, never drawn over what is below; all of it, in full sentences, is in the tooltip.
 */
final class DesignerPanel {

	private static final int LINE = 9;
	/** How far apart the figures stand at most, in a pane with the room. */
	private static final int LOOSE = 13;
	private static final int PAD = 3;
	/** The rows a pane has room for before they are spread out: the most an engine fills. */
	private static final int ROWS = 8;
	/** Most lines the verdict takes with anything under it. */
	private static final int VERDICT_LINES = 3;

	final int x, y, width, height;
	private final DesignerIssueList issues;

	DesignerPanel(int x, int y, int width, int height, DesignerIssueList issues) {
		this.x = x;
		this.y = y;
		this.width = width;
		this.height = height;
		this.issues = issues;
	}

	private record Row(Component name, Component value) {
	}

	private record Verdict(Component text, int colour) {
	}

	boolean holds(double mouseX, double mouseY) {
		return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
	}

	private static Component label(String key, Object... args) {
		return CELang.translate("designer.screen." + key, args)
			.component();
	}

	private Verdict verdict(DesignerReport report) {
		if (report.empty())
			return new Verdict(label("empty"), DesignerSkin.DIM);
		long errors = issues.issues()
			.stream()
			.filter(issue -> issue.severity() == DesignerIssue.Severity.ERROR)
			.count();
		if (errors > 0)
			return new Verdict(errors == 1 ? label("problem") : label("problems", errors), DesignerSkin.BAD);
		if (!report.measured())
			return new Verdict(label("measuring"), DesignerSkin.DIM);
		boolean warned = issues.issues()
			.stream()
			.anyMatch(issue -> issue.severity() == DesignerIssue.Severity.WARNING);
		return new Verdict(CELang.translate("designer.status.none")
			.component(), warned ? DesignerSkin.WARN : DesignerSkin.GOOD);
	}

	private static List<Row> rows(DesignerReport report, PackSize size, int[] box) {
		List<Row> rows = new ArrayList<>();
		if (report.empty())
			return rows;
		// The figures come first: a pane too short for every row leaves out the ones the eye can count for itself
		if (report.packs() && report.figures() != null) {
			rows.add(new Row(label("torque"), label("per_rpm", MakerPlateBlockEntity.compact(report.figures()
				.peakTorque()))));
			rows.add(new Row(label("power"), Component.literal(MakerPlateBlockEntity.compact(report.figures()
				.peakPower()) + " SU")));
			DesignerRun run = report.run(size.ordinal());
			if (run.figures() != null)
				rows.add(new Row(label("flat_out"), Component.literal(Math.round(run.held() * 100) + "%")));
			rows.add(new Row(label("fuel"), label("per_minute", fuel(report))));
		}
		if (box != null) {
			int[] cells = size.footprint(box[0], box[1], box[2]);
			rows.add(new Row(label("casing"), Component.literal(cells[0] + "x" + cells[1] + "x" + cells[2])));
		}
		if (report.packs())
			rows.add(new Row(label("shaft"), report.shaft() == null ? label("none") : side(report.shaft())));
		if (!report.gaps()
			.isEmpty())
			rows.add(new Row(label("firing"), label("firing." + evenness(report))));
		if (report.cylinders() > 0)
			rows.add(new Row(label("cylinders"), Component.literal(Integer.toString(report.cylinders()))));
		return rows;
	}

	private static String evenness(DesignerReport report) {
		return report.gaps()
			.size() == 1 ? "even" : "uneven";
	}

	/** The gaps between firings, as the Timing Tool writes them: 180° / 540°. */
	private static String gaps(DesignerReport report) {
		return report.gaps()
			.stream()
			.map(gap -> gap + "°")
			.collect(Collectors.joining(" / "));
	}

	private static String fuel(DesignerReport report) {
		return report.fuel() < 10 ? String.format(Locale.ROOT, "%.1f", report.fuel()) : Integer.toString(Math.round(report.fuel()));
	}

	static Component side(Direction side) {
		return label("side." + side.getName());
	}

	private static void rule(GuiGraphics graphics, int left, int right, int at) {
		graphics.fill(left, at, right, at + 1, 0xFF3D3933);
	}

	void render(GuiGraphics graphics, Font font, DesignerReport report, PackSize size, int[] box, double mouseX, double mouseY) {
		DesignerSkin.sunk(graphics, x, y, width, height);
		Verdict verdict = verdict(report);
		List<Row> rows = rows(report, size, box);
		int at = y + PAD, bottom = y + height - PAD, room = width - 2 * PAD;
		int lines = 0;
		for (FormattedCharSequence part : font.split(verdict.text(), room)) {
			if (at + LINE > bottom + 1 || !rows.isEmpty() && lines == VERDICT_LINES)
				break;
			graphics.drawString(font, part, x + PAD, at, verdict.colour(), false);
			at += LINE;
			lines++;
		}
		if (report.empty())
			return;
		at += 1;
		rule(graphics, x + PAD, x + width - PAD, at);
		at += 3;
		if (!issues.issues()
			.isEmpty()) {
			at = issues.render(graphics, font, x + PAD, at, room, bottom, mouseX, mouseY);
			// The figures follow only with room for a few of them: a single one under a long list says little
			if (rows.isEmpty() || at + 2 + 2 * LINE > bottom + 2)
				return;
			rule(graphics, x + PAD, x + width - PAD, at - 2);
			at += 2;
		} else
			issues.render(graphics, font, x + PAD, at, room, at, mouseX, mouseY);
		int apart = Math.max(LINE, Math.min(LOOSE, (height - 2 * PAD - LINE - 4) / ROWS));
		for (Row row : rows) {
			if (at + LINE > bottom + 2)
				break;
			int wide = font.width(row.value());
			DesignerSkin.cut(graphics, font, row.name(), x + PAD, at, room - wide - 3, DesignerSkin.DIM);
			graphics.drawString(font, row.value(), x + width - PAD - wide, at, DesignerSkin.TEXT, false);
			at += apart;
		}
	}

	/** The problem pointed at in full, or else everything the pane says. */
	List<Component> tooltip(DesignerReport report, PackSize size, int[] box, double mouseX, double mouseY) {
		List<Component> said = issues.tooltip(mouseX, mouseY);
		if (!said.isEmpty() || report.empty())
			return said;
		said = new ArrayList<>();
		said.add(verdict(report).text());
		for (DesignerIssue issue : issues.issues())
			said.add(Component.literal(" - ")
				.append(issue.title()));
		if (box != null) {
			int[] cells = size.footprint(box[0], box[1], box[2]);
			said.add(label("tip.casing", box[0] + "x" + box[1] + "x" + box[2], cells[0] + "x" + cells[1] + "x" + cells[2]));
		}
		if (report.packs())
			said.add(report.shaft() == null ? label("tip.no_shaft") : label("tip.shaft", side(report.shaft())));
		if (report.figures() != null) {
			said.add(label("tip.torque", MakerPlateBlockEntity.compact(report.figures()
				.peakTorque()), report.figures()
					.torqueRpm()));
			said.add(label("tip.power", MakerPlateBlockEntity.compact(report.figures()
				.peakPower()), report.figures()
					.powerRpm()));
			said.add(label("tip.fuel", fuel(report)));
		}
		DesignerRun run = report.run(size.ordinal());
		if (run.figures() != null) {
			said.add(label("tip.flat_out", Temperatures.format(Thermal.degrees(run.temperature())), Math.round(run.held() * 100)));
			if (run.held() < 0.97f)
				said.add(label("tip.flat_out.cool"));
		}
		if (!report.gaps()
			.isEmpty())
			said.add(label("tip.firing." + evenness(report), gaps(report)));
		return said;
	}
}
