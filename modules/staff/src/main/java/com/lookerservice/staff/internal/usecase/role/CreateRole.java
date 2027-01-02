package com.lookerservice.staff.internal.usecase.role;

import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.platform.audit.AuditApi;
import com.lookerservice.platform.errors.ApiException;
import com.lookerservice.staff.internal.domain.Access;
import com.lookerservice.staff.internal.domain.DeclaredPermissions;
import com.lookerservice.staff.internal.domain.Role;
import com.lookerservice.staff.internal.persistence.RoleRepository;
import com.lookerservice.staff.internal.usecase.access.CheckMayGrant;

@Component
public class CreateRole {

	private final DeclaredPermissions declared;
	private final CheckMayGrant checkMayGrant;
	private final RoleRepository roles;
	private final AuditApi audit;

	public CreateRole(DeclaredPermissions declared, CheckMayGrant checkMayGrant, RoleRepository roles, AuditApi audit) {
		this.declared = declared;
		this.checkMayGrant = checkMayGrant;
		this.roles = roles;
		this.audit = audit;
	}

	@Transactional
	public Role execute(String name, Set<String> permissions) {
		declared.checkExist(permissions);
		checkMayGrant.execute(new Access(false, permissions));
		if (roles.findIdByName(name.strip()).isPresent()) {
			throw ApiException.conflict("role_exists", "There is already a role with this name.");
		}
		var role = roles.add(name.strip(), permissions);
		audit.record("role.created", "role", role.id(), null, Map.of("name", role.name(), "permissions", permissions));
		return role;
	}

}
