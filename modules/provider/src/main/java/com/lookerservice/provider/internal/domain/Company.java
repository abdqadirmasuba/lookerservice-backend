package com.lookerservice.provider.internal.domain;

import java.util.UUID;

import com.lookerservice.membership.models.ProfileRef;
import com.lookerservice.provider.models.ReviewStatus;

public record Company(UUID id, String brandName, String legalName, String slug, String about, UUID photoId,
		ReviewStatus status, boolean flagged, boolean closed) {

	public ProfileRef ref() {
		return ProfileRef.company(id);
	}

}
