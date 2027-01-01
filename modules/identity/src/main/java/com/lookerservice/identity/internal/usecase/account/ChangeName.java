package com.lookerservice.identity.internal.usecase.account;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.identity.internal.domain.PersonName;
import com.lookerservice.identity.internal.domain.User;
import com.lookerservice.identity.internal.persistence.UserRepository;
import com.lookerservice.platform.security.SecurityApi;

@Component
public class ChangeName {

	private final SecurityApi security;
	private final UserRepository users;
	private final GetProfile getProfile;

	public ChangeName(SecurityApi security, UserRepository users, GetProfile getProfile) {
		this.security = security;
		this.users = users;
		this.getProfile = getProfile;
	}

	@Transactional
	public User execute(PersonName name) {
		users.changeName(security.requireAccount().id(), name);
		return getProfile.execute();
	}

}
