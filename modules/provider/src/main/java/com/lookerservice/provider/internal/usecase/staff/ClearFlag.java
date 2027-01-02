package com.lookerservice.provider.internal.usecase.staff;

import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.platform.audit.AuditApi;
import com.lookerservice.provider.internal.persistence.CompanyRepository;
import com.lookerservice.provider.internal.persistence.ProviderRepository;
import com.lookerservice.provider.internal.usecase.access.LockProvider;

/** Staff looked at the text and there is no phone number in it. Also covers the text of its company. */
@Component
public class ClearFlag {

	private final LockProvider lockProvider;
	private final ProviderRepository providers;
	private final CompanyRepository companies;
	private final AuditApi audit;

	public ClearFlag(LockProvider lockProvider, ProviderRepository providers, CompanyRepository companies,
			AuditApi audit) {
		this.lockProvider = lockProvider;
		this.providers = providers;
		this.companies = companies;
		this.audit = audit;
	}

	@Transactional
	public void execute(UUID providerId) {
		var provider = lockProvider.execute(providerId);
		providers.clearFlag(providerId);
		if (provider.companyId() != null) {
			companies.clearFlag(provider.companyId());
		}
		audit.record("provider.flag_cleared", "provider", providerId, null, null);
	}

}
