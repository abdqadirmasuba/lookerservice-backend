package com.lookerservice.media.internal.domain;

import java.util.UUID;

import com.lookerservice.platform.errors.ApiException;

public final class MediaErrors {

	private MediaErrors() {
	}

	/** Tells the website or app which of its files the error is about. */
	public static ApiException about(UUID mediaId, ApiException error) {
		error.getBody().setProperty("mediaId", mediaId);
		return error;
	}

	public static ApiException notFound(UUID mediaId) {
		return about(mediaId, ApiException.invalid("media_not_found", "Please upload this file again."));
	}

}
