package com.lookerservice.offering.internal.domain;

import java.time.Duration;

import com.lookerservice.platform.ratelimits.models.RateLimit;

public final class OfferingLimits {

	/** Staff read every suggestion. */
	public static final RateLimit SUGGESTIONS = new RateLimit("offering.suggestion", 20, Duration.ofDays(1));

	public static final int SERVICES_PER_PROVIDER = 30;

	private OfferingLimits() {
	}

}
