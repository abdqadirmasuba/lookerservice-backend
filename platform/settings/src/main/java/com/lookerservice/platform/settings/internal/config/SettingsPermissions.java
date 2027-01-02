package com.lookerservice.platform.settings.internal.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.lookerservice.platform.security.models.Permission;

@Configuration(proxyBeanMethods = false)
class SettingsPermissions {

	@Bean
	Permission settingsRead() {
		return new Permission("settings.read", "See the settings");
	}

	@Bean
	Permission settingsWrite() {
		return new Permission("settings.write", "Change the settings");
	}

}
