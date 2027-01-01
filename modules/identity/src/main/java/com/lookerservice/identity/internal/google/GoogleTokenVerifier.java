package com.lookerservice.identity.internal.google;

import java.util.List;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

import com.lookerservice.identity.internal.domain.Contact;
import com.lookerservice.identity.internal.domain.GoogleProfile;
import com.lookerservice.platform.errors.ApiException;

/**
 * Checks the ID token that the website or mobile app received from Google. Both send it to the same
 * endpoint; the only difference is the client ID it was made for.
 */
public class GoogleTokenVerifier {

	private static final Set<String> ISSUERS = Set.of("https://accounts.google.com", "accounts.google.com");

	private final JwtDecoder decoder;
	private final boolean enabled;

	public GoogleTokenVerifier(NimbusJwtDecoder decoder, List<String> clientIds) {
		decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(new JwtTimestampValidator(),
				new JwtClaimValidator<Object>("iss", issuer -> issuer != null && ISSUERS.contains(issuer.toString())),
				new JwtClaimValidator<List<String>>("aud",
						audience -> audience != null && audience.stream().anyMatch(clientIds::contains))));
		this.decoder = decoder;
		this.enabled = !clientIds.isEmpty();
	}

	public GoogleProfile verify(String idToken) {
		if (!enabled) {
			throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "google_not_available",
					"Google sign-in is not available right now.");
		}
		var token = decode(idToken);
		if (!Boolean.parseBoolean(String.valueOf(token.getClaims().get("email_verified")))) {
			throw refused();
		}
		return new GoogleProfile(token.getSubject(), Contact.email(token.getClaimAsString("email")),
				token.getClaimAsString("given_name"), token.getClaimAsString("family_name"));
	}

	private Jwt decode(String idToken) {
		try {
			return decoder.decode(idToken);
		}
		catch (BadJwtException ex) {
			throw refused();
		}
	}

	private static ApiException refused() {
		return new ApiException(HttpStatus.UNAUTHORIZED, "google_sign_in_failed",
				"We could not confirm your Google account. Please try again.");
	}

}
