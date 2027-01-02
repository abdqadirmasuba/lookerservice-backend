package com.lookerservice.catalog.internal.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.lookerservice.platform.security.models.Permission;

@Configuration(proxyBeanMethods = false)
class CatalogPermissions {

	@Bean
	Permission catalogWrite() {
		return new Permission("catalog.write", "Add, change, merge and retire services");
	}

	@Bean
	Permission suggestionsDecide() {
		return new Permission("suggestions.decide", "Approve, merge or reject services that providers suggest");
	}

}
