package com.lookerservice.media.internal.usecase.upload;

import java.util.Collection;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.lookerservice.media.internal.domain.MediaErrors;
import com.lookerservice.media.internal.domain.MediaFile;
import com.lookerservice.media.internal.domain.MediaLimits;
import com.lookerservice.media.internal.domain.MediaStatus;
import com.lookerservice.media.internal.persistence.MediaFileRepository;
import com.lookerservice.media.internal.storage.FileStorage;
import com.lookerservice.media.models.MediaPurpose;
import com.lookerservice.platform.errors.ApiException;
import com.lookerservice.platform.ratelimits.RateLimitsApi;

/**
 * Last step: checks the files that arrived and gives them their final place. There is no transaction around it,
 * because talking to the storage can take seconds. Doing it twice is fine.
 */
@Component
public class ReceiveUploads {

	private final MediaFileRepository files;
	private final RateLimitsApi rateLimits;
	private final FileStorage storage;
	private final CheckUpload checkUpload;

	public ReceiveUploads(MediaFileRepository files, RateLimitsApi rateLimits, FileStorage storage,
			CheckUpload checkUpload) {
		this.files = files;
		this.rateLimits = rateLimits;
		this.storage = storage;
		this.checkUpload = checkUpload;
	}

	public void execute(Collection<UUID> mediaIds, UUID uploadedBy, MediaPurpose purpose) {
		for (var mediaId : mediaIds) {
			try {
				receive(mediaId, uploadedBy, purpose);
			}
			catch (ApiException ex) {
				throw MediaErrors.about(mediaId, ex);
			}
		}
	}

	private void receive(UUID mediaId, UUID uploadedBy, MediaPurpose purpose) {
		var file = find(mediaId, uploadedBy, purpose);
		if (file.isReady()) {
			return;
		}
		rateLimits.check(MediaLimits.CHECKS, uploadedBy.toString());
		var upload = storage.findUpload(file.storageKey()).orElse(null);
		if (upload != null) {
			files.markReady(mediaId, checkUpload.execute(file, upload));
			storage.deleteUpload(file.storageKey());
		}
		// The same request a moment earlier may have finished the work.
		else if (!find(mediaId, uploadedBy, purpose).isReady()) {
			throw ApiException.conflict("upload_missing", "The file did not arrive yet. Please upload it first.");
		}
	}

	private MediaFile find(UUID mediaId, UUID uploadedBy, MediaPurpose purpose) {
		return files.find(mediaId)
				.filter(file -> file.isFrom(uploadedBy, purpose) && file.status() != MediaStatus.DELETED)
				.orElseThrow(() -> MediaErrors.notFound(mediaId));
	}

}
