package com.createengines.content.head;

/**
 * Which of the head's block models shows the parts fitted to it. Shared by the mod's own blockstates (data generation) and the
 * heads a KubeJS script makes, so both draw an injector or a plug the same way.
 */
public final class HeadModels {

	private HeadModels() {
	}

	/**
	 * The model's name after {@code block_} ({@code injector_assist_plug}), or an empty string for a bare head. An assist
	 * counts only with an injector and a coil only with a plug; a plasma injector replaces the plug and takes no coil.
	 */
	public static String suffix(boolean injector, boolean plug, boolean assist, boolean coil, boolean plasma) {
		String fuel = injector ? assist ? "injector_assist" : "injector" : "";
		String spark = !plug ? "" : plasma ? "plasma" : coil ? "plug_coil" : "plug";
		return fuel.isEmpty() ? spark : spark.isEmpty() ? fuel : fuel + "_" + spark;
	}
}
