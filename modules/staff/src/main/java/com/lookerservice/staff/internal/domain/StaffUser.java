package com.lookerservice.staff.internal.domain;

import java.util.UUID;

/**
 * The last three can be null until the invitation is accepted.
 *
 * @param secondFactorSecret encrypted
 * @param lastCodeStep the time step of the last code used, so that no code works twice
 */
public record StaffUser(UUID id, String email, String name, StaffStatus status, String passwordHash,
		String secondFactorSecret, Long lastCodeStep) {

	public boolean isActive() {
		return status == StaffStatus.ACTIVE;
	}

}
