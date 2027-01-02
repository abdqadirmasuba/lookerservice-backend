package com.lookerservice.staff.internal.web;

import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.lookerservice.platform.security.models.Permission;
import com.lookerservice.staff.internal.domain.Role;
import com.lookerservice.staff.internal.usecase.role.ChangeRole;
import com.lookerservice.staff.internal.usecase.role.CreateRole;
import com.lookerservice.staff.internal.usecase.role.DeleteRole;
import com.lookerservice.staff.internal.usecase.role.ListPermissions;
import com.lookerservice.staff.internal.usecase.role.ListRoles;

@RestController
class RoleAdminController {

	private final ListRoles listRoles;
	private final ListPermissions listPermissions;
	private final CreateRole createRole;
	private final ChangeRole changeRole;
	private final DeleteRole deleteRole;

	RoleAdminController(ListRoles listRoles, ListPermissions listPermissions, CreateRole createRole,
			ChangeRole changeRole, DeleteRole deleteRole) {
		this.listRoles = listRoles;
		this.listPermissions = listPermissions;
		this.createRole = createRole;
		this.changeRole = changeRole;
		this.deleteRole = deleteRole;
	}

	@GetMapping("/api/admin/roles")
	@PreAuthorize("hasAuthority('staff.read')")
	List<Role> all() {
		return listRoles.execute();
	}

	/** Everything that a role can allow. */
	@GetMapping("/api/admin/permissions")
	@PreAuthorize("hasAuthority('staff.read')")
	List<Permission> permissions() {
		return listPermissions.execute();
	}

	@PostMapping("/api/admin/roles")
	@PreAuthorize("hasAuthority('roles.write')")
	@ResponseStatus(HttpStatus.CREATED)
	Role create(@Valid @RequestBody RoleRequest request) {
		return createRole.execute(request.name(), request.permissions());
	}

	@PutMapping("/api/admin/roles/{id}")
	@PreAuthorize("hasAuthority('roles.write')")
	Role change(@PathVariable UUID id, @Valid @RequestBody RoleRequest request) {
		return changeRole.execute(id, request.name(), request.permissions());
	}

	@DeleteMapping("/api/admin/roles/{id}")
	@PreAuthorize("hasAuthority('roles.write')")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void delete(@PathVariable UUID id) {
		deleteRole.execute(id);
	}

}
