package com.lookerservice.staff.internal.usecase.link;

import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.platform.errors.ApiException;
import com.lookerservice.platform.ratelimits.RateLimitsApi;
import com.lookerservice.platform.security.models.SecretToken;
import com.lookerservice.staff.internal.domain.LinkPurpose;
import com.lookerservice.staff.internal.domain.StaffLimits;
import com.lookerservice.staff.internal.persistence.EmailLinkRepository;

@Component
public class CheckLink {

	private final RateLimitsApi rateLimits;
	private final EmailLinkRepository links;

	public CheckLink(RateLimitsApi rateLimits, EmailLinkRepository links) {
		this.rateLimits = rateLimits;
		this.links = links;
	}

	/** Returns whose link it is. The link keeps working until the caller deletes it. */
	@Transactional(noRollbackFor = ApiException.class)
	public UUID execute(SecretToken token, LinkPurpose purpose, String ip) {
		rateLimits.check(StaffLimits.LINKS_PER_IP, ip);
		return links.lock(token, purpose).orElseThrow(
				() -> ApiException.invalid("link_invalid", "This link no longer works. Ask for a new one."));
	}

}
