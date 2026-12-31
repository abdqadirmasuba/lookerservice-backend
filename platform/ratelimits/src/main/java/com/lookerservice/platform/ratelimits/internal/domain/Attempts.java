package com.lookerservice.platform.ratelimits.internal.domain;

import java.time.Duration;
import java.time.OffsetDateTime;

import com.lookerservice.platform.ratelimits.models.RateLimit;

/** How often something was tried, and when counting starts again. */
public record Attempts(int count, OffsetDateTime endsAt) {

	public boolean exceed(RateLimit limit) {
		return count > limit.max();
	}

	public Duration timeLeft(OffsetDateTime now) {
		return Duration.between(now, endsAt);
	}

}
