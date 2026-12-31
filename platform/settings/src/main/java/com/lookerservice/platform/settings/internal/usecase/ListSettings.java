package com.lookerservice.platform.settings.internal.usecase;

import java.util.List;

import org.springframework.stereotype.Component;

import com.lookerservice.platform.settings.internal.domain.CurrentSetting;
import com.lookerservice.platform.settings.internal.domain.DeclaredSettings;
import com.lookerservice.platform.settings.internal.persistence.SettingRepository;

@Component
public class ListSettings {

	private final DeclaredSettings declared;
	private final SettingRepository stored;

	public ListSettings(DeclaredSettings declared, SettingRepository stored) {
		this.declared = declared;
		this.stored = stored;
	}

	public List<CurrentSetting> execute() {
		var values = stored.findAllValues();
		return declared.all().stream()
				.map(setting -> CurrentSetting.of(setting, values.getOrDefault(setting.key(), setting.defaultValue())))
				.toList();
	}

}
