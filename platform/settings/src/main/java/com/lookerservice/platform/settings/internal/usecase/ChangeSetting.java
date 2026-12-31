package com.lookerservice.platform.settings.internal.usecase;

import java.util.Map;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.platform.audit.AuditApi;
import com.lookerservice.platform.errors.ApiException;
import com.lookerservice.platform.security.SecurityApi;
import com.lookerservice.platform.settings.internal.domain.CurrentSetting;
import com.lookerservice.platform.settings.internal.domain.DeclaredSettings;
import com.lookerservice.platform.settings.internal.persistence.SettingRepository;

@Component
public class ChangeSetting {

	private final DeclaredSettings declared;
	private final SettingRepository stored;
	private final ReadSetting readSetting;
	private final AuditApi audit;
	private final SecurityApi security;

	public ChangeSetting(DeclaredSettings declared, SettingRepository stored, ReadSetting readSetting, AuditApi audit,
			SecurityApi security) {
		this.declared = declared;
		this.stored = stored;
		this.readSetting = readSetting;
		this.audit = audit;
		this.security = security;
	}

	@Transactional
	public CurrentSetting execute(String key, String value) {
		var setting = declared.find(key)
				.orElseThrow(() -> ApiException.notFound("setting_not_found", "This setting does not exist."));
		if (!setting.type().accepts(value)) {
			throw ApiException.invalid("setting_value_invalid", "This value does not fit the setting.");
		}
		var before = readSetting.execute(setting);
		stored.save(key, value, security.requireAccount().id());
		audit.record("setting.changed", "setting", key, Map.of("value", before), Map.of("value", value));
		return CurrentSetting.of(setting, value);
	}

}
