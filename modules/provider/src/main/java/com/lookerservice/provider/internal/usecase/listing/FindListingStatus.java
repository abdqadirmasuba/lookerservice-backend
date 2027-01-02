package com.lookerservice.provider.internal.usecase.listing;

import java.util.Collection;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.lookerservice.provider.internal.domain.Company;
import com.lookerservice.provider.internal.domain.Listing;
import com.lookerservice.provider.internal.domain.Provider;
import com.lookerservice.provider.internal.persistence.CompanyRepository;
import com.lookerservice.provider.internal.persistence.HoldRepository;
import com.lookerservice.provider.models.ListingStatus;

@Component
public class FindListingStatus {

	private final CompanyRepository companies;
	private final HoldRepository holds;

	public FindListingStatus(CompanyRepository companies, HoldRepository holds) {
		this.companies = companies;
		this.holds = holds;
	}

	public Map<UUID, ListingStatus> execute(Collection<Provider> providers) {
		var companyIds = providers.stream().map(Provider::companyId).filter(Objects::nonNull).collect(Collectors.toSet());
		var companiesById = companies.find(companyIds).stream().collect(Collectors.toMap(Company::id, company -> company));
		var held = holds.findOpen(providers.stream().map(Provider::id).toList()).keySet();
		return providers.stream().collect(Collectors.toMap(Provider::id, provider -> Listing.statusOf(provider,
				companiesById.get(provider.companyId()), held.contains(provider.id()))));
	}

}
