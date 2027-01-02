package com.lookerservice.staff.internal;

import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.lookerservice.staff.StaffApi;
import com.lookerservice.staff.internal.usecase.access.FindAccess;
import com.lookerservice.staff.internal.usecase.management.FindStaff;
import com.lookerservice.staff.models.StaffDetails;

@Component
class StaffApiImpl implements StaffApi {

	private final FindStaff findStaff;
	private final FindAccess findAccess;

	StaffApiImpl(FindStaff findStaff, FindAccess findAccess) {
		this.findStaff = findStaff;
		this.findAccess = findAccess;
	}

	@Override
	public Optional<StaffDetails> findStaff(UUID staffId) {
		return findStaff.execute(staffId);
	}

	@Override
	public boolean hasPermission(UUID staffId, String permission) {
		return findAccess.execute(staffId).allows(permission);
	}

}
