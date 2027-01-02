package com.lookerservice.staff.internal.usecase.management;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.staff.internal.domain.Role;
import com.lookerservice.staff.internal.domain.StaffWithRoles;
import com.lookerservice.staff.internal.persistence.RoleRepository;
import com.lookerservice.staff.internal.persistence.StaffRepository;

@Component
public class ListStaff {

	private final StaffRepository staff;
	private final RoleRepository roles;

	public ListStaff(StaffRepository staff, RoleRepository roles) {
		this.staff = staff;
		this.roles = roles;
	}

	@Transactional(readOnly = true)
	public List<StaffWithRoles> execute() {
		var byId = roles.findAll().stream().collect(Collectors.toMap(Role::id, role -> role));
		var idsByStaff = roles.findIdsByStaff();
		return staff.findAll().stream()
				.map(person -> new StaffWithRoles(person,
						idsByStaff.getOrDefault(person.id(), List.of()).stream().map(byId::get).toList()))
				.toList();
	}

}
