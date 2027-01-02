package com.lookerservice.provider.internal.usecase.view;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.lookerservice.membership.models.ProfileRef;
import com.lookerservice.provider.internal.domain.ProviderErrors;
import com.lookerservice.provider.internal.domain.ProviderPage;
import com.lookerservice.provider.internal.persistence.ProviderRepository;
import com.lookerservice.provider.internal.usecase.access.CheckManager;

/** What clients see of a provider. */
@Component
public class OpenProviderPage {

	private final ProviderRepository providers;
	private final DescribeProviders describeProviders;
	private final DescribeCompany describeCompany;
	private final CheckManager checkManager;

	public OpenProviderPage(ProviderRepository providers, DescribeProviders describeProviders,
			DescribeCompany describeCompany, CheckManager checkManager) {
		this.providers = providers;
		this.describeProviders = describeProviders;
		this.describeCompany = describeCompany;
		this.checkManager = checkManager;
	}

	public ProviderPage execute(String slug) {
		return providers.findIdBySlug(slug).map(this::open).filter(page -> page.provider().isListed())
				.orElseThrow(ProviderErrors::providerNotFound);
	}

	/** The same page before clients can see it, for its managers. */
	public ProviderPage preview(UUID providerId) {
		checkManager.execute(ProfileRef.provider(providerId));
		return open(providerId);
	}

	private ProviderPage open(UUID providerId) {
		var provider = describeProviders.execute(List.of(providerId)).getFirst();
		return new ProviderPage(provider,
				Optional.ofNullable(provider.companyId()).flatMap(describeCompany::execute).orElse(null));
	}

}
