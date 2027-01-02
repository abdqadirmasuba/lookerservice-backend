package com.lookerservice.provider.internal.usecase.view;

import org.springframework.stereotype.Component;

import com.lookerservice.provider.internal.domain.CompanyPage;
import com.lookerservice.provider.internal.domain.ProviderErrors;
import com.lookerservice.provider.internal.persistence.CompanyRepository;
import com.lookerservice.provider.internal.persistence.ProviderRepository;
import com.lookerservice.provider.models.ProviderDetails;

/** What clients see of a company. It has a page while at least one of its businesses is listed. */
@Component
public class OpenCompanyPage {

	private final CompanyRepository companies;
	private final ProviderRepository providers;
	private final DescribeCompany describeCompany;
	private final DescribeProviders describeProviders;

	public OpenCompanyPage(CompanyRepository companies, ProviderRepository providers,
			DescribeCompany describeCompany, DescribeProviders describeProviders) {
		this.companies = companies;
		this.providers = providers;
		this.describeCompany = describeCompany;
		this.describeProviders = describeProviders;
	}

	public CompanyPage execute(String slug) {
		var companyId = companies.findIdBySlug(slug).orElseThrow(ProviderErrors::companyNotFound);
		var businesses = describeProviders.execute(providers.findIdsOfCompany(companyId)).stream()
				.filter(ProviderDetails::isListed).toList();
		if (businesses.isEmpty()) {
			throw ProviderErrors.companyNotFound();
		}
		return new CompanyPage(describeCompany.execute(companyId).orElseThrow(), businesses);
	}

}
