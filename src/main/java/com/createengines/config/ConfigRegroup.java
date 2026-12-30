package com.createengines.config;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.slf4j.Logger;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.core.UnmodifiableConfig;
import com.mojang.logging.LogUtils;

/**
 * Moves the values of a server config written before the settings were grouped by topic to their keys now. It runs on the
 * file as read, before the game corrects it against the spec (which would drop a key it does not know and put its default in
 * the new one), so it covers every place that file can be: {@code config}, a world's {@code serverconfig} and a copy made
 * from a modpack's default configs. The game keeps a backup of the file as it was.
 * <p>
 * {@code ModConfigSpecMixin} calls {@link #beforeCorrect}.
 */
public final class ConfigRegroup {

	private static final Logger LOGGER = LogUtils.getLogger();

	private static Object spec;
	private static Map<String, Object> defaults = Map.of();

	private ConfigRegroup() {
	}

	/**
	 * Names the spec whose files are regrouped.
	 *
	 * @param byPath every setting's default by its dotted path, in the order the file lists them
	 */
	static void watch(Object watched, Map<String, Object> byPath) {
		spec = watched;
		defaults = byPath;
	}

	/** Called with every config a spec is about to correct; only the watched spec's is touched. */
	public static void beforeCorrect(Object correcting, CommentedConfig config) {
		if (correcting != spec)
			return;
		// Before the regrouping, which would fill in the marker and hide that the file is an older one
		Map<String, Object> changed = upgradeDefaults(config);
		if (changed.containsKey("altitude.biomeIntakeAir"))
			LOGGER.info("3.0 takes the intake air's temperature from the biome: altitude.biomeIntakeAir is now on."
				+ " Set it to false to keep engines as they ran in 2.x");
		if (changed.containsKey("limits.throttleIdleMin"))
			LOGGER.info("3.0 lets a Throttle Body shut fully: limits.throttleIdleMin is now 0. Set it to 5 to keep the old floor");
		if (regroup(config, defaults))
			LOGGER.info("Moved the server settings to their new sections; every value is kept");
	}

	/** Writes the defaults {@link ConfigCarryOver#changedDefaults} names into an older file, and marks it as done. */
	private static Map<String, Object> upgradeDefaults(CommentedConfig config) {
		Map<String, Object> changed = ConfigCarryOver.changedDefaults(key -> config.get(path(key)));
		changed.forEach((key, value) -> config.set(path(key), value));
		return changed;
	}

	/** Rewrites {@code config} if a setting in it is still under an old key, and says whether it did. */
	static boolean regroup(CommentedConfig config, Map<String, Object> byPath) {
		Optional<Map<String, Object>> now = ConfigCarryOver.regrouped(key -> {
			Object value = config.get(path(key));
			return value instanceof UnmodifiableConfig ? null : value;
		}, byPath);
		now.ifPresent(values -> {
			config.clear();
			values.forEach((key, value) -> config.set(path(key), value));
		});
		return now.isPresent();
	}

	private static List<String> path(String dotted) {
		return List.of(dotted.split("\\."));
	}
}
