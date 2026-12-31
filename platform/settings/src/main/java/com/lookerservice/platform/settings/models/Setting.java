package com.lookerservice.platform.settings.models;

/**
 * A value staff can change without a new release. A module declares each of its settings as a bean,
 * which also makes it appear in the admin portal.
 *
 * @param key such as {@code billing.grace-days}
 * @param defaultValue used until staff change it
 * @param description shown to staff
 */
public record Setting(String key, SettingType type, String defaultValue, String description) {

	public Setting {
		if (!type.accepts(defaultValue)) {
			throw new IllegalArgumentException("The default of " + key + " is not a " + type);
		}
	}

}
