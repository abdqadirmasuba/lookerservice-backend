package com.lookerservice.identity.internal.web;

import java.util.UUID;

import com.lookerservice.identity.internal.domain.User;

record ProfileResponse(UUID id, String firstName, String lastName, String email, String phone, boolean hasPassword,
		boolean hasGoogle) {

	static ProfileResponse of(User user) {
		return new ProfileResponse(user.id(), user.firstName(), user.lastName(), user.email(), user.phone(),
				user.passwordHash() != null, user.googleId() != null);
	}

}
