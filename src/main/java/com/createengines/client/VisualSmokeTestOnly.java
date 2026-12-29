package com.createengines.client;

import java.util.LinkedHashMap;
import java.util.Map;

/** The parts of {@link VisualSmokeTest} that can be run alone, each asked for by its own property (gradle {@code -PsmokeWear} and so on). */
final class VisualSmokeTestOnly {

	/** Run only the benchtop designer's screen (gradle {@code -PsmokeDesigner}), in the states a player meets. */
	private static final String DESIGNER_ONLY = "create_engines.visualSmokeTest.designer";

	/** Run only the packed engines with other mods' blocks in them (gradle {@code runVisualSmokeTestPacks}). */
	private static final String PACKS_ONLY = "create_engines.visualSmokeTest.packs";

	private static final Map<String, Runnable> PARTS = new LinkedHashMap<>();

	static {
		PARTS.put(VisualSmokeTest.ROTARY_ONLY, () -> VisualSmokeTestScenes.rotaryBench(100));
		PARTS.put(VisualSmokeTest.PUSHRODS_ONLY, () -> VisualSmokeTestScenes.pushrods(60));
		PARTS.put(VisualSmokeTest.CASINGS_ONLY, () -> VisualSmokeTestScenes.casings(60));
		PARTS.put(VisualSmokeTest.REFINERY_ONLY, () -> VisualSmokeTestScenes.refinery(60));
		PARTS.put(DESIGNER_ONLY, () -> VisualSmokeTestDesigner.run(60));
		PARTS.put(PACKS_ONLY, () -> VisualSmokeTestPacks.run(60));
		PARTS.put(VisualSmokeTest.RAIN_CAP_ONLY, () -> VisualSmokeTestScenes.rainCap(60));
		PARTS.put(VisualSmokeTest.WINDOW_ONLY, () -> VisualSmokeTestScenes.windowCasing(60));
		PARTS.put(VisualSmokeTest.EFFECTS_ONLY, () -> VisualSmokeTestEffects.effects(60));
		PARTS.put(VisualSmokeTest.WEAR_ONLY, () -> VisualSmokeTestEffects.wear(60));
		PARTS.put(VisualSmokeTest.NEW_PARTS_ONLY, () -> VisualSmokeTestScenes.newParts(100));
		PARTS.put(VisualSmokeTestTwoStroke.ONLY, () -> VisualSmokeTestTwoStroke.run(100));
	}

	private VisualSmokeTestOnly() {
	}

	/** Sets out the one part that was asked for; false when none was, so everything is to be run. */
	static boolean run() {
		for (Map.Entry<String, Runnable> part : PARTS.entrySet())
			if (Boolean.getBoolean(part.getKey())) {
				part.getValue()
					.run();
				return true;
			}
		return false;
	}
}
