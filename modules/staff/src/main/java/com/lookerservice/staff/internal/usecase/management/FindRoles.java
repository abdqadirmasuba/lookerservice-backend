package com.lookerservice.staff.internal.usecase.management;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.lookerservice.platform.errors.ApiException;
import com.lookerservice.staff.internal.domain.Access;
import com.lookerservice.staff.internal.domain.Role;
import com.lookerservice.staff.internal.persistence.RoleRepository;
import com.lookerservice.staff.internal.usecase.access.CheckMayGrant;

/** Turns chosen role IDs into roles that the signed-in person may give. */
@Component
public class FindRoles {

	private final RoleRepository roles;
	private final CheckMayGrant checkMayGrant;

	public FindRoles(RoleRepository roles, CheckMayGrant checkMayGrant) {
		this.roles = roles;
		this.checkMayGrant = checkMayGrant;
	}

	public List<Role> execute(Set<UUID> roleIds) {
		var found = roles.find(roleIds);
		if (found.size() != roleIds.size()) {
			throw ApiException.invalid("role_not_found", "One of these roles does not exist.");
		}
		checkMayGrant.execute(Access.of(found));
		return found;
	}

}
