package com.lookerservice.staff.internal.usecase.role;

import java.util.List;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.staff.internal.domain.Role;
import com.lookerservice.staff.internal.persistence.RoleRepository;

@Component
public class ListRoles {

	private final RoleRepository roles;

	public ListRoles(RoleRepository roles) {
		this.roles = roles;
	}

	@Transactional(readOnly = true)
	public List<Role> execute() {
		return roles.findAll();
	}

}
