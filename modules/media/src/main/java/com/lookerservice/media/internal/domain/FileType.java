package com.lookerservice.media.internal.domain;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.Optional;

/** The file types we accept. Each is recognised by its first bytes, because a name or label can lie. */
public enum FileType {

	JPEG("image/jpeg", 0, HexFormat.of().parseHex("ffd8ff")),
	PNG("image/png", 0, HexFormat.of().parseHex("89504e470d0a1a0a")),
	MP4("video/mp4", 4, "ftyp".getBytes(StandardCharsets.US_ASCII)),
	PDF("application/pdf", 0, "%PDF-".getBytes(StandardCharsets.US_ASCII));

	/** How much of a file is needed to recognise it. */
	public static final int START_LENGTH = 16;

	private final String contentType;
	private final int offset;
	private final byte[] signature;

	FileType(String contentType, int offset, byte[] signature) {
		this.contentType = contentType;
		this.offset = offset;
		this.signature = signature;
	}

	public String contentType() {
		return contentType;
	}

	public boolean matches(byte[] start) {
		var end = offset + signature.length;
		return start.length >= end && Arrays.equals(start, offset, end, signature, 0, signature.length);
	}

	public static Optional<FileType> of(String contentType) {
		return Arrays.stream(values()).filter(type -> type.contentType.equalsIgnoreCase(contentType.strip())).findFirst();
	}

}
