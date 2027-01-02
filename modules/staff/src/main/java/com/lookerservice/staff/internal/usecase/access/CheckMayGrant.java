package com.lookerservice.staff.internal.usecase.access;

import org.springframework.stereotype.Component;

import com.lookerservice.platform.errors.ApiException;
import com.lookerservice.platform.security.SecurityApi;
import com.lookerservice.staff.internal.domain.Access;

/** Stops someone from giving, or taking away, more than they may do themselves. */
@Component
public class CheckMayGrant {

	private final SecurityApi security;
	private final FindAccess findAccess;

	public CheckMayGrant(SecurityApi security, FindAccess findAccess) {
		this.security = security;
		this.findAccess = findAccess;
	}

	public void execute(Access access) {
		if (!findAccess.execute(security.requireAccount().id()).covers(access)) {
			throw ApiException.forbidden("not_enough_permission", "This needs permissions that you do not have yourself.");
		}
	}

}
