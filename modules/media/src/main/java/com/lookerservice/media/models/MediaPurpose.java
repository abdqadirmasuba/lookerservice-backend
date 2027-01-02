package com.lookerservice.media.models;

/**
 * What a file is uploaded for. It decides which files are allowed, who can see them and the folder they are in. To
 * add one, add it here and give it a folder in {@code StorageFolder}.
 */
public enum MediaPurpose {

	/** The logo or photo of a provider, business or company. */
	PROFILE_PHOTO(MediaKind.PHOTO),
	SERVICE_PHOTO(MediaKind.PHOTO),
	SERVICE_VIDEO(MediaKind.VIDEO),
	/** An identity document, selfie, licence or other proof. */
	VETTING_DOCUMENT(MediaKind.DOCUMENT);

	private final MediaKind kind;

	MediaPurpose(MediaKind kind) {
		this.kind = kind;
	}

	public MediaKind kind() {
		return kind;
	}

}
