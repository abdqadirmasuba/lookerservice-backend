package com.lookerservice.staff.internal.usecase.role;

import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.platform.audit.AuditApi;
import com.lookerservice.platform.errors.ApiException;
import com.lookerservice.staff.internal.persistence.RoleRepository;

@Component
public class DeleteRole {

	private final LockRoleToChange lockRoleToChange;
	private final RoleRepository roles;
	private final AuditApi audit;

	public DeleteRole(LockRoleToChange lockRoleToChange, RoleRepository roles, AuditApi audit) {
		this.lockRoleToChange = lockRoleToChange;
		this.roles = roles;
		this.audit = audit;
	}

	@Transactional
	public void execute(UUID roleId) {
		var role = lockRoleToChange.execute(roleId);
		if (roles.isUsed(roleId)) {
			throw ApiException.conflict("role_in_use", "Some staff still have this role. Give them another one first.");
		}
		roles.delete(roleId);
		audit.record("role.deleted", "role", roleId, Map.of("name", role.name(), "permissions", role.permissions()), null);
	}

}
