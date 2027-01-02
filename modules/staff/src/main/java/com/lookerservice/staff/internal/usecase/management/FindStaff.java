package com.lookerservice.staff.internal.usecase.management;

import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.lookerservice.staff.internal.persistence.StaffRepository;
import com.lookerservice.staff.models.StaffDetails;

@Component
public class FindStaff {

	private final StaffRepository staff;

	public FindStaff(StaffRepository staff) {
		this.staff = staff;
	}

	public Optional<StaffDetails> execute(UUID staffId) {
		return staff.find(staffId).map(found -> new StaffDetails(found.id(), found.name(), found.email()));
	}

}
