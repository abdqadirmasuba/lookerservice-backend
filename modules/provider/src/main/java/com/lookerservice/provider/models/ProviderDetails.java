package com.lookerservice.provider.models;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * An individual or a business.
 *
 * @param companyId null for an individual, and for a business that stands alone
 * @param slug names it in the address of its page; null until it is approved
 * @param location null while it is a draft without one
 * @param contactChannels only which kinds of contacts exist, never the contacts
 */
public record ProviderDetails(UUID id, ProviderKind kind, UUID companyId, String name, String slug, String about,
		UUID photoId, String photoUrl, ProviderLocation location, List<WorkingDay> hours,
		Set<ContactChannel> contactChannels, ListingStatus status) {

	public boolean isListed() {
		return status == ListingStatus.LISTED;
	}

}
