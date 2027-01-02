package com.lookerservice.provider.internal.domain;

import com.lookerservice.provider.models.ListingStatus;
import com.lookerservice.provider.models.ReviewStatus;

/** Decides whether clients can see a provider. */
public final class Listing {

	private Listing() {
	}

	/**
	 * A business under a company waits until the company is approved too.
	 *
	 * @param company null when there is none
	 */
	public static ListingStatus statusOf(Provider provider, Company company, boolean held) {
		if (provider.closed()) {
			return ListingStatus.CLOSED;
		}
		if (provider.status() != ReviewStatus.APPROVED) {
			return ListingStatus.valueOf(provider.status().name());
		}
		if (company != null && company.status() != ReviewStatus.APPROVED) {
			return ListingStatus.valueOf(company.status().name());
		}
		return held ? ListingStatus.HIDDEN : ListingStatus.LISTED;
	}

}
