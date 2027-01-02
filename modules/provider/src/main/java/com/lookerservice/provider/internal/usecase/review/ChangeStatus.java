package com.lookerservice.provider.internal.usecase.review;

import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.membership.models.ProfileRef;
import com.lookerservice.membership.models.ProfileType;
import com.lookerservice.platform.audit.AuditApi;
import com.lookerservice.platform.errors.ApiException;
import com.lookerservice.provider.internal.domain.Company;
import com.lookerservice.provider.internal.domain.Provider;
import com.lookerservice.provider.internal.domain.Slug;
import com.lookerservice.provider.internal.persistence.CompanyRepository;
import com.lookerservice.provider.internal.persistence.ProviderRepository;
import com.lookerservice.provider.internal.usecase.access.LockCompany;
import com.lookerservice.provider.internal.usecase.access.LockProvider;
import com.lookerservice.provider.internal.usecase.listing.AnnounceChanges;
import com.lookerservice.provider.models.ReviewStatus;

/** Moves a provider or company one step through the review. Approval gives it its web address. */
@Component
public class ChangeStatus {

	private final LockProvider lockProvider;
	private final LockCompany lockCompany;
	private final ProviderRepository providers;
	private final CompanyRepository companies;
	private final AnnounceChanges announceChanges;
	private final AuditApi audit;

	public ChangeStatus(LockProvider lockProvider, LockCompany lockCompany, ProviderRepository providers,
			CompanyRepository companies, AnnounceChanges announceChanges, AuditApi audit) {
		this.lockProvider = lockProvider;
		this.lockCompany = lockCompany;
		this.providers = providers;
		this.companies = companies;
		this.announceChanges = announceChanges;
		this.audit = audit;
	}

	@Transactional
	public void execute(ProfileRef profile, ReviewStatus next) {
		if (profile.type() == ProfileType.COMPANY) {
			change(lockCompany.execute(profile.id()), next);
		}
		else {
			change(lockProvider.execute(profile.id()), next);
		}
	}

	private void change(Company company, ReviewStatus next) {
		check(company.status(), next);
		announceChanges.execute(providers.findIdsOfCompany(company.id()), () -> {
			if (next == ReviewStatus.APPROVED) {
				companies.lockSlugs();
				companies.changeSlug(company.id(), Slug.of(company.brandName(), companies::existsSlug));
			}
			companies.changeStatus(company.id(), next);
		});
		audit.record("company.status_changed", "company", company.id(), Map.of("status", company.status()),
				Map.of("status", next));
	}

	private void change(Provider provider, ReviewStatus next) {
		check(provider.status(), next);
		announceChanges.execute(List.of(provider.id()), () -> {
			if (next == ReviewStatus.APPROVED) {
				providers.lockSlugs();
				providers.changeSlug(provider.id(), Slug.of(provider.name(), providers::existsSlug));
			}
			providers.changeStatus(provider.id(), next);
		});
		audit.record("provider.status_changed", "provider", provider.id(), Map.of("status", provider.status()),
				Map.of("status", next));
	}

	private static void check(ReviewStatus current, ReviewStatus next) {
		if (!current.canBecome(next)) {
			throw ApiException.conflict("status_conflict", "This is not possible while the status is " + current + ".");
		}
	}

}
