package com.lookerservice.identity.internal;

import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.lookerservice.identity.IdentityApi;
import com.lookerservice.identity.internal.domain.Contact;
import com.lookerservice.identity.internal.usecase.account.FindUser;
import com.lookerservice.identity.models.UserDetails;

@Component
class IdentityApiImpl implements IdentityApi {

	private final FindUser findUser;

	IdentityApiImpl(FindUser findUser) {
		this.findUser = findUser;
	}

	@Override
	public Optional<UserDetails> findUser(UUID userId) {
		return findUser.byId(userId);
	}

	@Override
	public Optional<UserDetails> findUserByEmail(String email) {
		return findUser.byContact(Contact.email(email));
	}

	@Override
	public Optional<UserDetails> findUserByPhone(String phone) {
		return findUser.byContact(Contact.phone(phone));
	}

}
