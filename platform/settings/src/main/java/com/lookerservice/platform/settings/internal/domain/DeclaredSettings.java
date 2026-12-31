package com.lookerservice.platform.settings.internal.domain;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import com.lookerservice.platform.settings.models.Setting;

/** Every setting the modules have declared, sorted by key. */
@Component
public class DeclaredSettings {

	private final List<Setting> settings;

	public DeclaredSettings(ObjectProvider<Setting> settings) {
		this.settings = settings.stream().sorted(Comparator.comparing(Setting::key)).toList();
	}

	public List<Setting> all() {
		return settings;
	}

	public Optional<Setting> find(String key) {
		return settings.stream().filter(setting -> setting.key().equals(key)).findFirst();
	}

}
