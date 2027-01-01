package com.lookerservice.identity.internal.domain;

import java.time.Duration;

import com.lookerservice.platform.ratelimits.models.RateLimit;

/** How often people can try. */
public final class IdentityLimits {

	public static final RateLimit CODES_PER_CONTACT = new RateLimit("identity.code.contact", 5, Duration.ofHours(1));
	public static final RateLimit CODES_PER_IP = new RateLimit("identity.code.ip", 50, Duration.ofHours(1));

	/** One person guessing one account is stopped early, without locking the real owner out elsewhere. */
	public static final RateLimit SIGN_IN = new RateLimit("identity.sign-in.contact-ip", 10, Duration.ofMinutes(15));
	public static final RateLimit SIGN_IN_PER_CONTACT = new RateLimit("identity.sign-in.contact", 50, Duration.ofHours(1));
	public static final RateLimit SIGN_IN_PER_IP = new RateLimit("identity.sign-in.ip", 100, Duration.ofMinutes(15));

	public static final RateLimit PASSWORD_CHECKS = new RateLimit("identity.password-check", 10, Duration.ofMinutes(15));

	private IdentityLimits() {
	}

}
