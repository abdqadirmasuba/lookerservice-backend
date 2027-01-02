package com.lookerservice.staff.internal.usecase.management;

import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.platform.audit.AuditApi;
import com.lookerservice.platform.errors.ApiException;
import com.lookerservice.staff.internal.domain.LinkPurpose;
import com.lookerservice.staff.internal.domain.Role;
import com.lookerservice.staff.internal.domain.StaffEmail;
import com.lookerservice.staff.internal.domain.StaffWithRoles;
import com.lookerservice.staff.internal.persistence.RoleRepository;
import com.lookerservice.staff.internal.persistence.StaffRepository;
import com.lookerservice.staff.internal.usecase.link.SendLink;

@Component
public class InviteStaff {

	private final FindRoles findRoles;
	private final StaffRepository staff;
	private final RoleRepository roles;
	private final SendLink sendLink;
	private final AuditApi audit;

	public InviteStaff(FindRoles findRoles, StaffRepository staff, RoleRepository roles, SendLink sendLink,
			AuditApi audit) {
		this.findRoles = findRoles;
		this.staff = staff;
		this.roles = roles;
		this.sendLink = sendLink;
		this.audit = audit;
	}

	@Transactional
	public StaffWithRoles execute(String email, String name, Set<UUID> roleIds) {
		var given = findRoles.execute(roleIds);
		var address = StaffEmail.normalize(email);
		if (staff.findByEmail(address).isPresent()) {
			throw ApiException.conflict("staff_exists", "There is already a staff member with this email.");
		}
		var invited = staff.add(address, name.strip());
		roles.give(invited.id(), given);
		sendLink.execute(invited, LinkPurpose.INVITATION);
		audit.record("staff.invited", "staff", invited.id(), null, Map.of("roles", given.stream().map(Role::name).toList()));
		return new StaffWithRoles(invited, given);
	}

}
