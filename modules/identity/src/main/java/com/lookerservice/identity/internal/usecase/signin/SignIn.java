package com.lookerservice.identity.internal.usecase.signin;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.lookerservice.identity.internal.domain.Contact;
import com.lookerservice.identity.internal.domain.IdentityLimits;
import com.lookerservice.identity.internal.domain.SignedIn;
import com.lookerservice.identity.internal.domain.User;
import com.lookerservice.identity.internal.persistence.UserRepository;
import com.lookerservice.platform.errors.ApiException;
import com.lookerservice.platform.ratelimits.RateLimitsApi;

@Component
public class SignIn {

	private final RateLimitsApi rateLimits;
	private final UserRepository users;
	private final PasswordEncoder encoder;
	private final OpenSession openSession;
	private final String unusedHash;

	public SignIn(RateLimitsApi rateLimits, UserRepository users, PasswordEncoder encoder, OpenSession openSession) {
		this.rateLimits = rateLimits;
		this.users = users;
		this.encoder = encoder;
		this.openSession = openSession;
		this.unusedHash = encoder.encode("no user has this password");
	}

	public SignedIn execute(Contact contact, String password, String device, String ip) {
		rateLimits.check(IdentityLimits.SIGN_IN_PER_IP, ip);
		rateLimits.check(IdentityLimits.SIGN_IN, contact.value() + " " + ip);
		rateLimits.check(IdentityLimits.SIGN_IN_PER_CONTACT, contact.value());
		var user = users.find(contact).filter(found -> found.passwordHash() != null);
		// Checked even without a user, so that the time taken does not show who has an account.
		var matches = encoder.matches(password, user.map(User::passwordHash).orElse(unusedHash));
		if (user.isEmpty() || !matches) {
			throw new ApiException(HttpStatus.UNAUTHORIZED, "sign_in_failed",
					"The email, phone number or password is not correct.");
		}
		return openSession.execute(user.get().id(), device);
	}

}
