package com.lookerservice.media.internal.usecase.upload;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.Executors;
import java.util.concurrent.Semaphore;

import org.springframework.stereotype.Component;

import com.lookerservice.media.internal.domain.FileFacts;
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

	/** Checking is mostly waiting for the storage, so files go side by side, but not more than the memory can hold. */
	private final Semaphore turns = new Semaphore(8);

	public ReceiveUploads(MediaFileRepository files, RateLimitsApi rateLimits, FileStorage storage,
			CheckUpload checkUpload) {
		this.files = files;
		this.rateLimits = rateLimits;
		this.storage = storage;
		this.checkUpload = checkUpload;
	}

	/** Keeps the good files even when another one is refused, so only that one has to be sent again. */
	public void execute(Collection<UUID> mediaIds, UUID uploadedBy, MediaPurpose purpose) {
		var waiting = mediaIds.stream().distinct().map(id -> find(id, uploadedBy, purpose)).filter(file -> !file.isReady())
				.toList();
		for (var file : waiting) {
			about(file, () -> rateLimits.check(MediaLimits.CHECKS, uploadedBy.toString()));
		}
		try (var threads = Executors.newVirtualThreadPerTaskExecutor()) {
			var checks = new LinkedHashMap<MediaFile, CompletableFuture<Optional<FileFacts>>>();
			waiting.forEach(file -> checks.put(file, CompletableFuture.supplyAsync(() -> check(file), threads)));
			ApiException refused = null;
			for (var file : waiting) {
				try {
					about(file, () -> finish(file, checks.get(file)));
					// When this fails, the lifecycle rule of the bucket deletes the upload after a day.
					threads.execute(() -> storage.deleteUpload(file.storageKey()));
				}
				catch (ApiException ex) {
					refused = refused == null ? ex : refused;
				}
			}
			if (refused != null) {
				throw refused;
			}
		}
	}

	/** Runs on its own thread, so it does not touch the database. Empty when there is no upload. */
	private Optional<FileFacts> check(MediaFile file) {
		turns.acquireUninterruptibly();
		try {
			return storage.findUpload(file.storageKey()).map(upload -> checkUpload.execute(file, upload));
		}
		finally {
			turns.release();
		}
	}

	private void finish(MediaFile file, CompletableFuture<Optional<FileFacts>> check) {
		Optional<FileFacts> facts;
		try {
			facts = check.join();
		}
		catch (CompletionException ex) {
			throw ex.getCause() instanceof RuntimeException cause ? cause : ex;
		}
		if (facts.isPresent()) {
			files.markReady(file.id(), facts.get());
		}
		// The same request a moment earlier may have finished the work.
		else if (!find(file.id(), file.uploadedBy(), file.purpose()).isReady()) {
			throw ApiException.conflict("upload_missing", "The file did not arrive yet. Please upload it first.");
		}
	}

	private static void about(MediaFile file, Runnable step) {
		try {
			step.run();
		}
		catch (ApiException ex) {
			throw MediaErrors.about(file.id(), ex);
		}
	}

	private MediaFile find(UUID mediaId, UUID uploadedBy, MediaPurpose purpose) {
		return files.find(mediaId)
				.filter(file -> file.isFrom(uploadedBy, purpose) && file.status() != MediaStatus.DELETED)
				.orElseThrow(() -> MediaErrors.notFound(mediaId));
	}

}
