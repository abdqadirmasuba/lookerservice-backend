package com.lookerservice.provider.internal.usecase.registration;

import java.util.UUID;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.media.MediaApi;
import com.lookerservice.membership.MembershipApi;
import com.lookerservice.membership.models.ProfileType;
import com.lookerservice.platform.audit.AuditApi;
import com.lookerservice.platform.errors.ApiException;
import com.lookerservice.platform.security.SecurityApi;
import com.lookerservice.provider.internal.domain.ProviderErrors;
import com.lookerservice.provider.internal.persistence.CompanyRepository;
import com.lookerservice.provider.internal.persistence.ProviderRepository;
import com.lookerservice.provider.internal.usecase.access.LockCompany;
import com.lookerservice.provider.internal.usecase.access.LockProvider;
import com.lookerservice.provider.models.ProviderClosed;
import com.lookerservice.provider.models.ReviewStatus;

/** For someone who chose the wrong kind or changed their mind. Only before the first review; they can start again. */
@Component
public class DiscardDraft {

	private final SecurityApi security;
	private final MembershipApi membership;
	private final LockProvider lockProvider;
	private final LockCompany lockCompany;
	private final ProviderRepository providers;
	private final CompanyRepository companies;
	private final MediaApi media;
	private final AuditApi audit;
	private final ApplicationEventPublisher events;

	public DiscardDraft(SecurityApi security, MembershipApi membership, LockProvider lockProvider,
			LockCompany lockCompany, ProviderRepository providers, CompanyRepository companies, MediaApi media,
			AuditApi audit, ApplicationEventPublisher events) {
		this.security = security;
		this.membership = membership;
		this.lockProvider = lockProvider;
		this.lockCompany = lockCompany;
		this.providers = providers;
		this.companies = companies;
		this.media = media;
		this.audit = audit;
		this.events = events;
	}

	@Transactional
	public void execute() {
		var profile = membership.findOwned(security.requireAccount().id())
				.orElseThrow(ProviderErrors::providerNotFound);
		if (profile.type() == ProfileType.COMPANY) {
			var company = lockCompany.execute(profile.id());
			checkDraft(company.status());
			providers.findIdsOfCompany(company.id()).forEach(this::discard);
			companies.delete(company.id());
			removePhoto(company.photoId());
		}
		else {
			discard(profile.id());
		}
		membership.endAll(profile);
		audit.record(profile.type().name().toLowerCase() + ".discarded", profile.type().name().toLowerCase(), profile.id(),
				null, null);
	}

	private void discard(UUID providerId) {
		var provider = lockProvider.execute(providerId);
		checkDraft(provider.status());
		providers.delete(providerId);
		removePhoto(provider.photoId());
		events.publishEvent(new ProviderClosed(providerId));
	}

	private void removePhoto(UUID photoId) {
		if (photoId != null) {
			media.remove(photoId);
		}
	}

	private static void checkDraft(ReviewStatus status) {
		if (status != ReviewStatus.DRAFT) {
			throw ApiException.conflict("already_submitted", "Only a draft that was never submitted can be thrown away.");
		}
	}

}
