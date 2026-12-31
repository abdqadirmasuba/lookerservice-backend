package com.lookerservice.platform.settings;

import com.lookerservice.platform.settings.models.Setting;

/** Reads the current value of a setting. */
public interface SettingsApi {

	String text(Setting setting);

	long number(Setting setting);

	boolean flag(Setting setting);

}
