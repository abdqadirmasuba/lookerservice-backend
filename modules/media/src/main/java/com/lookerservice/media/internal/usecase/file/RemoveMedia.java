package com.lookerservice.media.internal.usecase.file;

import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.media.internal.persistence.MediaFileRepository;

/** Only marks the file, so that nothing is lost when the caller's own change fails. */
@Component
public class RemoveMedia {

	private final MediaFileRepository files;

	public RemoveMedia(MediaFileRepository files) {
		this.files = files;
	}

	@Transactional
	public void execute(UUID mediaId) {
		files.markDeleted(mediaId);
	}

}
