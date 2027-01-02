package com.lookerservice.membership.internal.usecase.access;

import java.util.Collection;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.lookerservice.membership.internal.persistence.ManagerRepository;
import com.lookerservice.membership.models.ProfileRef;

/** Owners and managers can both manage. */
@Component
public class CheckManager {

	private final ManagerRepository managers;

	public CheckManager(ManagerRepository managers) {
		this.managers = managers;
	}

	public boolean execute(UUID userId, Collection<ProfileRef> profiles) {
		return managers.managesAny(userId, profiles);
	}

}
