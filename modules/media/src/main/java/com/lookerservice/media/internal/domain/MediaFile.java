package com.lookerservice.media.internal.domain;

import java.util.UUID;

import com.lookerservice.media.models.MediaOwner;
import com.lookerservice.media.models.MediaPurpose;

/** @param owner null until another module uses the file */
public record MediaFile(UUID id, UUID uploadedBy, MediaPurpose purpose, MediaStatus status, String storageKey,
		FileFacts facts, MediaOwner owner) {

	public boolean isReady() {
		return status == MediaStatus.READY;
	}

	public Visibility visibility() {
		return Visibility.of(purpose.kind());
	}

	public boolean isFrom(UUID person, MediaPurpose expected) {
		return uploadedBy.equals(person) && purpose == expected;
	}

}
