package com.lookerservice.media.internal.domain;

import java.util.Set;
import java.util.stream.Collectors;

import com.lookerservice.media.models.MediaKind;
import com.lookerservice.platform.errors.ApiException;

/** Which files may be uploaded for each kind. */
public record UploadRule(Set<FileType> types, int maxMegabytes) {

	private static final UploadRule PHOTO = new UploadRule(Set.of(FileType.JPEG, FileType.PNG), 10);
	private static final UploadRule VIDEO = new UploadRule(Set.of(FileType.MP4), 50);
	private static final UploadRule DOCUMENT = new UploadRule(Set.of(FileType.JPEG, FileType.PNG, FileType.PDF), 10);

	public static UploadRule of(MediaKind kind) {
		return switch (kind) {
			case PHOTO -> PHOTO;
			case VIDEO -> VIDEO;
			case DOCUMENT -> DOCUMENT;
		};
	}

	public FileFacts check(String contentType, long sizeBytes) {
		var type = FileType.of(contentType).filter(types::contains)
				.orElseThrow(() -> ApiException.invalid("file_type_not_allowed", "Please choose a file of type "
						+ types.stream().sorted().map(FileType::name).collect(Collectors.joining(" or ")) + "."));
		if (sizeBytes > maxMegabytes * 1024L * 1024L) {
			throw ApiException.invalid("file_too_large", "The file can be at most " + maxMegabytes + " MB.");
		}
		return FileFacts.of(type, sizeBytes);
	}

}
