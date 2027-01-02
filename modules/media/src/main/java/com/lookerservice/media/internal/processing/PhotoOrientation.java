package com.lookerservice.media.internal.processing;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

import net.coobird.thumbnailator.util.exif.Orientation;

/**
 * Finds the note in a JPEG that says which way up the photo is. We read it ourselves, because Java gives up on
 * photos that have their notes in an unusual order, which some phones and editors make.
 */
final class PhotoOrientation {

	private static final int NOTES = 0xFFE1;
	private static final int PICTURE_STARTS = 0xFFDA;
	private static final int ORIENTATION = 0x0112;
	private static final byte[] EXIF = "Exif\0\0".getBytes(StandardCharsets.US_ASCII);

	private PhotoOrientation() {
	}

	/** Upright when there is no note, or one that makes no sense. */
	static Orientation find(byte[] jpeg) {
		try {
			var file = ByteBuffer.wrap(jpeg);
			for (int position = 2; file.getShort(position) != (short) PICTURE_STARTS;) {
				var length = Short.toUnsignedInt(file.getShort(position + 2));
				if (file.getShort(position) == (short) NOTES && hasExif(file, position + 4)) {
					var start = position + 4 + EXIF.length;
					return read(file.slice(start, position + 2 + length - start));
				}
				if (length < 2) {
					break;
				}
				position += 2 + length;
			}
		}
		catch (IndexOutOfBoundsException ex) {
			// A broken note is the same as no note.
		}
		return Orientation.TOP_LEFT;
	}

	private static boolean hasExif(ByteBuffer file, int position) {
		return file.slice(position, EXIF.length).equals(ByteBuffer.wrap(EXIF));
	}

	private static Orientation read(ByteBuffer notes) {
		notes.order(notes.getShort(0) == 0x4949 ? ByteOrder.LITTLE_ENDIAN : ByteOrder.BIG_ENDIAN);
		var list = notes.getInt(4);
		var count = Short.toUnsignedInt(notes.getShort(list));
		for (int i = 0; i < count; i++) {
			var note = list + 2 + i * 12;
			if (notes.getShort(note) == ORIENTATION) {
				var value = notes.getShort(note + 8);
				return value >= 1 && value <= 8 ? Orientation.typeOf(value) : Orientation.TOP_LEFT;
			}
		}
		return Orientation.TOP_LEFT;
	}

}
