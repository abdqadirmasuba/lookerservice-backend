package com.lookerservice.identity.internal.domain;

import java.util.UUID;

import com.lookerservice.identity.models.UserDetails;

/** An active user. Everything except the ID and first name can be null, but there is always an email or phone. */
public record User(UUID id, String email, String phone, String passwordHash, String googleId, String firstName,
		String lastName) {

	public UserDetails details() {
		return new UserDetails(id, firstName, lastName, email, phone);
	}

}
