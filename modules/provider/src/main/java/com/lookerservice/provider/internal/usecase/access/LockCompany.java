package com.lookerservice.provider.internal.usecase.access;

import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.provider.internal.domain.Company;
import com.lookerservice.provider.internal.domain.ProviderErrors;
import com.lookerservice.provider.internal.persistence.CompanyRepository;

/** Finds a company to change, and makes other changes to it and its businesses wait. */
@Component
public class LockCompany {

	private final CompanyRepository companies;

	public LockCompany(CompanyRepository companies) {
		this.companies = companies;
	}

	@Transactional(propagation = Propagation.MANDATORY)
	public Company execute(UUID companyId) {
		return companies.lock(companyId).filter(company -> !company.closed())
				.orElseThrow(ProviderErrors::companyNotFound);
	}

}
