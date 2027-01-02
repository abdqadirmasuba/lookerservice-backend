package com.lookerservice.provider.internal.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.lookerservice.platform.security.models.Permission;

@Configuration(proxyBeanMethods = false)
class ProviderPermissions {

	@Bean
	Permission providersRead() {
		return new Permission("providers.read", "See all providers, with their contacts");
	}

	@Bean
	Permission providersModerate() {
		return new Permission("providers.moderate", "Suspend and restore providers, and clear flagged texts");
	}

}
