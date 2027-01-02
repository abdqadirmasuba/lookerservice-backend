package com.lookerservice.media.internal.usecase.upload;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.lookerservice.media.internal.domain.AnnouncedFile;
import com.lookerservice.media.internal.domain.FileFacts;
import com.lookerservice.media.internal.domain.MediaLimits;
import com.lookerservice.media.internal.domain.StartedUpload;
import com.lookerservice.media.internal.domain.StorageFolder;
import com.lookerservice.media.internal.domain.UploadRule;
import com.lookerservice.media.internal.persistence.MediaFileRepository;
import com.lookerservice.media.internal.storage.FileStorage;
import com.lookerservice.platform.ratelimits.RateLimitsApi;

/** First step: gives a link for each file, which accepts one file of exactly the announced type and size. */
@Component
public class StartUploads {

	private final RateLimitsApi rateLimits;
	private final FileStorage storage;
	private final MediaFileRepository files;

	public StartUploads(RateLimitsApi rateLimits, FileStorage storage, MediaFileRepository files) {
		this.rateLimits = rateLimits;
		this.storage = storage;
		this.files = files;
	}

	/** @return one answer for each file, in the same order */
	public List<StartedUpload> execute(UUID uploadedBy, List<AnnouncedFile> announced) {
		rateLimits.check(MediaLimits.UPLOADS, uploadedBy.toString());
		// Check all of them first, so that one wrong file does not leave the others half started.
		var expected = announced.stream()
				.map(file -> UploadRule.of(file.purpose().kind()).check(file.contentType(), file.sizeBytes())).toList();
		var started = new ArrayList<StartedUpload>();
		for (int i = 0; i < announced.size(); i++) {
			started.add(start(uploadedBy, announced.get(i), expected.get(i)));
		}
		return started;
	}

	private StartedUpload start(UUID uploadedBy, AnnouncedFile file, FileFacts expected) {
		var id = UUID.randomUUID();
		var key = StorageFolder.keyOf(file.purpose(), LocalDate.now(ZoneOffset.UTC), id);
		var link = storage.createUploadLink(key, expected);
		files.addPending(id, uploadedBy, file.purpose(), key, expected);
		return new StartedUpload(id, link);
	}

}
