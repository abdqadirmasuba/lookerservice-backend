package com.lookerservice.provider.internal;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.lookerservice.membership.models.ProfileRef;
import com.lookerservice.provider.ProviderApi;
import com.lookerservice.provider.internal.persistence.ContactRepository;
import com.lookerservice.provider.internal.persistence.ProviderRepository;
import com.lookerservice.provider.internal.persistence.RequestedChangeRepository;
import com.lookerservice.provider.internal.usecase.access.CheckManager;
import com.lookerservice.provider.internal.usecase.listing.LiftHold;
import com.lookerservice.provider.internal.usecase.listing.PlaceHold;
import com.lookerservice.provider.internal.usecase.review.ChangeStatus;
import com.lookerservice.provider.internal.usecase.review.DecideChange;
import com.lookerservice.provider.internal.usecase.review.SubmitProfile;
import com.lookerservice.provider.internal.usecase.view.DescribeCompany;
import com.lookerservice.provider.internal.usecase.view.DescribeProviders;
import com.lookerservice.provider.models.CompanyDetails;
import com.lookerservice.provider.models.HoldType;
import com.lookerservice.provider.models.ProviderContact;
import com.lookerservice.provider.models.ProviderDetails;
import com.lookerservice.provider.models.RequestedChange;
import com.lookerservice.provider.models.ReviewStatus;

@Component
class ProviderApiImpl implements ProviderApi {

	private final DescribeProviders describeProviders;
	private final DescribeCompany describeCompany;
	private final ProviderRepository providers;
	private final ContactRepository contacts;
	private final RequestedChangeRepository changes;
	private final CheckManager checkManager;
	private final SubmitProfile submitProfile;
	private final ChangeStatus changeStatus;
	private final DecideChange decideChange;
	private final PlaceHold placeHold;
	private final LiftHold liftHold;

	ProviderApiImpl(DescribeProviders describeProviders, DescribeCompany describeCompany,
			ProviderRepository providers, ContactRepository contacts, RequestedChangeRepository changes,
			CheckManager checkManager, SubmitProfile submitProfile, ChangeStatus changeStatus, DecideChange decideChange,
			PlaceHold placeHold, LiftHold liftHold) {
		this.describeProviders = describeProviders;
		this.describeCompany = describeCompany;
		this.providers = providers;
		this.contacts = contacts;
		this.changes = changes;
		this.checkManager = checkManager;
		this.submitProfile = submitProfile;
		this.changeStatus = changeStatus;
		this.decideChange = decideChange;
		this.placeHold = placeHold;
		this.liftHold = liftHold;
	}

	@Override
	public Optional<ProviderDetails> findProvider(UUID providerId) {
		return describeProviders.execute(List.of(providerId)).stream().findFirst();
	}

	@Override
	public List<ProviderDetails> findProviders(Collection<UUID> providerIds) {
		return describeProviders.execute(providerIds);
	}

	@Override
	public Optional<CompanyDetails> findCompany(UUID companyId) {
		return describeCompany.execute(companyId);
	}

	@Override
	public List<ProviderDetails> findBusinesses(UUID companyId) {
		return describeProviders.execute(providers.findIdsOfCompany(companyId));
	}

	@Override
	public List<ProviderContact> findContacts(UUID providerId) {
		return contacts.find(providerId);
	}

	@Override
	public boolean canManage(UUID userId, ProfileRef profile) {
		return checkManager.canManage(userId, profile);
	}

	@Override
	public void submit(ProfileRef profile) {
		submitProfile.execute(profile);
	}

	@Override
	public void approve(ProfileRef profile) {
		changeStatus.execute(profile, ReviewStatus.APPROVED);
	}

	@Override
	public void requestChanges(ProfileRef profile) {
		changeStatus.execute(profile, ReviewStatus.CHANGES_REQUESTED);
	}

	@Override
	public void reject(ProfileRef profile) {
		changeStatus.execute(profile, ReviewStatus.REJECTED);
	}

	@Override
	public Optional<RequestedChange> findRequestedChange(ProfileRef profile) {
		return changes.find(profile);
	}

	@Override
	public void approveChange(ProfileRef profile, UUID changeId) {
		decideChange.execute(profile, changeId, true);
	}

	@Override
	public void refuseChange(ProfileRef profile, UUID changeId) {
		decideChange.execute(profile, changeId, false);
	}

	@Override
	public void placeHold(UUID providerId, HoldType type, String reason) {
		placeHold.execute(providerId, type, reason);
	}

	@Override
	public void liftHold(UUID providerId, HoldType type) {
		liftHold.execute(providerId, type);
	}

}
