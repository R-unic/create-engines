package com.createengines.client.designer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

import com.createengines.config.Temperatures;
import com.createengines.content.crankshaft.CrankshaftBlock;
import com.createengines.content.cylinder.CylinderBlock;
import com.createengines.content.head.CylinderHeadBlock;
import com.createengines.content.pack.PackRules;
import com.createengines.content.pack.PackSize;
import com.createengines.content.pack.designer.DesignerFinding;
import com.createengines.content.pack.designer.DesignerReport;
import com.createengines.content.pack.designer.DesignerRun;
import com.createengines.content.pack.designer.DesignerWear;
import com.createengines.content.rotor.RotorHousingBlock;
import com.createengines.engine.Diagnosis;
import com.createengines.engine.sim.Thermal;
import com.createengines.engine.topology.CylinderFault;
import com.createengines.registry.CELang;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

/**
 * Everything the matter with the build, worst first, each with the blocks it is about and what to do: what the designer's report
 * and the build's own blocks say, in one list.
 */
final class DesignerIssues {

	/** Share of its power a build keeps flat out, under which it is worth saying that it runs hot. */
	private static final float RUNS_HOT = 0.97f;

	private DesignerIssues() {
	}

	private static Component issue(String key, Object... args) {
		return CELang.translate("designer.issue." + key, args)
			.component();
	}

	private static Component screen(String key, Object... args) {
		return CELang.translate("designer.screen." + key, args)
			.component();
	}

	/** One issue with a title and a line under it saying what to do. */
	private static DesignerIssue named(DesignerIssue.Severity severity, String key, List<BlockPos> cells) {
		return new DesignerIssue(severity, issue(key), List.of(issue(key + ".tip")), cells);
	}

	static List<DesignerIssue> of(DesignerReport report, List<DesignerWear> wear, DesignerViewport view, PackSize size) {
		List<DesignerIssue> found = new ArrayList<>();
		if (report.empty())
			return found;
		if (report.reason() == PackRules.Reason.NO_ENGINE) {
			found.add(missing(view));
			return found;
		}
		if (report.reason() != PackRules.Reason.NONE) {
			String reason = report.reason()
				.name()
				.toLowerCase(Locale.ROOT);
			found.add(new DesignerIssue(DesignerIssue.Severity.ERROR, CELang.translate("designer.status." + reason)
				.component(), List.of(issue(reason + ".tip")), report.offenders()));
		} else if (report.cells() < 0)
			found.add(new DesignerIssue(DesignerIssue.Severity.ERROR, screen("too_big"), List.of(issue("too_big.tip")), List.of()));
		found.addAll(DesignerWearText.issues(wear));
		faults(found, report, wear);
		if (!report.fuelled())
			found.add(named(DesignerIssue.Severity.ERROR, "no_fuel",
				view.where(state -> state.getBlock() instanceof CylinderHeadBlock || state.getBlock() instanceof RotorHousingBlock)));
		idle(found, report);
		if (report.measured() && report.figures() == null && found.stream()
			.noneMatch(one -> one.severity() == DesignerIssue.Severity.ERROR))
			found.add(named(DesignerIssue.Severity.ERROR, "no_power", List.of()));
		if (report.packs() && report.shaft() == null)
			found.add(named(DesignerIssue.Severity.WARNING, "no_shaft", List.of()));
		if (report.gaps()
			.size() > 1)
			found.add(new DesignerIssue(DesignerIssue.Severity.NOTE, issue("uneven"), List.of(screen("tip.firing.uneven", report.gaps()
				.stream()
				.map(gap -> gap + "°")
				.collect(Collectors.joining(" / ")))), view.where(state -> state.getBlock() instanceof CrankshaftBlock crank
					&& crank.isThrow())));
		DesignerRun run = report.run(size.ordinal());
		if (run.figures() != null && run.held() < RUNS_HOT)
			found.add(new DesignerIssue(DesignerIssue.Severity.NOTE, issue("hot"), List.of(
				screen("tip.flat_out", Temperatures.format(Thermal.degrees(run.temperature())), Math.round(run.held() * 100)),
				screen("tip.flat_out.cool")), view.where(state -> state.getBlock() instanceof CylinderBlock)));
		found.sort(Comparator.comparing(DesignerIssue::severity));
		return found;
	}

	/** What a build with no engine in it lacks, the first thing first. */
	private static DesignerIssue missing(DesignerViewport view) {
		boolean rotor = !view.where(state -> state.getBlock() instanceof RotorHousingBlock)
			.isEmpty();
		boolean throwSet = !view.where(state -> state.getBlock() instanceof CrankshaftBlock crank && crank.isThrow())
			.isEmpty();
		boolean cylinder = !view.where(state -> state.getBlock() instanceof CylinderBlock)
			.isEmpty();
		String key = !throwSet ? "no_throw" : !cylinder && !rotor ? "no_cylinder" : "not_working";
		return named(DesignerIssue.Severity.ERROR, key, List.of());
	}

	/** A line to each kind of cylinder fault, with every cylinder that has it. */
	private static void faults(List<DesignerIssue> found, DesignerReport report, List<DesignerWear> wear) {
		for (CylinderFault fault : CylinderFault.values()) {
			List<BlockPos> cells = new ArrayList<>();
			for (BlockPos cell : report.faulty())
				// What wear has broken is listed by its wear, with what cures it
				if (fault.in(report.faultsIn(cell)) && !(wearFault(fault) && DesignerWearText.worstIn(wear, cell) != null))
					cells.add(cell);
			if (cells.isEmpty())
				continue;
			// The goggles' own sentence says both what is wrong and what to do, so it needs no second line under it
			Component name = CELang.translate(fault.langKey())
				.component();
			found.add(new DesignerIssue(fault == CylinderFault.WARPED_HEAD ? DesignerIssue.Severity.WARNING
				: DesignerIssue.Severity.ERROR, counted(name, cells.size()), List.of(), cells));
		}
	}

	private static boolean wearFault(CylinderFault fault) {
		return switch (fault) {
			case BLOWN_GASKET, THROWN_ROD, BROKEN_HEAD, SEIZED, APEX_FAILED, WARPED_HEAD -> true;
			default -> false;
		};
	}

	/** A line to each reason a sound cylinder did not fire, with the goggles' words for what to do. */
	private static void idle(List<DesignerIssue> found, DesignerReport report) {
		Map<Diagnosis.Cause, List<BlockPos>> idle = new EnumMap<>(Diagnosis.Cause.class);
		for (DesignerFinding finding : report.findings())
			idle.computeIfAbsent(finding.cause(), cause -> new ArrayList<>())
				.add(finding.cell());
		idle.forEach((cause, cells) -> found.add(new DesignerIssue(DesignerIssue.Severity.WARNING,
			counted(CELang.translate(cause.displayKey())
				.component(), cells.size()),
			List.of(CELang.translate(cause.langKey())
				.component()),
			cells)));
	}

	private static Component counted(Component name, int count) {
		return count == 1 ? name : issue("times", name, count);
	}
}
