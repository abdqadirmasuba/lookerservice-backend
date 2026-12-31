package com.lookerservice.platform.ratelimits;

import com.lookerservice.platform.ratelimits.models.RateLimit;

/** Stops the same person, phone number or address from doing something too often. */
public interface RateLimitsApi {

	/**
	 * Counts one attempt, and answers with a 429 error once there were too many. The attempt stays
	 * counted even when the caller's own transaction fails.
	 *
	 * @param subject who or what is limited, such as an IP address or phone number; only a hash is stored
	 */
	void check(RateLimit limit, String subject);

}
