package com.createengines.client.smoke;

import com.createengines.smoke.SmokeReport;

import net.minecraft.core.BlockPos;

/**
 * The port's stand-in for the main build's IntegrationAudit, which checks KubeJS, CC: Tweaked, Jade and Curios when a
 * compatibility row loads them. The port has none of those integrations until wave 6 (docs/ROADMAP-3.0.md, "Forge 1.20.1
 * port"), so this does what the main build's class does when none of the mods is loaded: nothing, but for failing a row
 * that names a mod the game does not have. Replaced by the ported class when wave 6 carries the integrations.
 */
final class IntegrationAudit {

	private IntegrationAudit() {
	}

	static void run(SmokeReport report, BlockPos engine) {
		String required = System.getProperty("create_engines.smokeAudit.requireIntegration");
		if (required != null)
			report.check("compat", required + " is loaded in the row that is meant to test it", false,
				"the port does not carry the integration with " + required + " yet (wave 6)");
	}

	static void curios(SmokeReport report, int step, long frame) {
	}

	static boolean curiosSent(long frame) {
		return true;
	}
}
