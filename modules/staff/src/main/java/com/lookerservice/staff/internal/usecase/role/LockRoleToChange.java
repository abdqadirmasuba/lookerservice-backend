package com.lookerservice.staff.internal.usecase.role;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.platform.errors.ApiException;
import com.lookerservice.staff.internal.domain.Access;
import com.lookerservice.staff.internal.domain.Role;
import com.lookerservice.staff.internal.persistence.RoleRepository;
import com.lookerservice.staff.internal.usecase.access.CheckMayGrant;

/** Checks that the signed-in person may change this role, and makes other changes wait. */
@Component
public class LockRoleToChange {

	private final RoleRepository roles;
	private final CheckMayGrant checkMayGrant;

	public LockRoleToChange(RoleRepository roles, CheckMayGrant checkMayGrant) {
		this.roles = roles;
		this.checkMayGrant = checkMayGrant;
	}

	@Transactional(propagation = Propagation.MANDATORY)
	public Role execute(UUID roleId) {
		roles.lock(roleId);
		var role = roles.find(roleId)
				.orElseThrow(() -> ApiException.notFound("role_not_found", "This role does not exist."));
		if (role.allPermissions()) {
			throw ApiException.forbidden("role_fixed", "The super admin role cannot be changed.");
		}
		checkMayGrant.execute(Access.of(List.of(role)));
		return role;
	}

}
