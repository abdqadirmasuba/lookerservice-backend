package com.lookerservice.media.internal.processing;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import org.junit.jupiter.api.Test;

class VideoLengthTests {

	private static final byte[] TYPE = box("ftyp", "isom0000".getBytes(StandardCharsets.US_ASCII));

	@Test
	void findsTheLengthAtTheStartOrTheEnd() {
		var movie = box("moov", box("mvhd", shortHeader(1000, 12_300)));
		assertThat(length(join(TYPE, movie, box("mdat", new byte[500])))).isEqualTo(13);
		assertThat(length(join(TYPE, box("mdat", new byte[500]), movie))).isEqualTo(13);
	}

	@Test
	void readsLongNumbersToo() {
		var header = ByteBuffer.allocate(108).put(0, (byte) 1).putInt(20, 600).putLong(24, 36_000).array();
		assertThat(length(join(TYPE, box("moov", box("mvhd", header))))).isEqualTo(60);
	}

	@Test
	void answersEmptyForAnythingElse() {
		assertThat(length(TYPE)).isEqualTo(-1);
		assertThat(length(new byte[200])).isEqualTo(-1);
		assertThat(length(join(TYPE, box("moov", box("mvhd", shortHeader(0, 10)))))).isEqualTo(-1);
		assertThat(length(join(TYPE, box("moov", box("mvhd", new byte[4]))))).isEqualTo(-1);
		assertThat(length(join(TYPE, ByteBuffer.allocate(8).putInt(5000).put("moov".getBytes(StandardCharsets.US_ASCII)).array())))
				.isEqualTo(-1);
	}

	private static long length(byte[] file) {
		return VideoLength.find(file.length, (from, length) -> Arrays.copyOfRange(file, (int) from,
				(int) Math.min(file.length, from + length))).orElse(-1);
	}

	private static byte[] shortHeader(int unitsPerSecond, int units) {
		return ByteBuffer.allocate(100).putInt(12, unitsPerSecond).putInt(16, units).array();
	}

	private static byte[] box(String name, byte[] content) {
		return ByteBuffer.allocate(8 + content.length).putInt(8 + content.length)
				.put(name.getBytes(StandardCharsets.US_ASCII)).put(content).array();
	}

	private static byte[] join(byte[]... parts) {
		var all = ByteBuffer.allocate(Arrays.stream(parts).mapToInt(part -> part.length).sum());
		Arrays.stream(parts).forEach(all::put);
		return all.array();
	}

}
