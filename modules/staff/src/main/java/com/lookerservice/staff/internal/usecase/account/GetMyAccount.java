package com.lookerservice.staff.internal.usecase.account;

import org.springframework.stereotype.Component;

import com.lookerservice.platform.errors.ApiException;
import com.lookerservice.platform.security.SecurityApi;
import com.lookerservice.staff.internal.domain.DeclaredPermissions;
import com.lookerservice.staff.internal.domain.MyStaffAccount;
import com.lookerservice.staff.internal.persistence.RecoveryCodeRepository;
import com.lookerservice.staff.internal.persistence.StaffRepository;
import com.lookerservice.staff.internal.usecase.access.FindAccess;

@Component
public class GetMyAccount {

	private final SecurityApi security;
	private final StaffRepository staff;
	private final FindAccess findAccess;
	private final DeclaredPermissions permissions;
	private final RecoveryCodeRepository recoveryCodes;

	public GetMyAccount(SecurityApi security, StaffRepository staff, FindAccess findAccess,
			DeclaredPermissions permissions, RecoveryCodeRepository recoveryCodes) {
		this.security = security;
		this.staff = staff;
		this.findAccess = findAccess;
		this.permissions = permissions;
		this.recoveryCodes = recoveryCodes;
	}

	public MyStaffAccount execute() {
		var id = security.requireAccount().id();
		var me = staff.find(id)
				.orElseThrow(() -> ApiException.notFound("staff_not_found", "This staff member does not exist."));
		return new MyStaffAccount(me, permissions.codes(findAccess.execute(id)), recoveryCodes.count(id));
	}

}
