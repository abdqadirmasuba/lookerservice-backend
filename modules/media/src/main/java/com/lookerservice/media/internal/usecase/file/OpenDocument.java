package com.lookerservice.media.internal.usecase.file;

import java.time.Duration;
import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.media.internal.domain.MediaFile;
import com.lookerservice.media.internal.domain.Visibility;
import com.lookerservice.media.internal.persistence.MediaFileRepository;
import com.lookerservice.media.internal.storage.FileStorage;
import com.lookerservice.media.models.PrivateLink;
import com.lookerservice.platform.audit.AuditApi;
import com.lookerservice.platform.errors.ApiException;

@Component
public class OpenDocument {

	private static final Duration LINK_LIFETIME = Duration.ofMinutes(5);

	private final MediaFileRepository files;
	private final FileStorage storage;
	private final AuditApi audit;

	public OpenDocument(MediaFileRepository files, FileStorage storage, AuditApi audit) {
		this.files = files;
		this.storage = storage;
		this.audit = audit;
	}

	@Transactional
	public PrivateLink execute(UUID mediaId) {
		var file = files.find(mediaId).filter(MediaFile::isReady)
				.filter(found -> found.visibility() == Visibility.PRIVATE)
				.orElseThrow(() -> ApiException.notFound("media_not_found", "This file does not exist."));
		audit.record("media.document_opened", "media_file", mediaId, null, file.owner());
		return storage.createLink(file.storageKey(), LINK_LIFETIME);
	}

}
