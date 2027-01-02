package com.lookerservice.staff.internal.usecase.signin;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.lookerservice.platform.errors.ApiException;
import com.lookerservice.platform.ratelimits.RateLimitsApi;
import com.lookerservice.staff.internal.domain.PendingSignIn;
import com.lookerservice.staff.internal.domain.StaffEmail;
import com.lookerservice.staff.internal.domain.StaffLimits;
import com.lookerservice.staff.internal.domain.StaffUser;
import com.lookerservice.staff.internal.persistence.PendingSignInRepository;
import com.lookerservice.staff.internal.persistence.StaffRepository;

/** First step: the password. */
@Component
public class StartSignIn {

	private final RateLimitsApi rateLimits;
	private final StaffRepository staff;
	private final PasswordEncoder encoder;
	private final PendingSignInRepository signIns;
	private final String unusedHash;

	public StartSignIn(RateLimitsApi rateLimits, StaffRepository staff, PasswordEncoder encoder,
			PendingSignInRepository signIns) {
		this.rateLimits = rateLimits;
		this.staff = staff;
		this.encoder = encoder;
		this.signIns = signIns;
		this.unusedHash = encoder.encode("nobody has this password");
	}

	public PendingSignIn execute(String email, String password, String ip) {
		var address = StaffEmail.normalize(email);
		rateLimits.check(StaffLimits.SIGN_IN_PER_IP, ip);
		rateLimits.check(StaffLimits.SIGN_IN, address + " " + ip);
		rateLimits.check(StaffLimits.SIGN_IN_PER_EMAIL, address);
		var found = staff.findByEmail(address).filter(StaffUser::isActive);
		// Checked even without an account, so that the time taken does not show who works here.
		var matches = encoder.matches(password, found.map(StaffUser::passwordHash).orElse(unusedHash));
		if (found.isEmpty() || !matches) {
			throw new ApiException(HttpStatus.UNAUTHORIZED, "sign_in_failed", "The email or password is not correct.");
		}
		return signIns.add(found.get().id());
	}

}
