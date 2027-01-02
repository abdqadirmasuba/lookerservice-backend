package com.lookerservice.staff.internal.usecase.password;

import org.springframework.stereotype.Component;

import com.lookerservice.platform.ratelimits.RateLimitsApi;
import com.lookerservice.staff.internal.domain.LinkPurpose;
import com.lookerservice.staff.internal.domain.StaffEmail;
import com.lookerservice.staff.internal.domain.StaffLimits;
import com.lookerservice.staff.internal.domain.StaffUser;
import com.lookerservice.staff.internal.persistence.StaffRepository;
import com.lookerservice.staff.internal.usecase.link.SendLink;

@Component
public class StartPasswordReset {

	private final RateLimitsApi rateLimits;
	private final StaffRepository staff;
	private final SendLink sendLink;

	public StartPasswordReset(RateLimitsApi rateLimits, StaffRepository staff, SendLink sendLink) {
		this.rateLimits = rateLimits;
		this.staff = staff;
		this.sendLink = sendLink;
	}

	/** Says nothing when there is no such account, so that nobody can find out who works here. */
	public void execute(String email, String ip) {
		var address = StaffEmail.normalize(email);
		rateLimits.check(StaffLimits.LINKS_PER_IP, ip);
		rateLimits.check(StaffLimits.RESETS_PER_EMAIL, address);
		staff.findByEmail(address).filter(StaffUser::isActive)
				.ifPresent(found -> sendLink.execute(found, LinkPurpose.RESET_PASSWORD));
	}

}
