package com.createengines.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

/** A server config written by 2.x takes the default 3.0 changed, once; what the player sets after that is theirs. */
class ConfigUpgradeTest {

	private static final String BIOME_AIR = "altitude.biomeIntakeAir";
	private static final String IDLE_MIN = "limits.throttleIdleMin";

	@Test
	void anOldFileWithTheOldDefaultIsTurnedOnOnce() {
		Map<String, Object> file = new HashMap<>(Map.of(BIOME_AIR, false));
		file.putAll(ConfigCarryOver.changedDefaults(file::get));
		assertEquals(true, file.get(BIOME_AIR));
		assertEquals(ConfigCarryOver.DEFAULTS, file.get("meta." + ConfigCarryOver.DEFAULTS_KEY));
		file.put(BIOME_AIR, false);
		assertTrue(ConfigCarryOver.changedDefaults(file::get)
			.isEmpty(), "a choice made in 3.0 is kept");
	}

	@Test
	void aNewFileOrOneFromBeforeTheSettingIsLeftToTheDefault() {
		assertTrue(ConfigCarryOver.changedDefaults(key -> null)
			.isEmpty());
	}

	@Test
	void anOldFileThatHadItOnIsLeftAsItIs() {
		assertTrue(ConfigCarryOver.changedDefaults(Map.<String, Object>of(BIOME_AIR, true)::get)
			.isEmpty());
	}

	@Test
	void anOldFileWithTheOldIdleFloorLetsAThrottleShutOnce() {
		Map<String, Object> file = new HashMap<>(Map.of(BIOME_AIR, true, IDLE_MIN, 5));
		file.putAll(ConfigCarryOver.changedDefaults(file::get));
		assertEquals(0, file.get(IDLE_MIN));
		file.put(IDLE_MIN, 5);
		assertTrue(ConfigCarryOver.changedDefaults(file::get)
			.isEmpty(), "a floor set in 3.0 is kept");
	}

	@Test
	void aRaisedIdleFloorIsLeftAsItIs() {
		assertTrue(ConfigCarryOver.changedDefaults(Map.<String, Object>of(IDLE_MIN, 20)::get)
			.isEmpty());
	}
}
