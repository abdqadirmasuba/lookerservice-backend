package com.lookerservice.membership.internal.usecase.owner;

import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.lookerservice.membership.internal.persistence.ManagerRepository;
import com.lookerservice.membership.models.ProfileRef;

@Component
public class FindOwned {

	private final ManagerRepository managers;

	public FindOwned(ManagerRepository managers) {
		this.managers = managers;
	}

	public Optional<ProfileRef> execute(UUID userId) {
		return managers.findOwned(userId);
	}

}
