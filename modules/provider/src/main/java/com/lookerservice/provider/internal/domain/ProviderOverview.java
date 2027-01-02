package com.lookerservice.provider.internal.domain;

import java.util.List;

import com.lookerservice.provider.models.ProviderContact;
import com.lookerservice.provider.models.ProviderDetails;
import com.lookerservice.provider.models.RequestedChange;

/**
 * Everything about a provider, for its managers and for staff. Never for clients, because it holds the contacts.
 *
 * @param holds why it is hidden
 * @param missing what must be filled in before a review
 * @param requestedChange waits for a review; null when there is none
 * @param flagged whether the text may hold a phone number
 */
public record ProviderOverview(ProviderDetails details, List<ProviderContact> contacts, List<Hold> holds,
		List<ProfilePart> missing, RequestedChange requestedChange, boolean flagged) {
}
