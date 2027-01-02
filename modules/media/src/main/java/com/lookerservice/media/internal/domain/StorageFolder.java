package com.lookerservice.media.internal.domain;

import java.time.LocalDate;
import java.util.UUID;

import com.lookerservice.media.models.MediaPurpose;

/** Where files go in the bucket: what they are, what they are for, and the month they were uploaded. */
public final class StorageFolder {

	private StorageFolder() {
	}

	/** Such as {@code images/services/2027/01/<id>}. Says nothing about the person, because links show it. */
	public static String keyOf(MediaPurpose purpose, LocalDate uploaded, UUID id) {
		return "%s/%d/%02d/%s".formatted(folderOf(purpose), uploaded.getYear(), uploaded.getMonthValue(), id);
	}

	private static String folderOf(MediaPurpose purpose) {
		return switch (purpose) {
			case PROFILE_PHOTO -> "images/profiles";
			case SERVICE_PHOTO -> "images/services";
			case SERVICE_VIDEO -> "videos/services";
			case VETTING_DOCUMENT -> "documents/vetting";
		};
	}

}
