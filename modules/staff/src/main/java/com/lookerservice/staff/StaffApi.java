package com.lookerservice.staff;

import java.util.Optional;
import java.util.UUID;

import com.lookerservice.staff.models.StaffDetails;

/** Looks up staff for other modules. To guard an admin endpoint, use {@code @PreAuthorize} instead. */
public interface StaffApi {

	/** Also finds staff who are suspended, because old records still show their name. */
	Optional<StaffDetails> findStaff(UUID staffId);

	/** Checks the database, so it notices a change at once. False for staff who are not active. */
	boolean hasPermission(UUID staffId, String permission);

}
