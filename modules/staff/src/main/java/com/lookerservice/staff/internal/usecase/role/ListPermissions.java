package com.lookerservice.staff.internal.usecase.role;

import java.util.List;

import org.springframework.stereotype.Component;

import com.lookerservice.platform.security.models.Permission;
import com.lookerservice.staff.internal.domain.DeclaredPermissions;

@Component
public class ListPermissions {

	private final DeclaredPermissions permissions;

	public ListPermissions(DeclaredPermissions permissions) {
		this.permissions = permissions;
	}

	public List<Permission> execute() {
		return permissions.all();
	}

}
