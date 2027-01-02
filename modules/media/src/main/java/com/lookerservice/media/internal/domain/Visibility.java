package com.lookerservice.media.internal.domain;

import com.lookerservice.media.models.MediaKind;

public enum Visibility {

	/** Everyone can open it through the API. */
	PUBLIC,
	/** Opens only through a link that the app gives to one person. */
	PRIVATE;

	public static Visibility of(MediaKind kind) {
		return switch (kind) {
			case PHOTO, VIDEO -> PUBLIC;
			case DOCUMENT -> PRIVATE;
		};
	}

}
