package com.lookerservice.identity.internal.usecase.account;

import java.util.UUID;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.lookerservice.identity.internal.domain.IdentityLimits;
import com.lookerservice.identity.internal.google.GoogleTokenVerifier;
import com.lookerservice.identity.internal.persistence.UserRepository;
import com.lookerservice.platform.errors.ApiException;
import com.lookerservice.platform.ratelimits.RateLimitsApi;

/** Asks a signed-in user to prove it is really them before something important. */
@Component
public class ConfirmPerson {

	private final RateLimitsApi rateLimits;
	private final UserRepository users;
	private final PasswordEncoder encoder;
	private final GoogleTokenVerifier google;

	public ConfirmPerson(RateLimitsApi rateLimits, UserRepository users, PasswordEncoder encoder,
			GoogleTokenVerifier google) {
		this.rateLimits = rateLimits;
		this.users = users;
		this.encoder = encoder;
		this.google = google;
	}

	/** Needs the password, or a new Google ID token from the linked Google account. Give null for the other. */
	public void execute(UUID userId, String password, String googleIdToken) {
		rateLimits.check(IdentityLimits.PASSWORD_CHECKS, userId.toString());
		var user = users.find(userId).orElseThrow(ConfirmPerson::notConfirmed);
		var confirmed = password != null
				? user.passwordHash() != null && encoder.matches(password, user.passwordHash())
				: googleIdToken != null && google.verify(googleIdToken).googleId().equals(user.googleId());
		if (!confirmed) {
			throw notConfirmed();
		}
	}

	private static ApiException notConfirmed() {
		return ApiException.forbidden("not_confirmed", "We could not confirm that it is you. Check your password.");
	}

}
