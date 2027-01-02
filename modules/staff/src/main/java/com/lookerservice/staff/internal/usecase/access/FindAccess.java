package com.lookerservice.staff.internal.usecase.access;

import java.util.UUID;

import org.springframework.stereotype.Component;

import com.lookerservice.staff.internal.domain.Access;
import com.lookerservice.staff.internal.domain.StaffUser;
import com.lookerservice.staff.internal.persistence.RoleRepository;
import com.lookerservice.staff.internal.persistence.StaffRepository;

@Component
public class FindAccess {

	private final StaffRepository staff;
	private final RoleRepository roles;

	public FindAccess(StaffRepository staff, RoleRepository roles) {
		this.staff = staff;
		this.roles = roles;
	}

	/** Nothing is allowed for staff who are not active. */
	public Access execute(UUID staffId) {
		return staff.find(staffId).filter(StaffUser::isActive)
				.map(found -> Access.of(roles.findByStaff(staffId)))
				.orElse(Access.NONE);
	}

}
