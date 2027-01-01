package com.lookerservice.identity.internal.usecase.signin;

import java.util.Optional;

import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import com.lookerservice.identity.internal.domain.GoogleProfile;
import com.lookerservice.identity.internal.domain.GoogleSignIn;
import com.lookerservice.identity.internal.domain.IdentityLimits;
import com.lookerservice.identity.internal.domain.NewUser;
import com.lookerservice.identity.internal.domain.PersonName;
import com.lookerservice.identity.internal.domain.User;
import com.lookerservice.identity.internal.google.GoogleTokenVerifier;
import com.lookerservice.identity.internal.persistence.UserRepository;
import com.lookerservice.identity.internal.usecase.signup.RecordConsent;
import com.lookerservice.platform.errors.ApiException;
import com.lookerservice.platform.ratelimits.RateLimitsApi;

/** Used by the website and the mobile app. Signs in, or signs up when the person is new. */
@Component
public class SignInWithGoogle {

	private final RateLimitsApi rateLimits;
	private final GoogleTokenVerifier verifier;
	private final TransactionTemplate transaction;
	private final UserRepository users;
	private final RecordConsent recordConsent;
	private final OpenSession openSession;

	public SignInWithGoogle(RateLimitsApi rateLimits, GoogleTokenVerifier verifier, TransactionTemplate transaction,
			UserRepository users, RecordConsent recordConsent, OpenSession openSession) {
		this.rateLimits = rateLimits;
		this.verifier = verifier;
		this.transaction = transaction;
		this.users = users;
		this.recordConsent = recordConsent;
		this.openSession = openSession;
	}

	/** @param consented whether the person accepted the terms; needed only for a new account */
	public GoogleSignIn execute(String idToken, boolean consented, String device, String ip) {
		rateLimits.check(IdentityLimits.SIGN_IN_PER_IP, ip);
		var google = verifier.verify(idToken);
		return transaction.execute(status -> {
			var known = findKnown(google);
			var user = known.orElseGet(() -> create(google, consented));
			return new GoogleSignIn(openSession.execute(user.id(), device), known.isEmpty());
		});
	}

	private Optional<User> findKnown(GoogleProfile google) {
		var linked = users.findByGoogleId(google.googleId());
		if (linked.isPresent()) {
			return linked;
		}
		// Both sides have confirmed this email, so it is the same person.
		var sameEmail = users.find(google.email());
		sameEmail.ifPresent(user -> users.linkGoogle(user.id(), google.googleId()));
		return sameEmail;
	}

	private User create(GoogleProfile google, boolean consented) {
		if (!consented) {
			throw ApiException.invalid("consent_required", "Please accept the terms to create your account.");
		}
		var email = google.email().value();
		var firstName = google.firstName() == null ? email.substring(0, email.indexOf('@')) : google.firstName();
		var name = new PersonName(firstName, google.lastName());
		var user = users.add(new NewUser(email, null, null, google.googleId(), name.first(), name.last()));
		recordConsent.execute(user.id());
		return user;
	}

}
