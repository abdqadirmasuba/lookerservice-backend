package com.lookerservice.identity.internal.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

import com.lookerservice.identity.internal.google.GoogleTokenVerifier;
import com.lookerservice.platform.settings.models.Setting;
import com.lookerservice.platform.settings.models.SettingType;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(IdentityProperties.class)
class IdentityConfiguration {

	static final Setting TERMS_VERSION = new Setting("identity.terms-version", SettingType.TEXT, "1",
			"Version of the terms and data consent that new users accept");

	private static final String GOOGLE_KEYS = "https://www.googleapis.com/oauth2/v3/certs";

	@Bean
	Setting termsVersion() {
		return TERMS_VERSION;
	}

	@Bean
	GoogleTokenVerifier googleTokenVerifier(IdentityProperties properties) {
		return new GoogleTokenVerifier(NimbusJwtDecoder.withJwkSetUri(GOOGLE_KEYS).build(), properties.googleClientIds());
	}

}
