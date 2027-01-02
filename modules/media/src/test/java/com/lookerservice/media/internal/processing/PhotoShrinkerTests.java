package com.lookerservice.media.internal.processing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HexFormat;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;

import com.lookerservice.media.internal.domain.FileType;
import com.lookerservice.platform.errors.ApiException;

class PhotoShrinkerTests {

	private final PhotoShrinker shrinker = new PhotoShrinker();

	@Test
	void makesALargePhotoSmaller() throws IOException {
		var photo = shrinker.shrink(picture(4000, 3000, BufferedImage.TYPE_INT_RGB, "jpg"));
		assertThat(photo.type()).isEqualTo(FileType.JPEG);
		assertThat(photo.width()).isEqualTo(1600);
		assertThat(photo.height()).isEqualTo(1200);
		assertThat(ImageIO.read(new ByteArrayInputStream(photo.content())).getWidth()).isEqualTo(1600);

		// So large that pixels are skipped while reading.
		assertThat(shrinker.shrink(picture(7000, 3500, BufferedImage.TYPE_INT_RGB, "jpg")).height()).isBetween(799, 801);
	}

	@Test
	void leavesASmallPhotoItsSizeAndALogoSeeThrough() throws IOException {
		var photo = shrinker.shrink(picture(300, 200, BufferedImage.TYPE_INT_RGB, "png"));
		assertThat(photo.type()).isEqualTo(FileType.JPEG);
		assertThat(photo.width()).isEqualTo(300);

		var logo = shrinker.shrink(picture(300, 200, BufferedImage.TYPE_INT_ARGB, "png"));
		assertThat(logo.type()).isEqualTo(FileType.PNG);
		assertThat(ImageIO.read(new ByteArrayInputStream(logo.content())).getColorModel().hasAlpha()).isTrue();
	}

	@Test
	void turnsAPhonePhotoUprightAndForgetsItsHiddenNotes() throws IOException {
		var original = withSidewaysNote(picture(400, 200, BufferedImage.TYPE_INT_RGB, "jpg"));
		var photo = shrinker.shrink(original);
		assertThat(photo.width()).isEqualTo(200);
		assertThat(photo.height()).isEqualTo(400);
		assertThat(new String(original, StandardCharsets.ISO_8859_1)).contains("Exif");
		assertThat(new String(photo.content(), StandardCharsets.ISO_8859_1)).doesNotContain("Exif");
	}

	@Test
	void refusesABrokenPhoto() throws IOException {
		var picture = picture(400, 200, BufferedImage.TYPE_INT_RGB, "png");
		for (var broken : new byte[][] { "no picture".getBytes(StandardCharsets.UTF_8), Arrays.copyOf(picture, 20) }) {
			assertThatThrownBy(() -> shrinker.shrink(broken)).isInstanceOfSatisfying(ApiException.class,
					ex -> assertThat(ex.getBody().getProperties()).containsEntry("code", "photo_unreadable"));
		}
	}

	/** Claims to be 50,000 pixels wide and high, without the memory to match. */
	@Test
	void refusesAPhotoThatWouldFillTheMemory() throws IOException {
		var bomb = picture(400, 200, BufferedImage.TYPE_INT_RGB, "png");
		System.arraycopy(HexFormat.of().parseHex("0000c3500000c350"), 0, bomb, 16, 8);
		var checksum = new java.util.zip.CRC32();
		checksum.update(bomb, 12, 17);
		java.nio.ByteBuffer.wrap(bomb).putInt(29, (int) checksum.getValue());
		assertThatThrownBy(() -> shrinker.shrink(bomb)).isInstanceOfSatisfying(ApiException.class,
				ex -> assertThat(ex.getBody().getProperties()).containsEntry("code", "photo_too_large"));
	}

	private static byte[] picture(int width, int height, int colours, String format) throws IOException {
		var output = new ByteArrayOutputStream();
		ImageIO.write(new BufferedImage(width, height, colours), format, output);
		return output.toByteArray();
	}

	/** Adds what a phone adds when it is held upright: turn this photo a quarter to the right. */
	private static byte[] withSidewaysNote(byte[] jpeg) {
		var note = HexFormat.of().parseHex("ffe10022" + "457869660000" + "4d4d002a00000008"
				+ "0001" + "011200030000000100060000" + "00000000");
		var output = new ByteArrayOutputStream();
		output.write(jpeg, 0, 2);
		output.writeBytes(note);
		output.write(jpeg, 2, jpeg.length - 2);
		return output.toByteArray();
	}

}
