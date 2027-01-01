package com.lookerservice.identity.models;

import java.util.UUID;

/** The email, phone and last name can be null. */
public record UserDetails(UUID id, String firstName, String lastName, String email, String phone) {

	/** Needed before someone can become a provider. */
	public boolean hasFullName() {
		return lastName != null;
	}

}
