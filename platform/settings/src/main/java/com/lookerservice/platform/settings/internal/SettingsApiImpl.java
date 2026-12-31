package com.lookerservice.platform.settings.internal;

import org.springframework.stereotype.Component;

import com.lookerservice.platform.settings.SettingsApi;
import com.lookerservice.platform.settings.internal.usecase.ReadSetting;
import com.lookerservice.platform.settings.models.Setting;

@Component
class SettingsApiImpl implements SettingsApi {

	private final ReadSetting readSetting;

	SettingsApiImpl(ReadSetting readSetting) {
		this.readSetting = readSetting;
	}

	@Override
	public String text(Setting setting) {
		return readSetting.execute(setting);
	}

	@Override
	public long number(Setting setting) {
		return Long.parseLong(readSetting.execute(setting));
	}

	@Override
	public boolean flag(Setting setting) {
		return Boolean.parseBoolean(readSetting.execute(setting));
	}

}
