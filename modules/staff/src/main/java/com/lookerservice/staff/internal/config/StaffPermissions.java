package com.lookerservice.staff.internal.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.lookerservice.platform.security.models.Permission;

@Configuration(proxyBeanMethods = false)
class StaffPermissions {

	@Bean
	Permission staffRead() {
		return new Permission("staff.read", "See staff and roles");
	}

	@Bean
	Permission staffWrite() {
		return new Permission("staff.write", "Invite and suspend staff, and change their roles");
	}

	@Bean
	Permission rolesWrite() {
		return new Permission("roles.write", "Create, change and delete roles");
	}

}
