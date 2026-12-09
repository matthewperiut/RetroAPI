package com.periut.retrotweaks.config;

import com.periut.retroapi.config.RetroConfig;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The small public face of RetroTweaks' config for OTHER mods (modpacks), by dotted path - e.g.
 * {@code "gameplay.sprintingInNewWorlds"}. Safe to call before RetroTweaks has loaded its config: pack
 * defaults are queued and applied the moment it does.
 *
 * <pre>{@code
 * RetroTweaksConfig.setPackDefault("gameplay.sprintingInNewWorlds", true);
 * }</pre>
 */
public final class RetroTweaksConfig {

	private RetroTweaksConfig() {}

	private static final Map<String, Object> PENDING = new LinkedHashMap<>();

	/** Whether the player has ever chosen this option's value themselves; false before load or if unknown. */
	public static synchronized boolean isUserSet(String dottedPath) {
		RetroConfig config = ConfigManager.config();
		return config != null && config.isUserSet(dottedPath);
	}

	/**
	 * Makes {@code value} this option's value unless the player has chosen one; never marks it
	 * user-set. Call every launch. See {@link RetroConfig#setPackDefault}.
	 */
	public static synchronized void setPackDefault(String dottedPath, Object value) {
		RetroConfig config = ConfigManager.config();
		if (config == null) {
			PENDING.put(dottedPath, value);
		} else {
			config.setPackDefault(dottedPath, value);
		}
	}

	/** Called by {@link ConfigManager#load()} once the config exists. */
	static synchronized void applyPending() {
		RetroConfig config = ConfigManager.config();
		PENDING.forEach(config::setPackDefault);
		PENDING.clear();
	}
}
