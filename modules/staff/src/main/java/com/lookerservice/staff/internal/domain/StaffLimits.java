package com.lookerservice.staff.internal.domain;

import java.time.Duration;

import com.lookerservice.platform.ratelimits.models.RateLimit;

/** How often people can try. */
public final class StaffLimits {

	/** One person guessing one account is stopped early, without locking the real owner out elsewhere. */
	public static final RateLimit SIGN_IN = new RateLimit("staff.sign-in.email-ip", 10, Duration.ofMinutes(15));
	public static final RateLimit SIGN_IN_PER_EMAIL = new RateLimit("staff.sign-in.email", 30, Duration.ofHours(1));
	public static final RateLimit SIGN_IN_PER_IP = new RateLimit("staff.sign-in.ip", 50, Duration.ofMinutes(15));

	/** Only someone who has the password or a link gets this far. */
	public static final RateLimit SECOND_FACTOR = new RateLimit("staff.second-factor", 10, Duration.ofMinutes(15));

	public static final RateLimit PASSWORD_CHECKS = new RateLimit("staff.password-check", 10, Duration.ofMinutes(15));
	public static final RateLimit RESETS_PER_EMAIL = new RateLimit("staff.reset.email", 5, Duration.ofHours(1));
	public static final RateLimit LINKS_PER_IP = new RateLimit("staff.link.ip", 30, Duration.ofMinutes(15));

	private StaffLimits() {
	}

}
