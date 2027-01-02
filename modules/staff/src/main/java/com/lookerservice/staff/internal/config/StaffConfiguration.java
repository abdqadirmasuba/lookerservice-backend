package com.lookerservice.staff.internal.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.encrypt.Encryptors;
import org.springframework.security.crypto.encrypt.TextEncryptor;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(StaffProperties.class)
class StaffConfiguration {

	private static final int MINIMUM_KEY_LENGTH = 32;
	private static final String SALT = "4c6f6f6b65725365";

	@Bean
	TextEncryptor secondFactorEncryptor(StaffProperties properties) {
		if (properties.secondFactorKey() == null || properties.secondFactorKey().length() < MINIMUM_KEY_LENGTH) {
			throw new IllegalStateException("lookerservice.staff.second-factor-key needs at least 32 characters");
		}
		return Encryptors.delux(properties.secondFactorKey(), SALT);
	}

}
