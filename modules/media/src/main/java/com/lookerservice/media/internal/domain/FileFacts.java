package com.lookerservice.media.internal.domain;

/** What a file is. Before the check this is only what the uploader says. */
public record FileFacts(FileType type, long sizeBytes, Integer width, Integer height, Integer durationSeconds) {

	public static FileFacts of(FileType type, long sizeBytes) {
		return new FileFacts(type, sizeBytes, null, null, null);
	}

}
