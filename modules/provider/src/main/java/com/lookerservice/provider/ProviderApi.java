package com.lookerservice.provider;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.lookerservice.membership.models.ProfileRef;
import com.lookerservice.provider.models.CompanyDetails;
import com.lookerservice.provider.models.HoldType;
import com.lookerservice.provider.models.ProviderContact;
import com.lookerservice.provider.models.ProviderDetails;
import com.lookerservice.provider.models.RequestedChange;

/**
 * Individuals, businesses and companies. Where a method takes a profile, that is either a provider or a company.
 * Methods that change something do not check who asks; that is up to the caller.
 */
public interface ProviderApi {

	/** Also finds providers that clients cannot see; check {@link ProviderDetails#isListed()}. */
	Optional<ProviderDetails> findProvider(UUID providerId);

	/** In the same order. Leaves out ids that do not exist. */
	List<ProviderDetails> findProviders(Collection<UUID> providerIds);

	Optional<CompanyDetails> findCompany(UUID companyId);

	/** The first business comes first. */
	List<ProviderDetails> findBusinesses(UUID companyId);

	/** The real contacts, in the order the owner chose. Only for signed-in clients who ask, its managers and staff. */
	List<ProviderContact> findContacts(UUID providerId);

	boolean canManage(UUID userId, ProfileRef profile);

	/** Starts a review. Answers with an error when something is not filled in yet. */
	void submit(ProfileRef profile);

	/** Ends the review. Clients now see the provider; a business under a company also needs the company to be approved. */
	void approve(ProfileRef profile);

	/** Ends the review for now: the owner fixes something and submits again. */
	void requestChanges(ProfileRef profile);

	/** Ends the review for good. */
	void reject(ProfileRef profile);

	/** A new name or place that waits for a review. */
	Optional<RequestedChange> findRequestedChange(ProfileRef profile);

	/** @param changeId what the reviewer saw; answers with an error when the owner asked for something else since */
	void approveChange(ProfileRef profile, UUID changeId);

	void refuseChange(ProfileRef profile, UUID changeId);

	/**
	 * Hides an approved provider until the hold is lifted. There can be several of different types.
	 *
	 * @param reason the owner sees it; can be null
	 */
	void placeHold(UUID providerId, HoldType type, String reason);

	void liftHold(UUID providerId, HoldType type);

}
