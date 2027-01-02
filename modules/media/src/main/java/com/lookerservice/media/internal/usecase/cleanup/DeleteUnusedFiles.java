package com.lookerservice.media.internal.usecase.cleanup;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.lookerservice.media.internal.persistence.MediaFileRepository;
import com.lookerservice.media.internal.storage.FileStorage;

/** Deletes removed files, and uploads that nobody used within a day, from the storage. */
@Component
public class DeleteUnusedFiles {

	private static final Logger log = LoggerFactory.getLogger(DeleteUnusedFiles.class);

	private static final Duration TIME_TO_USE_A_FILE = Duration.ofDays(1);
	private static final int AT_A_TIME = 500;

	private final FileStorage storage;
	private final MediaFileRepository files;

	public DeleteUnusedFiles(FileStorage storage, MediaFileRepository files) {
		this.storage = storage;
		this.files = files;
	}

	/** Forgets a file only after the storage deleted it, so a failure is tried again next time. */
	@Scheduled(fixedDelay = 1, timeUnit = TimeUnit.HOURS)
	public void execute() {
		if (!storage.isAvailable()) {
			return;
		}
		files.markUnusedDeleted(OffsetDateTime.now().minus(TIME_TO_USE_A_FILE));
		for (var file : files.findDeleted(AT_A_TIME)) {
			try {
				storage.deleteUpload(file.storageKey());
				storage.delete(file.storageKey());
				files.forget(file.id());
			}
			catch (RuntimeException ex) {
				log.warn("Could not delete file {}; trying again in an hour", file.id(), ex);
			}
		}
	}

}
