package com.lookerservice.platform.settings.internal.domain;

import com.lookerservice.platform.settings.models.Setting;
import com.lookerservice.platform.settings.models.SettingType;

/** A setting with the value it has now. */
public record CurrentSetting(String key, SettingType type, String value, String defaultValue, String description) {

	public static CurrentSetting of(Setting setting, String value) {
		return new CurrentSetting(setting.key(), setting.type(), value, setting.defaultValue(), setting.description());
	}

}
