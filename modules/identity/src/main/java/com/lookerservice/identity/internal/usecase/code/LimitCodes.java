package com.lookerservice.identity.internal.usecase.code;

import org.springframework.stereotype.Component;

import com.lookerservice.identity.internal.domain.Contact;
import com.lookerservice.identity.internal.domain.IdentityLimits;
import com.lookerservice.platform.ratelimits.RateLimitsApi;

/** Stops someone from flooding a person with codes. */
@Component
public class LimitCodes {

	private final RateLimitsApi rateLimits;

	public LimitCodes(RateLimitsApi rateLimits) {
		this.rateLimits = rateLimits;
	}

	public void execute(Contact contact, String ip) {
		rateLimits.check(IdentityLimits.CODES_PER_IP, ip);
		rateLimits.check(IdentityLimits.CODES_PER_CONTACT, contact.value());
	}

}
