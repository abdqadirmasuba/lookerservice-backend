package com.lookerservice.provider.internal.usecase.review;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.membership.models.ProfileRef;
import com.lookerservice.membership.models.ProfileType;
import com.lookerservice.platform.audit.AuditApi;
import com.lookerservice.platform.errors.ApiException;
import com.lookerservice.provider.internal.domain.Company;
import com.lookerservice.provider.internal.domain.Introduction;
import com.lookerservice.provider.internal.domain.Place;
import com.lookerservice.provider.internal.domain.Provider;
import com.lookerservice.provider.internal.domain.SavedLocation;
import com.lookerservice.provider.internal.persistence.CompanyRepository;
import com.lookerservice.provider.internal.persistence.LocationRepository;
import com.lookerservice.provider.internal.persistence.ProviderRepository;
import com.lookerservice.provider.internal.persistence.RequestedChangeRepository;
import com.lookerservice.provider.internal.usecase.access.LockCompany;
import com.lookerservice.provider.internal.usecase.access.LockProvider;
import com.lookerservice.provider.internal.usecase.listing.AnnounceChanges;
import com.lookerservice.provider.models.RequestedChange;

/** Staff accept or refuse a new name or place. Its web address stays the same, so old links keep working. */
@Component
public class DecideChange {

	private final RequestedChangeRepository changes;
	private final LockProvider lockProvider;
	private final LockCompany lockCompany;
	private final ProviderRepository providers;
	private final CompanyRepository companies;
	private final LocationRepository locations;
	private final AnnounceChanges announceChanges;
	private final AuditApi audit;

	public DecideChange(RequestedChangeRepository changes, LockProvider lockProvider, LockCompany lockCompany,
			ProviderRepository providers, CompanyRepository companies, LocationRepository locations,
			AnnounceChanges announceChanges, AuditApi audit) {
		this.changes = changes;
		this.lockProvider = lockProvider;
		this.lockCompany = lockCompany;
		this.providers = providers;
		this.companies = companies;
		this.locations = locations;
		this.announceChanges = announceChanges;
		this.audit = audit;
	}

	/** @param changeId what the reviewer saw; the owner may have asked for something else since */
	@Transactional
	public void execute(ProfileRef profile, UUID changeId, boolean approved) {
		if (profile.type() == ProfileType.COMPANY) {
			var company = lockCompany.execute(profile.id());
			var change = find(profile, changeId);
			if (approved) {
				announceChanges.execute(providers.findIdsOfCompany(company.id()), () -> apply(company, change));
			}
		}
		else {
			var provider = lockProvider.execute(profile.id());
			var change = find(profile, changeId);
			if (approved) {
				announceChanges.execute(List.of(provider.id()), () -> apply(provider, change));
			}
		}
		changes.delete(profile);
		audit.record(profile.type().name().toLowerCase() + (approved ? ".change_approved" : ".change_refused"),
				profile.type().name().toLowerCase(), profile.id(), null, Map.of("changeId", changeId));
	}

	private RequestedChange find(ProfileRef profile, UUID changeId) {
		return changes.find(profile).filter(change -> change.id().equals(changeId)).orElseThrow(
				() -> ApiException.conflict("change_outdated", "The owner changed or cancelled this request. Look at it again."));
	}

	private void apply(Company company, RequestedChange change) {
		var name = change.name() == null ? company.brandName() : change.name();
		var legalName = change.legalName() == null ? company.legalName() : change.legalName();
		companies.changeIntroduction(company.id(), new Introduction(name, company.about(), company.photoId()), legalName,
				company.flagged());
	}

	private void apply(Provider provider, RequestedChange change) {
		if (change.name() != null) {
			providers.changeIntroduction(provider.id(), new Introduction(change.name(), provider.about(), provider.photoId()),
					provider.flagged());
		}
		if (change.areaId() != null) {
			var current = locations.find(provider.id()).orElseThrow();
			locations.save(provider.id(), new SavedLocation(new Place(change.areaId(), change.address(), change.pin()),
					current.travelRadiusKm()));
		}
	}

}
