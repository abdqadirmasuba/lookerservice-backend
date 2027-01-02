package com.lookerservice.staff.internal.usecase.management;

import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.platform.audit.AuditApi;
import com.lookerservice.staff.internal.domain.Role;
import com.lookerservice.staff.internal.domain.StaffWithRoles;
import com.lookerservice.staff.internal.persistence.RoleRepository;

@Component
public class ChangeStaffRoles {

	private final LockStaffToChange lockStaffToChange;
	private final FindRoles findRoles;
	private final RoleRepository roles;
	private final AuditApi audit;

	public ChangeStaffRoles(LockStaffToChange lockStaffToChange, FindRoles findRoles, RoleRepository roles,
			AuditApi audit) {
		this.lockStaffToChange = lockStaffToChange;
		this.findRoles = findRoles;
		this.roles = roles;
		this.audit = audit;
	}

	@Transactional
	public StaffWithRoles execute(UUID staffId, Set<UUID> roleIds) {
		var before = lockStaffToChange.execute(staffId);
		var given = findRoles.execute(roleIds);
		roles.give(staffId, given);
		audit.record("staff.roles_changed", "staff", staffId,
				Map.of("roles", before.roles().stream().map(Role::name).toList()),
				Map.of("roles", given.stream().map(Role::name).toList()));
		return new StaffWithRoles(before.staff(), given);
	}

}
