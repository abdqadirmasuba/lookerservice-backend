package com.lookerservice.platform.settings.internal.usecase;

import org.springframework.stereotype.Component;

import com.lookerservice.platform.settings.internal.persistence.SettingRepository;
import com.lookerservice.platform.settings.models.Setting;

@Component
public class ReadSetting {

	private final SettingRepository stored;

	public ReadSetting(SettingRepository stored) {
		this.stored = stored;
	}

	public String execute(Setting setting) {
		return stored.findValue(setting.key()).orElse(setting.defaultValue());
	}

}
