package com.lookerservice.staff.internal.usecase.management;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.platform.errors.ApiException;
import com.lookerservice.platform.security.SecurityApi;
import com.lookerservice.staff.internal.domain.Access;
import com.lookerservice.staff.internal.domain.StaffWithRoles;
import com.lookerservice.staff.internal.persistence.RoleRepository;
import com.lookerservice.staff.internal.persistence.StaffRepository;
import com.lookerservice.staff.internal.usecase.access.CheckMayGrant;

/** Checks that the signed-in person may change this staff member, and makes other changes wait. */
@Component
public class LockStaffToChange {

	private final SecurityApi security;
	private final StaffRepository staff;
	private final RoleRepository roles;
	private final CheckMayGrant checkMayGrant;

	public LockStaffToChange(SecurityApi security, StaffRepository staff, RoleRepository roles,
			CheckMayGrant checkMayGrant) {
		this.security = security;
		this.staff = staff;
		this.roles = roles;
		this.checkMayGrant = checkMayGrant;
	}

	/** Nobody can change themselves, so there is always a super admin left. */
	@Transactional(propagation = Propagation.MANDATORY)
	public StaffWithRoles execute(UUID staffId) {
		var me = security.requireAccount().id();
		if (me.equals(staffId)) {
			throw ApiException.forbidden("own_account", "Ask another staff member to do this for you.");
		}
		// Also locks the signed-in person: two super admins must not suspend each other at the same moment.
		staff.lock(List.of(me, staffId));
		var found = staff.find(staffId)
				.orElseThrow(() -> ApiException.notFound("staff_not_found", "This staff member does not exist."));
		var current = roles.findByStaff(staffId);
		checkMayGrant.execute(Access.of(current));
		return new StaffWithRoles(found, current);
	}

}
