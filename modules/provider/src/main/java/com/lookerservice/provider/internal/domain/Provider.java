package com.lookerservice.provider.internal.domain;

import java.util.UUID;

import com.lookerservice.membership.models.ProfileRef;
import com.lookerservice.provider.models.ProviderKind;
import com.lookerservice.provider.models.ReviewStatus;

/** @param companyId null for an individual, and for a business that stands alone */
public record Provider(UUID id, UUID companyId, ProviderKind kind, String name, String slug, String about,
		UUID photoId, ReviewStatus status, boolean flagged, boolean closed) {

	public ProfileRef ref() {
		return ProfileRef.provider(id);
	}

}
