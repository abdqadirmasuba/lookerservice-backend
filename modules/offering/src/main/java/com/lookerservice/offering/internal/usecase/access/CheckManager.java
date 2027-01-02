package com.lookerservice.offering.internal.usecase.access;

import java.util.UUID;

import org.springframework.stereotype.Component;

import com.lookerservice.membership.models.ProfileRef;
import com.lookerservice.offering.internal.domain.OfferingErrors;
import com.lookerservice.platform.security.SecurityApi;
import com.lookerservice.provider.ProviderApi;

/** Lets only managers continue. For others the answer is the same as when the provider does not exist. */
@Component
public class CheckManager {

	private final SecurityApi security;
	private final ProviderApi providers;

	public CheckManager(SecurityApi security, ProviderApi providers) {
		this.security = security;
		this.providers = providers;
	}

	/** @return who is signed in */
	public UUID execute(UUID providerId) {
		var userId = security.requireAccount().id();
		if (!providers.canManage(userId, ProfileRef.provider(providerId))) {
			throw OfferingErrors.providerNotFound();
		}
		return userId;
	}

}
