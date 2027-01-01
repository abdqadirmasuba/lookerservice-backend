package com.lookerservice.identity.internal.domain;

/** Everything except the first name can be null, but there must be an email or phone. */
public record NewUser(String email, String phone, String passwordHash, String googleId, String firstName,
		String lastName) {
}
