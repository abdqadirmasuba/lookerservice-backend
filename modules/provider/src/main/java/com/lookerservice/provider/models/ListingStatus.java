package com.lookerservice.provider.models;

/** What the owner sees. Clients only see a provider while it is {@link #LISTED}. */
public enum ListingStatus {
	DRAFT, IN_REVIEW, CHANGES_REQUESTED, REJECTED, LISTED,
	/** Approved, but there is a hold on it. */
	HIDDEN, CLOSED
}
