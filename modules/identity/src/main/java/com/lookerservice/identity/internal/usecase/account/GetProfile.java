package com.lookerservice.identity.internal.usecase.account;

import org.springframework.stereotype.Component;

import com.lookerservice.identity.internal.domain.User;
import com.lookerservice.identity.internal.persistence.UserRepository;
import com.lookerservice.platform.errors.ApiException;
import com.lookerservice.platform.security.SecurityApi;

@Component
public class GetProfile {

	private final SecurityApi security;
	private final UserRepository users;

	public GetProfile(SecurityApi security, UserRepository users) {
		this.security = security;
		this.users = users;
	}

	public User execute() {
		return users.find(security.requireAccount().id())
				.orElseThrow(() -> ApiException.notFound("user_not_found", "This account no longer exists."));
	}

}
