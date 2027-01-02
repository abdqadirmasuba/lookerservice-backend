package com.lookerservice.provider.internal.usecase.view;

import java.util.List;

import org.springframework.stereotype.Component;

import com.lookerservice.membership.MembershipApi;
import com.lookerservice.membership.models.ProfileType;
import com.lookerservice.platform.security.SecurityApi;
import com.lookerservice.provider.internal.domain.OwnedProfile;
import com.lookerservice.provider.internal.persistence.ProviderRepository;

/** What the signed-in user owns. */
@Component
public class ShowOwned {

	private final SecurityApi security;
	private final MembershipApi membership;
	private final ProviderRepository providers;
	private final ShowProvider showProvider;
	private final ShowCompany showCompany;

	public ShowOwned(SecurityApi security, MembershipApi membership, ProviderRepository providers,
			ShowProvider showProvider, ShowCompany showCompany) {
		this.security = security;
		this.membership = membership;
		this.providers = providers;
		this.showProvider = showProvider;
		this.showCompany = showCompany;
	}

	public OwnedProfile execute() {
		var owned = membership.findOwned(security.requireAccount().id()).orElse(null);
		if (owned == null) {
			return new OwnedProfile(null, List.of());
		}
		if (owned.type() == ProfileType.PROVIDER) {
			return new OwnedProfile(null, List.of(showProvider.execute(owned.id())));
		}
		return new OwnedProfile(showCompany.execute(owned.id()),
				providers.findIdsOfCompany(owned.id()).stream().map(showProvider::execute).toList());
	}

}
