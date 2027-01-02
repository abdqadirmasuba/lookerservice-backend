package com.lookerservice.staff.internal.usecase.role;

import java.util.Map;
import java.util.Set;
import java.util.UUID;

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
public class ChangeRole {

	private final LockRoleToChange lockRoleToChange;
	private final DeclaredPermissions declared;
	private final CheckMayGrant checkMayGrant;
	private final RoleRepository roles;
	private final AuditApi audit;

	public ChangeRole(LockRoleToChange lockRoleToChange, DeclaredPermissions declared, CheckMayGrant checkMayGrant,
			RoleRepository roles, AuditApi audit) {
		this.lockRoleToChange = lockRoleToChange;
		this.declared = declared;
		this.checkMayGrant = checkMayGrant;
		this.roles = roles;
		this.audit = audit;
	}

	@Transactional
	public Role execute(UUID roleId, String name, Set<String> permissions) {
		var before = lockRoleToChange.execute(roleId);
		declared.checkExist(permissions);
		checkMayGrant.execute(new Access(false, permissions));
		if (roles.findIdByName(name.strip()).filter(id -> !id.equals(roleId)).isPresent()) {
			throw ApiException.conflict("role_exists", "There is already a role with this name.");
		}
		roles.change(roleId, name.strip(), permissions);
		audit.record("role.changed", "role", roleId,
				Map.of("name", before.name(), "permissions", before.permissions()),
				Map.of("name", name.strip(), "permissions", permissions));
		return new Role(roleId, name.strip(), false, permissions);
	}

}
