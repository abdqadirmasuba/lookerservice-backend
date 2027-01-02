package com.lookerservice.platform.audit.internal.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.lookerservice.platform.security.models.Permission;

@Configuration(proxyBeanMethods = false)
class AuditPermissions {

	@Bean
	Permission auditRead() {
		return new Permission("audit.read", "Search the audit log");
	}

}
