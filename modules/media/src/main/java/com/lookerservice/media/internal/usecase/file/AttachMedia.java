package com.lookerservice.media.internal.usecase.file;

import java.util.Collection;
import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.media.internal.domain.MediaErrors;
import com.lookerservice.media.internal.domain.MediaFile;
import com.lookerservice.media.internal.persistence.MediaFileRepository;
import com.lookerservice.media.models.MediaOwner;
import com.lookerservice.media.models.MediaPurpose;
import com.lookerservice.platform.errors.ApiException;

@Component
public class AttachMedia {

	private final MediaFileRepository files;

	public AttachMedia(MediaFileRepository files) {
		this.files = files;
	}

	@Transactional
	public void execute(Collection<UUID> mediaIds, UUID uploadedBy, MediaPurpose purpose, MediaOwner owner) {
		for (var mediaId : mediaIds) {
			var file = files.find(mediaId).filter(MediaFile::isReady).filter(found -> found.isFrom(uploadedBy, purpose))
					.orElseThrow(() -> MediaErrors.notFound(mediaId));
			if (!owner.equals(file.owner()) && !files.attach(mediaId, owner)) {
				throw MediaErrors.about(mediaId,
						ApiException.conflict("media_in_use", "This file is already used somewhere else."));
			}
		}
	}

}
