package com.lookerservice.staff.internal.usecase.signin;

import java.util.UUID;

import org.springframework.stereotype.Component;

import com.lookerservice.platform.security.SecurityApi;
import com.lookerservice.platform.security.models.AccessToken;
import com.lookerservice.staff.internal.domain.DeclaredPermissions;
import com.lookerservice.staff.internal.usecase.access.FindAccess;

/** The access token holds the permissions of this moment. A change reaches it at the next refresh. */
@Component
public class IssueStaffToken {

	private final SecurityApi security;
	private final FindAccess findAccess;
	private final DeclaredPermissions permissions;

	public IssueStaffToken(SecurityApi security, FindAccess findAccess, DeclaredPermissions permissions) {
		this.security = security;
		this.findAccess = findAccess;
		this.permissions = permissions;
	}

	public AccessToken execute(UUID staffId, UUID sessionId) {
		return security.tokenForStaff(staffId, sessionId, permissions.codes(findAccess.execute(staffId)));
	}

}
