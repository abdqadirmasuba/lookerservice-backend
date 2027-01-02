package com.lookerservice.provider.internal.usecase.listing;

import java.util.List;
import java.util.UUID;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.media.MediaApi;
import com.lookerservice.membership.MembershipApi;
import com.lookerservice.membership.models.ProfileRef;
import com.lookerservice.membership.models.ProfileType;
import com.lookerservice.platform.audit.AuditApi;
import com.lookerservice.provider.internal.domain.Company;
import com.lookerservice.provider.internal.domain.Provider;
import com.lookerservice.provider.internal.persistence.CompanyRepository;
import com.lookerservice.provider.internal.persistence.ContactRepository;
import com.lookerservice.provider.internal.persistence.LocationRepository;
import com.lookerservice.provider.internal.persistence.ProviderRepository;
import com.lookerservice.provider.internal.persistence.RequestedChangeRepository;
import com.lookerservice.provider.internal.persistence.WorkingHoursRepository;
import com.lookerservice.provider.models.ProviderClosed;

/** Takes a provider, or a company with its businesses, away for good and erases what it says. Doing it twice is fine. */
@Component
public class CloseProfile {

	private final ProviderRepository providers;
	private final CompanyRepository companies;
	private final LocationRepository locations;
	private final WorkingHoursRepository hours;
	private final ContactRepository contacts;
	private final RequestedChangeRepository changes;
	private final MembershipApi membership;
	private final MediaApi media;
	private final AnnounceChanges announceChanges;
	private final AuditApi audit;
	private final ApplicationEventPublisher events;

	public CloseProfile(ProviderRepository providers, CompanyRepository companies, LocationRepository locations,
			WorkingHoursRepository hours, ContactRepository contacts, RequestedChangeRepository changes,
			MembershipApi membership, MediaApi media, AnnounceChanges announceChanges, AuditApi audit,
			ApplicationEventPublisher events) {
		this.providers = providers;
		this.companies = companies;
		this.locations = locations;
		this.hours = hours;
		this.contacts = contacts;
		this.changes = changes;
		this.membership = membership;
		this.media = media;
		this.announceChanges = announceChanges;
		this.audit = audit;
		this.events = events;
	}

	@Transactional
	public void execute(ProfileRef profile) {
		if (profile.type() == ProfileType.COMPANY) {
			companies.lock(profile.id()).filter(company -> !company.closed()).ifPresent(this::close);
		}
		else {
			providers.lock(profile.id()).filter(provider -> !provider.closed()).ifPresent(this::close);
		}
	}

	private void close(Company company) {
		providers.findIdsOfCompany(company.id()).forEach(id -> execute(ProfileRef.provider(id)));
		companies.close(company.id());
		cleanUp(company.ref(), company.photoId());
		audit.record("company.closed", "company", company.id(), null, null);
	}

	private void close(Provider provider) {
		announceChanges.execute(List.of(provider.id()), () -> providers.close(provider.id()));
		locations.delete(provider.id());
		hours.delete(provider.id());
		contacts.delete(provider.id());
		cleanUp(provider.ref(), provider.photoId());
		audit.record("provider.closed", "provider", provider.id(), null, null);
		events.publishEvent(new ProviderClosed(provider.id()));
	}

	private void cleanUp(ProfileRef profile, UUID photoId) {
		changes.delete(profile);
		membership.endAll(profile);
		if (photoId != null) {
			media.remove(photoId);
		}
	}

}
