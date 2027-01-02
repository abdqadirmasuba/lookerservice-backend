package com.lookerservice.provider.internal.usecase.view;

import java.util.UUID;

import org.springframework.stereotype.Component;

import com.lookerservice.provider.internal.domain.CompanyOverview;
import com.lookerservice.provider.internal.domain.Completeness;
import com.lookerservice.provider.internal.domain.ProviderErrors;
import com.lookerservice.provider.internal.persistence.CompanyRepository;
import com.lookerservice.provider.internal.persistence.RequestedChangeRepository;

/** Everything about one company. Check first that this person may see it. */
@Component
public class ShowCompany {

	private final CompanyRepository companies;
	private final RequestedChangeRepository changes;
	private final DescribeCompany describeCompany;

	public ShowCompany(CompanyRepository companies, RequestedChangeRepository changes,
			DescribeCompany describeCompany) {
		this.companies = companies;
		this.changes = changes;
		this.describeCompany = describeCompany;
	}

	public CompanyOverview execute(UUID companyId) {
		var company = companies.find(companyId).orElseThrow(ProviderErrors::companyNotFound);
		var details = describeCompany.execute(companyId).orElseThrow();
		return new CompanyOverview(details, Completeness.missing(details), changes.find(company.ref()).orElse(null),
				company.flagged());
	}

}
