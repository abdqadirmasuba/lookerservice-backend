package com.lookerservice.geo.internal.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.lookerservice.platform.security.models.Permission;

@Configuration(proxyBeanMethods = false)
class GeoPermissions {

	@Bean
	Permission placesWrite() {
		return new Permission("places.write", "Add and change districts and areas");
	}

}
