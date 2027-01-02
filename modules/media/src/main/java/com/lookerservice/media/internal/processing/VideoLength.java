package com.lookerservice.media.internal.processing;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.OptionalLong;

/**
 * Finds out how long an MP4 video is without downloading it. An MP4 file is a row of boxes that each start with
 * their size and name. The length is in the box "mvhd", inside the box "moov".
 */
public final class VideoLength {

	private static final int MOST_BOXES = 50;
	private static final int HEADER = 16;
	private static final int MVHD_BODY = 32;

	private VideoLength() {
	}

	/** In seconds, rounded up. Empty when the file is not a video we can read. */
	public static OptionalLong find(long fileSize, FilePart file) {
		var moov = findBox("moov", 0, fileSize, file);
		var mvhd = moov == null ? null : findBox("mvhd", moov[0], moov[1], file);
		if (mvhd == null || mvhd[1] - mvhd[0] < MVHD_BODY) {
			return OptionalLong.empty();
		}
		var body = ByteBuffer.wrap(file.read(mvhd[0], MVHD_BODY));
		if (body.remaining() < MVHD_BODY) {
			return OptionalLong.empty();
		}
		var hasLongNumbers = body.get(0) == 1;
		var unitsPerSecond = Integer.toUnsignedLong(body.getInt(hasLongNumbers ? 20 : 12));
		var units = hasLongNumbers ? body.getLong(24) : Integer.toUnsignedLong(body.getInt(16));
		if (unitsPerSecond == 0 || units <= 0) {
			return OptionalLong.empty();
		}
		return OptionalLong.of(Math.ceilDiv(units, unitsPerSecond));
	}

	/** Where the content of a box starts and ends, or null. */
	private static long[] findBox(String name, long from, long end, FilePart file) {
		var position = from;
		for (int i = 0; i < MOST_BOXES && end - position >= 8; i++) {
			var bytes = file.read(position, (int) Math.min(HEADER, end - position));
			if (bytes.length < 8) {
				return null;
			}
			var header = ByteBuffer.wrap(bytes);
			var size = Integer.toUnsignedLong(header.getInt(0));
			var headerSize = 8;
			if (size == 1 && bytes.length == HEADER) {
				size = header.getLong(8);
				headerSize = HEADER;
			}
			else if (size == 0) {
				size = end - position;
			}
			if (size < headerSize || size > end - position) {
				return null;
			}
			if (name.equals(new String(bytes, 4, 4, StandardCharsets.US_ASCII))) {
				return new long[] { position + headerSize, position + size };
			}
			position += size;
		}
		return null;
	}

}
