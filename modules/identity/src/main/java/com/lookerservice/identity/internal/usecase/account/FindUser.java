package com.lookerservice.identity.internal.usecase.account;

import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.lookerservice.identity.internal.domain.Contact;
import com.lookerservice.identity.internal.domain.User;
import com.lookerservice.identity.internal.persistence.UserRepository;
import com.lookerservice.identity.models.UserDetails;

@Component
public class FindUser {

	private final UserRepository users;

	public FindUser(UserRepository users) {
		this.users = users;
	}

	public Optional<UserDetails> byId(UUID userId) {
		return users.find(userId).map(User::details);
	}

	public Optional<UserDetails> byContact(Contact contact) {
		return users.find(contact).map(User::details);
	}

}
