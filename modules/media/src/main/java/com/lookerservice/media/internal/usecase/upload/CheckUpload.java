package com.lookerservice.media.internal.usecase.upload;

import org.springframework.stereotype.Component;

import com.lookerservice.media.internal.domain.FileFacts;
import com.lookerservice.media.internal.domain.FileType;
import com.lookerservice.media.internal.domain.MediaFile;
import com.lookerservice.media.internal.domain.UploadedFile;
import com.lookerservice.media.internal.domain.Visibility;
import com.lookerservice.media.internal.processing.PhotoShrinker;
import com.lookerservice.media.internal.processing.VideoLength;
import com.lookerservice.media.internal.storage.FileStorage;
import com.lookerservice.platform.errors.ApiException;

/** Looks at the file itself, and puts it in its final place when it is what the uploader said. */
@Component
public class CheckUpload {

	private static final int LONGEST_VIDEO_SECONDS = 60;

	private final FileStorage storage;
	private final PhotoShrinker photoShrinker;

	public CheckUpload(FileStorage storage, PhotoShrinker photoShrinker) {
		this.storage = storage;
		this.photoShrinker = photoShrinker;
	}

	public FileFacts execute(MediaFile file, UploadedFile upload) {
		var type = file.facts().type();
		if (upload.sizeBytes() != file.facts().sizeBytes() || !type.matches(start(upload))) {
			throw ApiException.invalid("file_not_as_announced", "This file is not what it says it is. Please choose another one.");
		}
		return switch (file.purpose().kind()) {
			case PHOTO -> shrinkPhoto(upload);
			case VIDEO -> keepVideo(upload, type);
			case DOCUMENT -> keep(upload, FileFacts.of(type, upload.sizeBytes()), Visibility.PRIVATE);
		};
	}

	private FileFacts shrinkPhoto(UploadedFile upload) {
		var photo = photoShrinker.shrink(storage.readUpload(upload, 0, Math.toIntExact(upload.sizeBytes())));
		storage.save(upload.storageKey(), photo.content(), photo.type(), Visibility.PUBLIC);
		return new FileFacts(photo.type(), photo.content().length, photo.width(), photo.height(), null);
	}

	private FileFacts keepVideo(UploadedFile upload, FileType type) {
		var seconds = VideoLength.find(upload.sizeBytes(), (from, length) -> storage.readUpload(upload, from, length))
				.orElseThrow(() -> ApiException.invalid("video_unreadable", "We cannot open this video. Please choose another one."));
		if (seconds > LONGEST_VIDEO_SECONDS) {
			throw ApiException.invalid("video_too_long", "A video can be at most " + LONGEST_VIDEO_SECONDS + " seconds.");
		}
		return keep(upload, new FileFacts(type, upload.sizeBytes(), null, null, (int) seconds), Visibility.PUBLIC);
	}

	private FileFacts keep(UploadedFile upload, FileFacts facts, Visibility visibility) {
		storage.keepUpload(upload, facts.type(), visibility);
		return facts;
	}

	private byte[] start(UploadedFile upload) {
		return storage.readUpload(upload, 0, (int) Math.min(FileType.START_LENGTH, upload.sizeBytes()));
	}

}
