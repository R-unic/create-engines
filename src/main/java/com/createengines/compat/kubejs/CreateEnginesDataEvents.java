package com.createengines.compat.kubejs;

import dev.latvian.mods.kubejs.event.EventHandler;

/**
 * The script event that writes data, in the {@link CreateEnginesEvents} group. Its own type because the Forge 1.20.1 build,
 * which has no data maps, leaves it out.
 * <pre>
 * CreateEnginesEvents.data(event => { event.fuel('mymod:rocket_fuel', { energy_per_mb: 48, ... }) })
 * </pre>
 */
public interface CreateEnginesDataEvents {

	/** The server is gathering its data, at start and at each {@code /reload}. */
	EventHandler DATA = CreateEnginesEvents.GROUP.server("data", () -> EngineDataKubeEvent.class);
}
