package com.lookerservice.platform.security.internal.config;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import com.lookerservice.platform.security.internal.domain.TokenClaims;

/** One server both signs and checks the tokens, so a single shared secret is enough. */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(SecurityProperties.class)
class TokenConfiguration {

	private static final Logger log = LoggerFactory.getLogger(TokenConfiguration.class);

	private static final int MINIMUM_SECRET_BYTES = 32;

	@Bean
	SecretKey tokenKey(SecurityProperties properties) {
		byte[] secret = properties.tokenSecret().getBytes(StandardCharsets.UTF_8);
		if (secret.length == 0) {
			log.info("No token secret is set, so access tokens stop working when the app restarts");
			secret = new byte[MINIMUM_SECRET_BYTES];
			new SecureRandom().nextBytes(secret);
		}
		if (secret.length < MINIMUM_SECRET_BYTES) {
			throw new IllegalStateException("lookerservice.security.token-secret needs at least 32 characters");
		}
		return new SecretKeySpec(secret, "HmacSHA256");
	}

	@Bean
	JwtEncoder jwtEncoder(SecretKey tokenKey) {
		return NimbusJwtEncoder.withSecretKey(tokenKey).algorithm(MacAlgorithm.HS256).build();
	}

	@Bean
	JwtDecoder jwtDecoder(SecretKey tokenKey) {
		var decoder = NimbusJwtDecoder.withSecretKey(tokenKey).macAlgorithm(MacAlgorithm.HS256).build();
		decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(TokenClaims.ISSUER));
		return decoder;
	}

}
