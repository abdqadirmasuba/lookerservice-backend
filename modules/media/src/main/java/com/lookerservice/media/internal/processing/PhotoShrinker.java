package com.lookerservice.media.internal.processing;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.concurrent.Semaphore;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;

import org.springframework.stereotype.Component;

import com.lookerservice.media.internal.domain.FileType;
import com.lookerservice.platform.errors.ApiException;

import net.coobird.thumbnailator.Thumbnails;
import net.coobird.thumbnailator.util.exif.ExifFilterUtils;

/**
 * Makes photos small enough for a phone. The new file holds only the picture: the place where it was taken, which
 * phones hide inside a photo, is gone.
 */
@Component
public class PhotoShrinker {

	private static final int LONGEST_SIDE = 1600;
	private static final double QUALITY = 0.82;
	/** A small file can unfold into a picture that fills the memory. */
	private static final long MOST_PIXELS = 60_000_000;

	/** Photos take a lot of memory, so only two at a time. */
	private final Semaphore turns = new Semaphore(2);

	public ShrunkPhoto shrink(byte[] original) {
		turns.acquireUninterruptibly();
		try {
			var picture = read(original);
			var scale = Math.min(1.0, (double) LONGEST_SIDE / Math.max(picture.getWidth(), picture.getHeight()));
			// Only PNG can be see-through, which logos need.
			var type = picture.getColorModel().hasAlpha() ? FileType.PNG : FileType.JPEG;
			var small = Thumbnails.of(picture).scale(scale).asBufferedImage();
			var output = new ByteArrayOutputStream();
			Thumbnails.of(small).scale(1).outputFormat(type == FileType.PNG ? "png" : "jpg").outputQuality(QUALITY)
					.toOutputStream(output);
			return new ShrunkPhoto(output.toByteArray(), type, small.getWidth(), small.getHeight());
		}
		// The image reader throws all kinds of errors on a broken file.
		catch (IOException | IllegalArgumentException | IndexOutOfBoundsException | IllegalStateException ex) {
			throw unreadable();
		}
		finally {
			turns.release();
		}
	}

	private static BufferedImage read(byte[] original) throws IOException {
		try (var input = ImageIO.createImageInputStream(new ByteArrayInputStream(original))) {
			var readers = ImageIO.getImageReaders(input);
			if (!readers.hasNext()) {
				throw unreadable();
			}
			var reader = readers.next();
			try {
				reader.setInput(input);
				return upright(original, readSmall(reader));
			}
			finally {
				reader.dispose();
			}
		}
	}

	/** Skips pixels of a very large photo while reading, and keeps at least twice as many as we need. */
	private static BufferedImage readSmall(ImageReader reader) throws IOException {
		long width = reader.getWidth(0);
		long height = reader.getHeight(0);
		if (width * height > MOST_PIXELS) {
			throw ApiException.invalid("photo_too_large", "This photo has too many pixels. Please choose a smaller one.");
		}
		var step = (int) Math.max(1, Math.max(width, height) / (LONGEST_SIDE * 2));
		var settings = reader.getDefaultReadParam();
		settings.setSourceSubsampling(step, step, 0, 0);
		return reader.read(0, settings);
	}

	/** A phone often stores a photo on its side, with a note about how to turn it. */
	private static BufferedImage upright(byte[] original, BufferedImage picture) {
		if (!FileType.JPEG.matches(original)) {
			return picture;
		}
		return ExifFilterUtils.getFilterForOrientation(PhotoOrientation.find(original)).apply(picture);
	}

	private static ApiException unreadable() {
		return ApiException.invalid("photo_unreadable", "We cannot open this photo. Please choose another one.");
	}

}
