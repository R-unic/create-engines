package com.createengines.client.designer;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.jetbrains.annotations.Nullable;

import com.createengines.content.pack.designer.DesignerWear;
import com.createengines.registry.CELang;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

/** What the designer says of the parts that want servicing: what is the matter with each, and what sets it right. */
final class DesignerWearText {

	private DesignerWearText() {
	}

	/** Parts alike are one line: the same kind, cured the same way. */
	private record Alike(DesignerWear.Kind kind, boolean kit) {
	}

	private static Component text(String key, Object... args) {
		return CELang.translate("designer.wear." + key, args)
			.component();
	}

	private static Component name(DesignerWear.Kind kind) {
		return text(kind.name()
			.toLowerCase(Locale.ROOT));
	}

	private static Component line(DesignerWear worst, int count) {
		Component said = name(worst.kind());
		int percent = (int) Math.round(worst.wear() * 100);
		if (count > 1)
			said = worst.kind()
				.failure() ? text("many", count, said) : text("worn.many", count, said, percent);
		else if (!worst.kind()
			.failure())
			said = text("worn", said, percent);
		return text(worst.kit() ? "use_kit" : "fit_new", said);
	}

	/** The worst of the block in {@code cell}, or null when nothing there wants servicing. {@code wear} is worst first. */
	static @Nullable DesignerWear worstIn(List<DesignerWear> wear, BlockPos cell) {
		for (DesignerWear part : wear)
			if (part.cell()
				.equals(cell))
				return part;
		return null;
	}

	/** Everything that wants servicing as problems of the build, one to each kind of part: a failure stops it, wear does not. */
	static List<DesignerIssue> issues(List<DesignerWear> wear) {
		// Worst first, so the first of each kind is its worst
		Map<Alike, List<DesignerWear>> alike = new LinkedHashMap<>();
		for (DesignerWear part : wear)
			alike.computeIfAbsent(new Alike(part.kind(), part.kit()), key -> new ArrayList<>())
				.add(part);
		List<DesignerIssue> issues = new ArrayList<>();
		for (List<DesignerWear> parts : alike.values()) {
			DesignerWear worst = parts.get(0);
			Component said = line(worst, parts.size());
			issues.add(new DesignerIssue(worst.kind()
				.failure() ? DesignerIssue.Severity.ERROR : DesignerIssue.Severity.NOTE, said, List.of(), parts.stream()
					.map(DesignerWear::cell)
					.toList()));
		}
		return issues;
	}
}
