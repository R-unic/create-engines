package com.createengines.client.smoke;

import com.createengines.smoke.SmokeReport;

/**
 * The port's stand-in for the main build's RecipeViewerAudit, which checks JEI's and EMI's pages when a compatibility row
 * loads one. The port has no recipe viewer plugin until wave 6 (docs/ROADMAP-3.0.md, "Forge 1.20.1 port"), so this does
 * what the main build's class does with no viewer loaded: nothing, but for failing a row that is meant to test a viewer.
 * Replaced by the ported class when wave 6 carries the plugins.
 */
final class RecipeViewerAudit {
	private RecipeViewerAudit() {
	}

	static void run(SmokeReport report) {
		String required = System.getProperty("create_engines.smokeAudit.requireViewer");
		if (required != null)
			report.check("compat", required + " is loaded in the row that is meant to test it", false,
				"the port does not carry the " + required + " plugin yet (wave 6)");
	}
}
