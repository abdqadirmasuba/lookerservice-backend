package com.lookerservice.media.internal.usecase.file;

import java.time.Duration;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.lookerservice.media.internal.domain.MediaFile;
import com.lookerservice.media.internal.domain.Visibility;
import com.lookerservice.media.internal.persistence.MediaFileRepository;
import com.lookerservice.media.internal.storage.FileStorage;
import com.lookerservice.platform.errors.ApiException;

/** Leads a visitor to a photo or video. The bucket itself stays closed, because it also holds documents. */
@Component
public class OpenPublicFile {

	public static final Duration LINK_LIFETIME = Duration.ofHours(6);

	private final MediaFileRepository files;
	private final FileStorage storage;

	public OpenPublicFile(MediaFileRepository files, FileStorage storage) {
		this.files = files;
		this.storage = storage;
	}

	public String execute(UUID mediaId) {
		var file = files.find(mediaId).filter(MediaFile::isReady)
				.filter(found -> found.visibility() == Visibility.PUBLIC)
				.orElseThrow(() -> ApiException.notFound("media_not_found", "This file does not exist."));
		return storage.createLink(file.storageKey(), LINK_LIFETIME).url();
	}

}
