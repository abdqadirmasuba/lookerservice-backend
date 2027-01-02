package com.lookerservice.provider.internal.usecase.access;

import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.provider.internal.domain.Provider;
import com.lookerservice.provider.internal.domain.ProviderErrors;
import com.lookerservice.provider.internal.persistence.CompanyRepository;
import com.lookerservice.provider.internal.persistence.ProviderRepository;

/**
 * Finds a provider to change, and makes other changes to it wait. Always locks the company first, because whether
 * clients can see a business depends on both.
 */
@Component
public class LockProvider {

	private final ProviderRepository providers;
	private final CompanyRepository companies;

	public LockProvider(ProviderRepository providers, CompanyRepository companies) {
		this.providers = providers;
		this.companies = companies;
	}

	@Transactional(propagation = Propagation.MANDATORY)
	public Provider execute(UUID providerId) {
		providers.find(providerId).map(Provider::companyId).ifPresent(companies::lock);
		return providers.lock(providerId).filter(provider -> !provider.closed())
				.orElseThrow(ProviderErrors::providerNotFound);
	}

}
