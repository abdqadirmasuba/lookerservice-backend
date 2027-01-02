package com.lookerservice.staff.internal.web;

import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.lookerservice.staff.internal.usecase.management.ChangeStaffRoles;
import com.lookerservice.staff.internal.usecase.management.InviteStaff;
import com.lookerservice.staff.internal.usecase.management.ListStaff;
import com.lookerservice.staff.internal.usecase.management.ResetStaffAccess;
import com.lookerservice.staff.internal.usecase.management.RestoreStaff;
import com.lookerservice.staff.internal.usecase.management.SuspendStaff;

@RestController
@RequestMapping("/api/admin/staff")
class StaffAdminController {

	private final ListStaff listStaff;
	private final InviteStaff inviteStaff;
	private final ChangeStaffRoles changeStaffRoles;
	private final SuspendStaff suspendStaff;
	private final RestoreStaff restoreStaff;
	private final ResetStaffAccess resetStaffAccess;

	StaffAdminController(ListStaff listStaff, InviteStaff inviteStaff, ChangeStaffRoles changeStaffRoles,
			SuspendStaff suspendStaff, RestoreStaff restoreStaff, ResetStaffAccess resetStaffAccess) {
		this.listStaff = listStaff;
		this.inviteStaff = inviteStaff;
		this.changeStaffRoles = changeStaffRoles;
		this.suspendStaff = suspendStaff;
		this.restoreStaff = restoreStaff;
		this.resetStaffAccess = resetStaffAccess;
	}

	@GetMapping
	@PreAuthorize("hasAuthority('staff.read')")
	List<StaffResponse> all() {
		return listStaff.execute().stream().map(StaffResponse::of).toList();
	}

	@PostMapping
	@PreAuthorize("hasAuthority('staff.write')")
	@ResponseStatus(HttpStatus.CREATED)
	StaffResponse invite(@Valid @RequestBody InviteStaffRequest request) {
		return StaffResponse.of(inviteStaff.execute(request.email(), request.name(), request.roleIds()));
	}

	@PutMapping("/{id}/roles")
	@PreAuthorize("hasAuthority('staff.write')")
	StaffResponse changeRoles(@PathVariable UUID id, @Valid @RequestBody StaffRolesRequest request) {
		return StaffResponse.of(changeStaffRoles.execute(id, request.roleIds()));
	}

	@PostMapping("/{id}/suspend")
	@PreAuthorize("hasAuthority('staff.write')")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void suspend(@PathVariable UUID id) {
		suspendStaff.execute(id);
	}

	@PostMapping("/{id}/restore")
	@PreAuthorize("hasAuthority('staff.write')")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void restore(@PathVariable UUID id) {
		restoreStaff.execute(id);
	}

	/** Removes the password and second factor, and sends a new invitation. */
	@PostMapping("/{id}/reset-access")
	@PreAuthorize("hasAuthority('staff.write')")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void resetAccess(@PathVariable UUID id) {
		resetStaffAccess.execute(id);
	}

}
