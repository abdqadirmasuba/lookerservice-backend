package com.lookerservice.staff.internal.web;

import java.util.List;
import java.util.UUID;

import com.lookerservice.staff.internal.domain.StaffStatus;
import com.lookerservice.staff.internal.domain.StaffWithRoles;

record StaffResponse(UUID id, String name, String email, StaffStatus status, List<StaffRoleResponse> roles) {

	static StaffResponse of(StaffWithRoles person) {
		return new StaffResponse(person.staff().id(), person.staff().name(), person.staff().email(),
				person.staff().status(),
				person.roles().stream().map(role -> new StaffRoleResponse(role.id(), role.name())).toList());
	}

}
