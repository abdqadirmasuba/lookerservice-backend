package com.lookerservice.media.internal.web;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import com.lookerservice.media.internal.domain.StartedUpload;

/** Send the file to {@code uploadUrl} with a PUT request and exactly these headers. */
record UploadResponse(UUID mediaId, String uploadUrl, Map<String, String> headers, Instant expiresAt) {

	static UploadResponse of(StartedUpload upload) {
		return new UploadResponse(upload.mediaId(), upload.link().url(), upload.link().headers(),
				upload.link().expiresAt());
	}

}
