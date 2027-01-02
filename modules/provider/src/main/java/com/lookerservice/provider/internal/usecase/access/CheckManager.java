package com.lookerservice.provider.internal.usecase.access;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.lookerservice.membership.MembershipApi;
import com.lookerservice.membership.models.ProfileRef;
import com.lookerservice.membership.models.ProfileType;
import com.lookerservice.platform.security.SecurityApi;
import com.lookerservice.provider.internal.domain.Provider;
import com.lookerservice.provider.internal.domain.ProviderErrors;
import com.lookerservice.provider.internal.persistence.ProviderRepository;

/** Lets only managers continue. For others the answer is the same as when it does not exist. */
@Component
public class CheckManager {

	private final SecurityApi security;
	private final MembershipApi membership;
	private final ProviderRepository providers;

	public CheckManager(SecurityApi security, MembershipApi membership, ProviderRepository providers) {
		this.security = security;
		this.membership = membership;
		this.providers = providers;
	}

	/** @return who is signed in */
	public UUID execute(ProfileRef profile) {
		var userId = security.requireAccount().id();
		if (!canManage(userId, profile)) {
			throw profile.type() == ProfileType.COMPANY ? ProviderErrors.companyNotFound() : ProviderErrors.providerNotFound();
		}
		return userId;
	}

	/** Managers of a company manage all of its businesses. */
	public boolean canManage(UUID userId, ProfileRef profile) {
		var profiles = new ArrayList<>(List.of(profile));
		if (profile.type() == ProfileType.PROVIDER) {
			providers.find(profile.id()).map(Provider::companyId).map(ProfileRef::company).ifPresent(profiles::add);
		}
		return membership.canManage(userId, profiles);
	}

}
