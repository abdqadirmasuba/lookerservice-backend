package com.lookerservice.platform.ratelimits.internal;

import org.springframework.stereotype.Component;

import com.lookerservice.platform.ratelimits.RateLimitsApi;
import com.lookerservice.platform.ratelimits.internal.usecase.CheckRateLimit;
import com.lookerservice.platform.ratelimits.models.RateLimit;

@Component
class RateLimitsApiImpl implements RateLimitsApi {

	private final CheckRateLimit checkRateLimit;

	RateLimitsApiImpl(CheckRateLimit checkRateLimit) {
		this.checkRateLimit = checkRateLimit;
	}

	@Override
	public void check(RateLimit limit, String subject) {
		checkRateLimit.execute(limit, subject);
	}

}
