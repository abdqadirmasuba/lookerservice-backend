package com.lookerservice;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.security.interfaces.RSAPublicKey;
import java.util.Date;
import java.util.List;
import java.util.Map;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

import com.lookerservice.identity.internal.google.GoogleTokenVerifier;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;

/** Stands in for Google: signs ID tokens with its own key, and the app checks them against that key. */
@TestConfiguration(proxyBeanMethods = false)
public class TestGoogle {

	public static final String WEB = "web.apps.googleusercontent.com";
	public static final String ANDROID = "android.apps.googleusercontent.com";
	public static final String IOS = "ios.apps.googleusercontent.com";

	private static final KeyPair KEYS = createKeys();

	@Bean
	@Primary
	GoogleTokenVerifier testGoogleTokenVerifier() {
		var decoder = NimbusJwtDecoder.withPublicKey((RSAPublicKey) KEYS.getPublic()).build();
		return new GoogleTokenVerifier(decoder, List.of(WEB, ANDROID, IOS));
	}

	public static String idToken(String clientId, String googleId, String email, Map<String, Object> changes) {
		try {
			var claims = new JWTClaimsSet.Builder().issuer("https://accounts.google.com").audience(clientId)
					.subject(googleId).claim("email", email).claim("email_verified", true)
					.claim("given_name", "Amina").claim("family_name", "Nakato")
					.issueTime(new Date()).expirationTime(new Date(System.currentTimeMillis() + 3_600_000));
			changes.forEach((name, value) -> {
				if (name.equals("exp")) {
					claims.expirationTime((Date) value);
				}
				else {
					claims.claim(name, value);
				}
			});
			var token = new SignedJWT(new JWSHeader(JWSAlgorithm.RS256), claims.build());
			token.sign(new RSASSASigner(KEYS.getPrivate()));
			return token.serialize();
		}
		catch (Exception ex) {
			throw new IllegalStateException(ex);
		}
	}

	private static KeyPair createKeys() {
		try {
			var generator = KeyPairGenerator.getInstance("RSA");
			generator.initialize(2048);
			return generator.generateKeyPair();
		}
		catch (NoSuchAlgorithmException ex) {
			throw new IllegalStateException(ex);
		}
	}

}
